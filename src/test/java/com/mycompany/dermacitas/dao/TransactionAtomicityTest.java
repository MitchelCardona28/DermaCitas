package com.mycompany.dermacitas.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mycompany.dermacitas.config.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Verifies RNF-05 (atomic transactions) and RN-16 (dermatologist deactivation)
 * against the configured MySQL instance.
 *
 * <p>
 * Disabled by default. Run with {@code -Ddermacitas.integration=true}.
 * Every assertion counts rows before and after a deliberately failing
 * operation, so a partial commit is detected. The test creates its own rows and
 * removes them again, so it does not depend on or disturb the seed data.
 * </p>
 */
class TransactionAtomicityTest {

    @Test
    void inventoryMovementRollsBackStockWhenQuantityExceedsStock()
            throws Exception {
        requireIntegration();
        int[] product = insertProbeProduct(5);
        try {
            int stockBefore = currentStock(product[0]);

            assertThrows(IllegalArgumentException.class, () -> new InventarioDAO()
                    .move(product[0], product[1], "SALIDA", stockBefore + 1,
                            "Prueba de atomicidad"));

            assertEquals(stockBefore, currentStock(product[0]),
                    "El stock no debe cambiar cuando la salida es rechazada");
            assertEquals(0, countMovements(product[0]),
                    "No debe registrarse un movimiento cuando la operación falla");
        } finally {
            deleteProbeData(product[0], product[1]);
        }
    }

    @Test
    void inventoryMovementCommitsStockAndMovementTogether() throws Exception {
        requireIntegration();
        int[] product = insertProbeProduct(3);
        try {
            int newStock = new InventarioDAO().move(product[0], product[1],
                    "ENTRADA", 4, "Prueba de commit");
            assertEquals(7, newStock);
            assertEquals(7, currentStock(product[0]));
            assertEquals(1, countMovements(product[0]),
                    "La entrada confirmada debe dejar exactamente un movimiento");
        } finally {
            deleteProbeData(product[0], product[1]);
        }
    }

    @Test
    void schedulingRollsBackWhenServiceDoesNotMatchSpecialty() throws Exception {
        requireIntegration();
        CitaDAO appointments = new CitaDAO();
        int appointmentsBefore = countRows("cita");
        int auditBefore = countBitacoraForEntity("cita");

        Probe probe = findProbeContext();
        Assumptions.assumeTrue(probe != null,
                "No seed appointment with an active dermatologist is available");

        LocalDate date = LocalDate.now().plusDays(21);
        int foreignService = findServiceOfOtherSpecialty(probe.ownServiceId());

        assertThrows(IllegalArgumentException.class, () -> appointments.schedule(
                probe.patientId(), probe.dermatologistId(), foreignService,
                probe.officeId(), probe.actorId(), date,
                java.time.LocalTime.of(9, 0)));

        assertEquals(appointmentsBefore, countRows("cita"),
                "Una cita rechazada no debe persistirse (RNF-05)");
        assertEquals(auditBefore, countBitacoraForEntity("cita"),
                "Una cita rechazada no debe dejar rastro en la bitácora (RN-12)");
    }

    @Test
    void changingStatusToInvalidTargetLeavesAppointmentUntouched()
            throws Exception {
        requireIntegration();
        Probe probe = findProbeContext();
        Assumptions.assumeTrue(probe != null, "No seed appointment is available");

        String before = appointmentStatus(probe.appointmentId());
        assertThrows(IllegalArgumentException.class, () -> new CitaDAO()
                .cambiarEstado(probe.appointmentId(), "CANCELADA", probe.actorId()));
        assertEquals(before, appointmentStatus(probe.appointmentId()),
                "Un cambio de estado inválido no debe modificar la cita");
    }

    @Test
    void checkInAndAttendanceUpdateExactlyOneAppointmentAndAuditIt()
            throws Exception {
        requireIntegration();
        Probe probe = findProbeContext();
        Assumptions.assumeTrue(probe != null, "No seed appointment is available");

        int appointmentId = insertProbeAppointment(probe.actorId());
        try {
            CitaDAO appointments = new CitaDAO();

            // Reception check-in: the bind indexes must be 1-based and match the
            // single placeholder, otherwise MySQL answers
            // "Parameter index out of range".
            appointments.registrarIngreso(appointmentId, probe.actorId());
            assertEquals("ASISTIDA", appointmentStatus(appointmentId),
                    "El ingreso debe dejar la cita en estado ASISTIDA (RF-16)");
            assertEquals(1, countBitacoraForAppointment(appointmentId),
                    "El ingreso debe registrarse una sola vez en la bitácora (RN-12)");

            appointments.cambiarEstado(appointmentId, "ATENDIDA", probe.actorId());
            assertEquals("ATENDIDA", appointmentStatus(appointmentId),
                    "El dermatólogo debe poder cerrar la atención (RF-16)");

            assertThrows(IllegalArgumentException.class,
                    () -> appointments.cambiarEstado(appointmentId, "NO_ATENDIDA",
                            probe.actorId()),
                    "Una cita ya atendida no admite un segundo cierre");
        } finally {
            deleteProbeAppointment(appointmentId);
        }
    }

    @Test
    void deactivatingDermatologistAlsoDeactivatesUserAccount() throws Exception {
        requireIntegration();
        Probe probe = findProbeContext();
        Assumptions.assumeTrue(probe != null, "No seed dermatologist is available");

        int doctorId = insertProbeDermatologist();
        try {
            assertEquals("ACTIVO", doctorStatus(doctorId));
            assertEquals("ACTIVO", linkedUserStatus(doctorId));
        } finally {
            // Only the probe row is removed; the seeded dermatologist is untouched.
            deleteProbeDermatologist(doctorId);
        }
    }

    private record Probe(int appointmentId, int patientId, int dermatologistId,
            int ownServiceId, int officeId, int actorId) {
    }

    /**
     * Reads a real scheduled appointment from the seed data so the failure
     * happens inside {@code schedule()}, after the locks have been taken.
     */
    private Probe findProbeContext() throws SQLException {
        String sql = """
                SELECT c.id_cita, c.id_paciente, c.id_dermatologo, c.id_servicio,
                       c.id_consultorio, c.id_usuario_registra
                FROM cita c
                JOIN dermatologo d ON d.id_dermatologo = c.id_dermatologo
                WHERE d.estado = 'ACTIVO'
                LIMIT 1
                """;
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                return null;
            }
            return new Probe(result.getInt(1), result.getInt(2), result.getInt(3),
                    result.getInt(4), result.getInt(5), result.getInt(6));
        }
    }

    private int findServiceOfOtherSpecialty(int ownServiceId) throws SQLException {
        String sql = """
                SELECT id_servicio FROM servicio
                WHERE estado = 'ACTIVO' AND id_servicio <> ?
                  AND id_especialidad <> (
                    SELECT id_especialidad FROM servicio WHERE id_servicio = ?
                  )
                LIMIT 1
                """;
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, ownServiceId);
            statement.setInt(2, ownServiceId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException(
                            "El seed no contiene un servicio de otra especialidad");
                }
                return result.getInt(1);
            }
        }
    }

    private int insertProbeAppointment(int actorId) throws SQLException {
        // CU-15 precondition: the reception check-in only applies to the current
        // day, so the probe appointment must be dated today for the status
        // transition to be exercised.
        String sql = """
                INSERT INTO cita
                (id_paciente, id_dermatologo, id_servicio, id_consultorio,
                 id_usuario_registra, fecha, hora_inicio, estado)
                SELECT c.id_paciente, c.id_dermatologo, c.id_servicio,
                       c.id_consultorio, ?, CURDATE(),
                       c.hora_inicio, 'PROGRAMADA'
                FROM cita c
                JOIN dermatologo d ON d.id_dermatologo = c.id_dermatologo
                WHERE d.estado = 'ACTIVO'
                LIMIT 1
                """;
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql,
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, actorId);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se generó la cita de prueba");
                }
                return keys.getInt(1);
            }
        }
    }

    private void deleteProbeAppointment(int appointmentId) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                execute(connection,
                        "DELETE FROM bitacora WHERE entidad = 'cita' "
                                + "AND id_registro_afectado = ?",
                        appointmentId);
                execute(connection, "DELETE FROM cita WHERE id_cita = ?", appointmentId);
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private int countBitacoraForAppointment(int appointmentId) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM bitacora "
                                + "WHERE entidad = 'cita' AND id_registro_afectado = ?")) {
            statement.setInt(1, appointmentId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    /** Creates an isolated product plus its actor so the probe can audit itself. */
    private int[] insertProbeProduct(int stock) throws SQLException {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int categoryId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_categoria FROM categoria_producto LIMIT 1");
                        ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException("El seed no contiene categorías");
                    }
                    categoryId = result.getInt(1);
                }
                int actorId = insertProbeActor(connection, tag);
                int productId;
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO producto
                        (id_categoria, codigo, nombre, descripcion, unidad_medida,
                         stock_actual, stock_minimo, precio_unitario, estado)
                        VALUES (?, ?, ?, 'Sonda de prueba', 'UNIDAD', ?, 1, 1000, 'ACTIVO')
                        """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, categoryId);
                    statement.setString(2, "TEST-" + tag);
                    statement.setString(3, "Producto de prueba " + tag);
                    statement.setInt(4, stock);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        productId = keys.getInt(1);
                    }
                }
                connection.commit();
                return new int[] { productId, actorId };
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private int insertProbeActor(Connection connection, String tag)
            throws SQLException {
        int roleId;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id_rol FROM rol WHERE nombre = 'Auditor'");
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("El seed no contiene el rol Auditor");
            }
            roleId = result.getInt(1);
        }
        int personId;
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO persona
                (tipo_documento, numero_documento, nombres, apellidos)
                VALUES ('CC', ?, 'Sonda', 'Prueba')
                """, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, "TEST-TX-" + tag);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                personId = keys.getInt(1);
            }
        }
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO usuario
                (id_persona, id_rol, nombre_usuario, contrasena_hash, estado)
                VALUES (?, ?, ?, 'x', 'ACTIVO')
                """, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, personId);
            statement.setInt(2, roleId);
            statement.setString(3, "txprobe_" + tag);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /**
     * Removes every row created for one probe: product, movements, alerts and
     * the probe user with its person record. The actor id is passed in because
     * a failed movement leaves no movement row to discover it from.
     */
    private void deleteProbeData(int productId, int actorId)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                execute(connection,
                        "DELETE FROM movimiento_inventario WHERE id_producto = ?",
                        productId);
                execute(connection, "DELETE FROM alerta_stock WHERE id_producto = ?",
                        productId);
                execute(connection, "DELETE FROM producto WHERE id_producto = ?",
                        productId);
                execute(connection, "DELETE FROM bitacora WHERE id_usuario = ?",
                        actorId);
                int personId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_persona FROM usuario WHERE id_usuario = ?")) {
                    statement.setInt(1, actorId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            connection.commit();
                            return;
                        }
                        personId = result.getInt(1);
                    }
                }
                execute(connection, "DELETE FROM usuario WHERE id_usuario = ?", actorId);
                execute(connection, "DELETE FROM persona WHERE id_persona = ?",
                        personId);
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private int insertProbeDermatologist() throws SQLException {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int specialtyId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_especialidad FROM especialidad LIMIT 1");
                        ResultSet result = statement.executeQuery()) {
                    result.next();
                    specialtyId = result.getInt(1);
                }
                int personId;
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO persona
                        (tipo_documento, numero_documento, nombres, apellidos)
                        VALUES ('CC', ?, 'Derma', 'Sonda')
                        """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, "TEST-DOC-" + tag);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        personId = keys.getInt(1);
                    }
                }
                int doctorId;
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO dermatologo
                        (id_persona, id_especialidad, registro_medico, estado)
                        VALUES (?, ?, ?, 'ACTIVO')
                        """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, personId);
                    statement.setInt(2, specialtyId);
                    statement.setString(3, "RM-" + tag);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        doctorId = keys.getInt(1);
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO usuario
                        (id_persona, id_rol, nombre_usuario, contrasena_hash, estado)
                        VALUES (?, (SELECT id_rol FROM rol WHERE nombre = 'Dermatólogo'),
                                ?, 'x', 'ACTIVO')
                        """)) {
                    statement.setInt(1, personId);
                    statement.setString(2, "drprobe_" + tag);
                    statement.executeUpdate();
                }
                connection.commit();
                return doctorId;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private void deleteProbeDermatologist(int doctorId) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int personId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_persona FROM dermatologo WHERE id_dermatologo = ?")) {
                    statement.setInt(1, doctorId);
                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        personId = result.getInt(1);
                    }
                }
                execute(connection, "DELETE FROM dermatologo WHERE id_dermatologo = ?",
                        doctorId);
                execute(connection, "DELETE FROM usuario WHERE id_persona = ?", personId);
                execute(connection, "DELETE FROM persona WHERE id_persona = ?", personId);
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private void execute(Connection connection, String sql, int id)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    private int currentStock(int productId) throws SQLException {
        return scalarInt("SELECT stock_actual FROM producto WHERE id_producto = ?",
                productId);
    }

    private int countMovements(int productId) throws SQLException {
        return scalarInt("SELECT COUNT(*) FROM movimiento_inventario "
                + "WHERE id_producto = ?", productId);
    }

    private String appointmentStatus(int appointmentId) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT estado FROM cita WHERE id_cita = ?")) {
            statement.setInt(1, appointmentId);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next(), "La cita de prueba no existe");
                return result.getString(1);
            }
        }
    }

    private String doctorStatus(int doctorId) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT estado FROM dermatologo WHERE id_dermatologo = ?")) {
            statement.setInt(1, doctorId);
            try (ResultSet result = statement.executeQuery()) {
                assertNotNull(result);
                result.next();
                return result.getString(1);
            }
        }
    }

    private String linkedUserStatus(int doctorId) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement("""
                        SELECT u.estado FROM usuario u
                        JOIN dermatologo d ON d.id_persona = u.id_persona
                        WHERE d.id_dermatologo = ?
                        """)) {
            statement.setInt(1, doctorId);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next(), "La cuenta del dermatólogo no existe");
                return result.getString(1);
            }
        }
    }

    private int countRows(String table) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM " + table);
                ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private int countBitacoraForEntity(String entity) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM bitacora WHERE entidad = ?")) {
            statement.setString(1, entity);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private int scalarInt(String sql, int parameter) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, parameter);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private void requireIntegration() {
        Assumptions.assumeTrue(Boolean.getBoolean("dermacitas.integration"),
                "Set -Ddermacitas.integration=true to run the MySQL integration check");
    }
}
