package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.config.TransactionManager;
import com.mycompany.dermacitas.model.Cita;
import com.mycompany.dermacitas.model.HorarioDisponible;
import com.mycompany.dermacitas.util.AppointmentNoticePolicy;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** JDBC access for appointment use cases CU-09 to CU-15. */
public class CitaDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public Cita schedule(int idPaciente, int idDermatologo, int idServicio,
            int idConsultorio, int idUsuario, LocalDate date,
            LocalTime start) throws SQLException {
        return TransactionManager.inTransaction("agendar cita", connection -> {
            int duration = findDuration(connection, idServicio);
            validateFuture(date, start);
            lockResources(connection, idDermatologo, idConsultorio, idPaciente);
            validateServiceAndSchedule(connection, idDermatologo,
                    idServicio, idConsultorio, date, start, duration);
            if (existsCrossing(connection, idDermatologo, idConsultorio,
                    idPaciente, date, start, duration, null)) {
                throw new IllegalArgumentException(
                        "Existe un cruce de dermatólogo, consultorio o paciente");
            }

            String sql = """
                    INSERT INTO cita
                    (id_paciente, id_dermatologo, id_servicio, id_consultorio,
                     id_usuario_registra, fecha, hora_inicio, estado)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 'PROGRAMADA')
                    """;
            int id;
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, idPaciente);
                statement.setInt(2, idDermatologo);
                statement.setInt(3, idServicio);
                statement.setInt(4, idConsultorio);
                statement.setInt(5, idUsuario);
                statement.setDate(6, Date.valueOf(date));
                statement.setTime(7, Time.valueOf(start));
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("No se generó el identificador de cita");
                    }
                    id = keys.getInt(1);
                }
            }
            bitacoraDAO.insert(connection, idUsuario, "CREAR", "cita",
                    id, "Cita registrada en estado PROGRAMADA");
            return new Cita(id, idPaciente, idDermatologo, idServicio,
                    idConsultorio, date, start, "PROGRAMADA");
        });
    }

    public List<Cita> listDaily(LocalDate date, Integer idDermatologo)
            throws SQLException {
        String sql = """
                SELECT id_cita, id_paciente, id_dermatologo, id_servicio,
                       id_consultorio, fecha, hora_inicio, estado
                FROM cita WHERE fecha = ?
                """ + (idDermatologo == null ? "" : " AND id_dermatologo = ? ")
                + " ORDER BY hora_inicio";
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(date));
            if (idDermatologo != null) {
                statement.setInt(2, idDermatologo);
            }
            try (ResultSet result = statement.executeQuery()) {
                List<Cita> citas = new ArrayList<>();
                while (result.next()) {
                    citas.add(mapCita(result));
                }
                return citas;
            }
        }
    }

    public List<Cita> listForPatient(int idPaciente) throws SQLException {
        String sql = """
                SELECT id_cita, id_paciente, id_dermatologo, id_servicio,
                       id_consultorio, fecha, hora_inicio, estado
                FROM cita WHERE id_paciente = ? ORDER BY fecha DESC, hora_inicio
                """;
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idPaciente);
            try (ResultSet result = statement.executeQuery()) {
                List<Cita> citas = new ArrayList<>();
                while (result.next()) {
                    citas.add(mapCita(result));
                }
                return citas;
            }
        }
    }

    public List<Cita> listForPerson(int idPersona) throws SQLException {
        String sql = """
                SELECT c.id_cita, c.id_paciente, c.id_dermatologo, c.id_servicio,
                       c.id_consultorio, c.fecha, c.hora_inicio, c.estado
                FROM cita c
                JOIN paciente p ON p.id_paciente = c.id_paciente
                WHERE p.id_persona = ?
                ORDER BY c.fecha DESC, c.hora_inicio
                """;
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idPersona);
            try (ResultSet result = statement.executeQuery()) {
                List<Cita> citas = new ArrayList<>();
                while (result.next()) {
                    citas.add(mapCita(result));
                }
                return citas;
            }
        }
    }

    public List<Object[]> listarDermatologosActivos() throws SQLException {
        return listarOpciones("""
                SELECT d.id_dermatologo,
                       CONCAT(p.nombres, ' ', p.apellidos)
                FROM dermatologo d
                JOIN persona p ON p.id_persona = d.id_persona
                JOIN especialidad e ON e.id_especialidad = d.id_especialidad
                WHERE d.estado = 'ACTIVO' AND e.estado = 'ACTIVO'
                ORDER BY p.apellidos, p.nombres
                """);
    }

    public List<Object[]> listarServiciosActivos() throws SQLException {
        return listarOpciones("""
                SELECT s.id_servicio, s.nombre
                FROM servicio s
                JOIN especialidad e ON e.id_especialidad = s.id_especialidad
                WHERE s.estado = 'ACTIVO' AND e.estado = 'ACTIVO'
                ORDER BY s.nombre
                """);
    }

    public List<Object[]> listarConsultoriosActivos() throws SQLException {
        return listarOpciones(
                "SELECT id_consultorio, nombre FROM consultorio "
                        + "WHERE estado = 'ACTIVO' ORDER BY nombre");
    }

    private List<Object[]> listarOpciones(String sql) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            List<Object[]> options = new ArrayList<>();
            while (result.next()) {
                options.add(new Object[] { result.getInt(1), result.getString(2) });
            }
            return options;
        }
    }

    public boolean belongsToPatient(int idCita, int idPaciente)
            throws SQLException {
        return hasRelationship(
                "SELECT 1 FROM cita WHERE id_cita = ? AND id_paciente = ?",
                idCita, idPaciente);
    }

    public List<HorarioDisponible> disponibilidad(LocalDate date, int idServicio)
            throws SQLException {
        List<HorarioDisponible> blocks = new ArrayList<>();
        try (Connection connection = ConnectionFactory.getConnection()) {
            int duration = findDuration(connection, idServicio);
            List<int[]> schedules = new ArrayList<>();
            String sql = """
                    SELECT h.id_dermatologo, h.id_consultorio,
                           h.hora_inicio, h.hora_fin
                    FROM horario_atencion h
                    JOIN dermatologo d ON d.id_dermatologo = h.id_dermatologo
                    JOIN servicio s ON s.id_especialidad = d.id_especialidad
                    JOIN especialidad e ON e.id_especialidad = d.id_especialidad
                    WHERE h.estado = 'ACTIVO'
                      AND d.estado = 'ACTIVO'
                      AND s.estado = 'ACTIVO'
                      AND e.estado = 'ACTIVO'
                      AND h.dia_semana = DAYOFWEEK(?)
                      AND s.id_servicio = ?
                    ORDER BY h.hora_inicio
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setDate(1, Date.valueOf(date));
                statement.setInt(2, idServicio);
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        schedules.add(new int[] {
                                result.getInt("id_dermatologo"),
                                result.getInt("id_consultorio"),
                                result.getTime("hora_inicio").toLocalTime().toSecondOfDay(),
                                result.getTime("hora_fin").toLocalTime().toSecondOfDay()
                        });
                    }
                }
            }
            for (int[] schedule : schedules) {
                LocalTime start = LocalTime.ofSecondOfDay(schedule[2]);
                LocalTime end = LocalTime.ofSecondOfDay(schedule[3]);
                while (!start.plusMinutes(duration).isAfter(end)) {
                    boolean busy = existsCrossing(connection, schedule[0],
                            schedule[1], 0, date, start, duration, null);
                    blocks.add(new HorarioDisponible(schedule[0],
                            schedule[1], start, !busy));
                    start = start.plusMinutes(duration);
                }
            }
        }
        return blocks;
    }

    public boolean belongsToDermatologist(int idCita, int idDermatologo)
            throws SQLException {
        return hasRelationship(
                "SELECT 1 FROM cita WHERE id_cita = ? AND id_dermatologo = ?",
                idCita, idDermatologo);
    }

    public void reprogramar(int idCita, LocalDate date, LocalTime time,
            int idUsuario, int minimumNoticeHours)
            throws SQLException {
        TransactionManager.runAtomically("reprogramar cita", connection -> {
            Cita cita = lockScheduled(connection, idCita);
            AppointmentNoticePolicy.requireMinimumNotice(
                    cita.fecha(), cita.horaInicio(), minimumNoticeHours,
                    java.time.LocalDateTime.now());
            int duration = findDuration(connection, cita.idServicio());
            validateFuture(date, time);
            lockResources(connection, cita.idDermatologo(),
                    cita.idConsultorio(), cita.idPaciente());
            validateServiceAndSchedule(connection, cita.idDermatologo(),
                    cita.idServicio(), cita.idConsultorio(), date, time, duration);
            if (existsCrossing(connection, cita.idDermatologo(),
                    cita.idConsultorio(), cita.idPaciente(),
                    date, time, duration, idCita)) {
                throw new IllegalArgumentException("El nuevo horario presenta un cruce");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE cita SET fecha = ?, hora_inicio = ?, "
                            + "fecha_modificacion = NOW() WHERE id_cita = ?")) {
                statement.setDate(1, Date.valueOf(date));
                statement.setTime(2, Time.valueOf(time));
                statement.setInt(3, idCita);
                statement.executeUpdate();
            }
            bitacoraDAO.insert(connection, idUsuario, "MODIFICAR",
                    "cita", idCita, "Cita reprogramada");
            return null;
        });
    }

    public void cancelar(int idCita, String reason, int idUsuario,
            int minimumNoticeHours) throws SQLException {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo de cancelación es obligatorio");
        }
        TransactionManager.runAtomically("cancelar cita", connection -> {
            Cita cita = lockScheduled(connection, idCita);
            AppointmentNoticePolicy.requireMinimumNotice(
                    cita.fecha(), cita.horaInicio(), minimumNoticeHours,
                    java.time.LocalDateTime.now());
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE cita SET estado = 'CANCELADA', motivo_cancelacion = ?, "
                            + "fecha_modificacion = NOW() WHERE id_cita = ?")) {
                statement.setString(1, reason.trim());
                statement.setInt(2, idCita);
                statement.executeUpdate();
            }
            bitacoraDAO.insert(connection, idUsuario, "CANCELAR",
                    "cita", idCita, "Cita cancelada");
            return null;
        });
    }

    public void registrarIngreso(int idCita, int idUsuario) throws SQLException {
        updateStatus(idCita, "ASISTIDA", idUsuario, true);
    }

    public void cambiarEstado(int idCita, String state, int idUsuario)
            throws SQLException {
        updateStatus(idCita, state, idUsuario, false);
    }

    /**
     * Applies an attendance status change requested by CU-15 (RF-16).
     *
     * <p>
     * Reception registers the arrival as {@code ASISTIDA} ({@code checkIn ==
     * true}) and the dermatologist records {@code ATENDIDA} or {@code
     * NO_ATENDIDA} ({@code checkIn == false}); the latter is only allowed from a
     * {@code PROGRAMADA} or {@code ASISTIDA} appointment. Both paths run in one
     * atomic transaction together with the audit entry (RNF-05, RN-12).
     * </p>
     *
     * @param idCita    appointment to update
     * @param state     target status from RN-06
     * @param idUsuario user performing the change, recorded in the audit log
     * @param checkIn   {@code true} when reception registers the patient arrival
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if the status is invalid or the
     *                                  transition is not allowed
     */
    private void updateStatus(int idCita, String state, int idUsuario,
            boolean checkIn) throws SQLException {
        if (!Set.of("ASISTIDA", "NO_ASISTIDA", "ATENDIDA", "NO_ATENDIDA")
                .contains(state)) {
            throw new IllegalArgumentException("Estado de atención inválido");
        }
        TransactionManager.runAtomically("actualizar estado de cita", connection -> {
            // Blocks the row so concurrent updates serialize (RNF-05)
            lockForStatusChange(connection, idCita);
            // One placeholder per bound value; indexes start at 1, never 0
            String sql = checkIn
                    ? "UPDATE cita SET estado = ?, hora_llegada = NOW(), "
                            + "fecha_modificacion = NOW() "
                            + "WHERE id_cita = ? AND estado = 'PROGRAMADA'"
                    : "UPDATE cita SET estado = ?, fecha_modificacion = NOW() "
                            + "WHERE id_cita = ? "
                            + "AND estado IN ('PROGRAMADA', 'ASISTIDA')";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, state);
                statement.setInt(2, idCita);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException(
                            "La cita no permite el cambio de estado solicitado");
                }
            }
            bitacoraDAO.insert(connection, idUsuario, "MODIFICAR",
                    "cita", idCita, "Estado cambiado a " + state);
            return null;
        });
    }

    private boolean existsCrossing(Connection connection, int dermatologistId,
            int officeId, int patientId, LocalDate date,
            LocalTime start, int duration,
            Integer excludedCitaId) throws SQLException {
        String sql = """
                SELECT 1
                FROM cita c
                JOIN servicio s ON s.id_servicio = c.id_servicio
                WHERE c.estado <> 'CANCELADA'
                  AND c.fecha = ?
                  AND (? < ADDTIME(c.hora_inicio, SEC_TO_TIME(s.duracion_min * 60))
                       AND ADDTIME(?, SEC_TO_TIME(? * 60)) > c.hora_inicio)
                  AND (c.id_dermatologo = ? OR c.id_consultorio = ? OR c.id_paciente = ?)
                """ + (excludedCitaId == null ? "" : " AND c.id_cita <> ?");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(date));
            statement.setTime(2, Time.valueOf(start));
            statement.setTime(3, Time.valueOf(start));
            statement.setInt(4, duration);
            statement.setInt(5, dermatologistId);
            statement.setInt(6, officeId);
            statement.setInt(7, patientId);
            if (excludedCitaId != null) {
                statement.setInt(8, excludedCitaId);
            }
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private Cita lockScheduled(Connection connection, int idCita)
            throws SQLException {
        String sql = """
                SELECT id_cita, id_paciente, id_dermatologo, id_servicio,
                       id_consultorio, fecha, hora_inicio, estado
                FROM cita WHERE id_cita = ? AND estado = 'PROGRAMADA' FOR UPDATE
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idCita);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "La cita no existe o no está en estado PROGRAMADA");
                }
                return mapCita(result);
            }
        }
    }

    /**
     * Locks one appointment so its status can be changed atomically and rejects
     * cancelled appointments.
     *
     * <p>
     * The row is locked with {@code SELECT ... FOR UPDATE}, so two concurrent
     * check-ins or attendance marks on the same appointment serialize instead of
     * both succeeding (RNF-05). Cancelled appointments are never transitioned, in
     * line with RN-06.
     * </p>
     *
     * @param connection transactional connection supplied by
     *                   {@link TransactionManager}
     * @param idCita     appointment whose status is about to change
     * @throws SQLException             if the lock cannot be taken
     * @throws IllegalArgumentException if the appointment does not exist or is
     *                                  already CANCELADA
     */
    private void lockForStatusChange(Connection connection, int idCita)
            throws SQLException {
        String sql = "SELECT estado FROM cita WHERE id_cita = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idCita);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("La cita no existe");
                }
                if ("CANCELADA".equals(result.getString("estado"))) {
                    throw new IllegalArgumentException(
                            "Una cita cancelada no puede cambiar de estado");
                }
            }
        }
    }

    private int findDuration(Connection connection, int idServicio)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT duracion_min FROM servicio WHERE id_servicio = ?")) {
            statement.setInt(1, idServicio);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("El servicio no existe");
                }
                return result.getInt(1);
            }
        }
    }

    private void lockResources(Connection connection, int dermatologistId,
            int officeId, int patientId) throws SQLException {
        lockRow(connection, "SELECT id_dermatologo FROM dermatologo "
                + "WHERE id_dermatologo = ? AND estado = 'ACTIVO'",
                dermatologistId, "El dermatólogo no está activo");
        lockRow(connection, "SELECT id_consultorio FROM consultorio "
                + "WHERE id_consultorio = ? AND estado = 'ACTIVO'",
                officeId, "El consultorio no está activo");
        lockRow(connection, "SELECT id_paciente FROM paciente "
                + "WHERE id_paciente = ? AND estado = 'ACTIVO'",
                patientId, "El paciente no está activo");
    }

    private void lockRow(Connection connection, String sql, int id, String error)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql + " FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(error);
                }
            }
        }
    }

    private void validateServiceAndSchedule(Connection connection, int dermatologistId,
            int serviceId, int officeId,
            LocalDate date, LocalTime start,
            int duration) throws SQLException {
        String sql = """
                SELECT 1
                FROM dermatologo d
                JOIN servicio s ON s.id_especialidad = d.id_especialidad
                               AND s.id_servicio = ?
                JOIN especialidad e ON e.id_especialidad = d.id_especialidad
                JOIN horario_atencion h ON h.id_dermatologo = d.id_dermatologo
                                       AND h.id_consultorio = ?
                                       AND h.estado = 'ACTIVO'
                                       AND h.dia_semana = DAYOFWEEK(?)
                WHERE d.id_dermatologo = ?
                  AND d.estado = 'ACTIVO'
                  AND s.estado = 'ACTIVO'
                  AND e.estado = 'ACTIVO'
                  AND TIME(?) >= h.hora_inicio
                  AND ADDTIME(TIME(?), SEC_TO_TIME(? * 60)) <= h.hora_fin
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, serviceId);
            statement.setInt(2, officeId);
            statement.setDate(3, Date.valueOf(date));
            statement.setInt(4, dermatologistId);
            statement.setTime(5, Time.valueOf(start));
            statement.setTime(6, Time.valueOf(start));
            statement.setInt(7, duration);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "Servicio, especialidad o horario no coinciden");
                }
            }
        }
    }

    private void validateFuture(LocalDate date, LocalTime time) {
        if (date.isBefore(LocalDate.now())
                || (date.equals(LocalDate.now()) && !time.isAfter(LocalTime.now()))) {
            throw new IllegalArgumentException(
                    "La cita debe estar en una fecha y hora futura");
        }
    }

    private boolean hasRelationship(String sql, int idCita, int relatedId)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idCita);
            statement.setInt(2, relatedId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private Cita mapCita(ResultSet result) throws SQLException {
        return new Cita(
                result.getInt("id_cita"),
                result.getInt("id_paciente"),
                result.getInt("id_dermatologo"),
                result.getInt("id_servicio"),
                result.getInt("id_consultorio"),
                result.getDate("fecha").toLocalDate(),
                result.getTime("hora_inicio").toLocalTime(),
                result.getString("estado"));
    }
}
