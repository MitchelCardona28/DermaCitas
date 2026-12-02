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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * JDBC access for appointment use cases CU-09 to CU-15.
 *
 * <p>
 * Every write runs inside {@link TransactionManager} so that the appointment,
 * its audit entry and the availability locks are committed or rolled back
 * together (RNF-05). Crossings (RN-01 to RN-03), future date and active
 * schedule (RN-04), service of the dermatologist specialty (RN-14) and the
 * status lifecycle (RN-06) are validated here, before persisting.
 * </p>
 *
 * <p>
 * The status codes stored in {@code cita.estado} follow the {@code CHECK}
 * constraint of {@code schema.sql}; the Spanish labels of RN-06 are only used
 * in the UI layer.
 * </p>
 *
 * <p>
 * Inside the {@link TransactionManager.TransactionalWork} lambdas the
 * {@code Connection} argument must always be used. Calling a method that takes a
 * {@code Connection} without forwarding that argument silently opens a second
 * pooled connection through {@link ConnectionFactory}, so the statement runs
 * outside the transaction and its locks and visibility no longer protect the
 * scheduling or rescheduling rules (RN-01 to RN-04, RNF-05).
 * </p>
 */
public class CitaDAO {

    /** Statuses used by the attendance and care scenarios of CU-15 (RF-16). */
    private static final Set<String> ATTENDANCE_STATES =
            Set.of("ASISTIDA", "NO_ASISTIDA", "ATENDIDA", "NO_ATENDIDA");

    /** Reception may only register the arrival, never the care result. */
    private static final Set<String> ARRIVAL_STATES =
            Set.of("ASISTIDA", "NO_ASISTIDA");

    /** The dermatologist may only record the care result (RF-16). */
    private static final Set<String> CARE_RESULT_STATES =
            Set.of("ATENDIDA", "NO_ATENDIDA");

    private static final String CITA_COLUMNS = """
            id_cita, id_paciente, id_dermatologo, id_servicio,
            id_consultorio, fecha, hora_inicio, estado
            """;

    /** Statuses that still occupy the dermatologist, office and patient slot. */
    private static final String OCCUPYING_STATES_CONDITION =
            "c.estado IN ('PROGRAMADA', 'ASISTIDA')";

    private static final String SERVICE_END_TIME =
            "ADDTIME(c.hora_inicio, SEC_TO_TIME(s.duracion_min * 60))";

    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    /**
     * Schedules a new appointment in {@code PROGRAMADA} state (CU-10, RF-11).
     *
     * @param idPaciente     active patient that will attend
     * @param idDermatologo  active dermatologist of the appointment
     * @param idServicio     active service that belongs to the dermatologist
     *                       specialty (RN-14)
     * @param idConsultorio  active office of the appointment
     * @param idUsuario      authenticated user that registers the appointment;
     *                       recorded in the audit log
     * @param date           appointment date
     * @param start          appointment start time
     * @return the persisted appointment
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if a business rule rejects the request
     */
    public Cita schedule(int idPaciente, int idDermatologo, int idServicio,
            int idConsultorio, int idUsuario, LocalDate date,
            LocalTime start) throws SQLException {
        requireValues(date, start);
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

    /**
     * Lists the agenda of one day (CU-14).
     *
     * <p>
     * Cancelled appointments are excluded: CU-12 states that cancelling frees
     * the slot and the notes of Tabla 9 state that the agenda only shows
     * appointments that still occupy it, therefore a cancelled appointment is
     * never listed as part of the daily agenda.
     * </p>
     *
     * @param date          day to list
     * @param idDermatologo optional dermatologist filter; {@code null} lists
     *                      every dermatologist
     * @return appointments of the day ordered by start time
     * @throws SQLException if the query fails
     */
    public List<Cita> listDaily(LocalDate date, Integer idDermatologo)
            throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("La fecha de consulta es obligatoria");
        }
        String sql = "SELECT " + CITA_COLUMNS
                + " FROM cita WHERE fecha = ?"
                + " AND estado <> 'CANCELADA'"
                + (idDermatologo == null ? "" : " AND id_dermatologo = ?")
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

    /**
     * Lists the appointments of one patient, most recent first (CU-13).
     *
     * @param idPaciente patient whose history is required
     * @return appointments of the patient
     * @throws SQLException if the query fails
     */
    public List<Cita> listForPatient(int idPaciente) throws SQLException {
        String sql = "SELECT " + CITA_COLUMNS
                + " FROM cita WHERE id_paciente = ? ORDER BY fecha DESC, hora_inicio";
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

    /**
     * Lists the appointment history of a person, used by the reception panel
     * (CU-15, RF-17).
     *
     * @param idPersona person whose patient history is required
     * @return appointments of every patient record linked to the person
     * @throws SQLException if the query fails
     */
    public List<Cita> listForPerson(int idPersona) throws SQLException {
        String sql = "SELECT c.id_cita, c.id_paciente, c.id_dermatologo,"
                + " c.id_servicio, c.id_consultorio, c.fecha, c.hora_inicio, c.estado"
                + " FROM cita c"
                + " JOIN paciente p ON p.id_paciente = c.id_paciente"
                + " WHERE p.id_persona = ?"
                + " ORDER BY c.fecha DESC, c.hora_inicio";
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

    /**
     * Lists the active dermatologists as {@code [id, fullName]} options
     * (RF-10).
     *
     * @return dermatologist options ordered by last name
     * @throws SQLException if the query fails
     */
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

    /**
     * Lists the active services as {@code [id, name]} options (RF-10).
     *
     * @return service options ordered by name
     * @throws SQLException if the query fails
     */
    public List<Object[]> listarServiciosActivos() throws SQLException {
        return listarOpciones("""
                SELECT s.id_servicio, s.nombre
                FROM servicio s
                JOIN especialidad e ON e.id_especialidad = s.id_especialidad
                WHERE s.estado = 'ACTIVO' AND e.estado = 'ACTIVO'
                ORDER BY s.nombre
                """);
    }

    /**
     * Lists the active offices as {@code [id, name]} options (RF-09, RF-10).
     *
     * @return office options ordered by name
     * @throws SQLException if the query fails
     */
    public List<Object[]> listarConsultoriosActivos() throws SQLException {
        return listarOpciones(
                "SELECT id_consultorio, nombre FROM consultorio "
                        + "WHERE estado = 'ACTIVO' ORDER BY nombre");
    }

    /**
     * Tells whether an appointment belongs to a patient, used to enforce the
     * ownership restriction of RN-05.
     *
     * @param idCita     appointment to check
     * @param idPaciente patient that must own it
     * @return {@code true} when the appointment belongs to the patient
     * @throws SQLException if the query fails
     */
    public boolean belongsToPatient(int idCita, int idPaciente)
            throws SQLException {
        return hasRelationship(
                "SELECT 1 FROM cita WHERE id_cita = ? AND id_paciente = ?",
                idCita, idPaciente);
    }

    /**
     * Tells whether an appointment is in the agenda of a dermatologist, used to
     * enforce that the dermatologist only updates its own agenda (RN-11).
     *
     * @param idCita        appointment to check
     * @param idDermatologo dermatologist that must own it
     * @return {@code true} when the appointment is in that agenda
     * @throws SQLException if the query fails
     */
    public boolean belongsToDermatologist(int idCita, int idDermatologo)
            throws SQLException {
        return hasRelationship(
                "SELECT 1 FROM cita WHERE id_cita = ? AND id_dermatologo = ?",
                idCita, idDermatologo);
    }

    /**
     * Calculates the free blocks of a day for the dermatologists able to
     * perform a service (CU-09, RF-10).
     *
     * <p>
     * The result only contains dermatologist, office, time and availability, so
     * it can be shown to an Auditor without exposing patient identities
     * (RN-11). Appointments in {@code ASISTIDA} state keep the slot occupied,
     * because the patient is already in the clinic.
     * </p>
     *
     * @param date       day to evaluate
     * @param idServicio service that defines the duration and the specialty
     * @return availability blocks ordered by start time
     * @throws SQLException if the query fails
     */
    public List<HorarioDisponible> disponibilidad(LocalDate date, int idServicio)
            throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("La fecha de consulta es obligatoria");
        }
        List<HorarioDisponible> blocks = new ArrayList<>();
        try (Connection connection = ConnectionFactory.getConnection()) {
            int duration = findDuration(connection, idServicio);
            List<int[]> schedules = new ArrayList<>();
            String sql = """
                    SELECT DISTINCT h.id_dermatologo, h.id_consultorio,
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
                                result.getTime("hora_inicio").toLocalTime()
                                        .toSecondOfDay(),
                                result.getTime("hora_fin").toLocalTime()
                                        .toSecondOfDay()
                        });
                    }
                }
            }
            for (int[] schedule : schedules) {
                LocalTime start = LocalTime.ofSecondOfDay(schedule[2]);
                LocalTime end = LocalTime.ofSecondOfDay(schedule[3]);
                while (!start.plusMinutes(duration).isAfter(end)) {
                    // Patient 0 never matches, so only the dermatologist and
                    // the office are checked when evaluating availability
                    boolean occupied = existsCrossing(connection, schedule[0],
                            schedule[1], 0, date, start, duration, null);
                    blocks.add(new HorarioDisponible(schedule[0], schedule[1],
                            start, !occupied));
                    start = start.plusMinutes(duration);
                }
            }
        }
        return blocks;
    }

    /**
     * Moves an appointment to a new date and time (CU-11, RF-12).
     *
     * @param idCita             appointment in {@code PROGRAMADA} state
     * @param date               new date
     * @param time               new start time
     * @param idUsuario          authenticated user that performs the change
     * @param minimumNoticeHours minimum notice for the current appointment;
     *                           only patients use a value greater than zero
     *                           (RN-05)
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if a business rule rejects the request
     */
    public void reprogramar(int idCita, LocalDate date, LocalTime time,
            int idUsuario, int minimumNoticeHours)
            throws SQLException {
        requireValues(date, time);
        TransactionManager.runAtomically("reprogramar cita", connection -> {
            Cita cita = lockScheduled(connection, idCita);
            AppointmentNoticePolicy.requireMinimumNotice(
                    cita.fecha(), cita.horaInicio(), minimumNoticeHours,
                    LocalDateTime.now());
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
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException(
                            "La cita ya no está disponible para reprogramar");
                }
            }
            bitacoraDAO.insert(connection, idUsuario, "MODIFICAR",
                    "cita", idCita, "Cita reprogramada");
            return null;
        });
    }

    /**
     * Cancels an appointment, stores the reason and frees the slot (CU-12,
     * RF-13).
     *
     * @param idCita             appointment in {@code PROGRAMADA} state
     * @param reason             cancellation reason, mandatory
     * @param idUsuario          authenticated user that cancels
     * @param minimumNoticeHours minimum notice for the current appointment;
     *                           only patients use a value greater than zero
     *                           (RN-05)
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if the reason is missing or a business
     *                                  rule rejects the request
     */
    public void cancelar(int idCita, String reason, int idUsuario,
            int minimumNoticeHours) throws SQLException {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo de cancelación es obligatorio");
        }
        String motivo = reason.trim();
        if (motivo.length() > 200) {
            throw new IllegalArgumentException(
                    "El motivo de cancelación no puede superar 200 caracteres");
        }
        TransactionManager.runAtomically("cancelar cita", connection -> {
            Cita cita = lockScheduled(connection, idCita);
            AppointmentNoticePolicy.requireMinimumNotice(
                    cita.fecha(), cita.horaInicio(), minimumNoticeHours,
                    LocalDateTime.now());
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE cita SET estado = 'CANCELADA', motivo_cancelacion = ?, "
                            + "fecha_modificacion = NOW() WHERE id_cita = ?")) {
                statement.setString(1, motivo);
                statement.setInt(2, idCita);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException(
                            "La cita ya no está disponible para cancelar");
                }
            }
            bitacoraDAO.insert(connection, idUsuario, "CANCELAR",
                    "cita", idCita, "Cita cancelada");
            return null;
        });
    }

    /**
     * Registers the patient arrival with the {@code ASISTIDA} status (CU-15,
     * RF-16, RF-17).
     *
     * @param idCita    appointment in {@code PROGRAMADA} state
     * @param idUsuario reception user that registers the arrival
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if the transition is not allowed
     */
    public void registrarIngreso(int idCita, int idUsuario) throws SQLException {
        updateStatus(idCita, "ASISTIDA", idUsuario, true);
    }

    /**
     * Records the attendance or care result of an appointment (CU-15, RF-16).
     *
     * @param idCita    appointment to update
     * @param state     one of {@code ASISTIDA}, {@code NO_ASISTIDA},
     *                  {@code ATENDIDA} or {@code NO_ATENDIDA}
     * @param idUsuario user performing the change, recorded in the audit log
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if the status is invalid or the
     *                                  transition is not allowed
     */
    public void cambiarEstado(int idCita, String state, int idUsuario)
            throws SQLException {
        updateStatus(idCita, state, idUsuario, false);
    }

    /**
     * Records the care result of an appointment on behalf of a dermatologist,
     * verifying inside the transaction that the appointment is in that
     * dermatologist agenda (RF-16, RN-11).
     *
     * @param idCita        appointment to close
     * @param state         {@code ATENDIDA} or {@code NO_ATENDIDA}
     * @param idDermatologo dermatologist that owns the appointment
     * @param idUsuario     authenticated user, recorded in the audit log
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if the status is invalid
     * @throws SecurityException        if the appointment is not in the
     *                                  dermatologist agenda
     */
    public void registrarAtencion(int idCita, String state, int idDermatologo,
            int idUsuario) throws SQLException {
        if (!CARE_RESULT_STATES.contains(state)) {
            throw new IllegalArgumentException(
                    "El resultado de atención debe ser ATENDIDA o NO_ATENDIDA");
        }
        updateStatus(idCita, state, idUsuario, false, idDermatologo);
    }

    /**
     * Applies an attendance status change requested by CU-15 (RF-16).
     *
     * <p>
     * Reception registers the arrival as {@code ASISTIDA} ({@code checkIn ==
     * true}) from a {@code PROGRAMADA} appointment; the dermatologist records
     * {@code ATENDIDA} or {@code NO_ATENDIDA} ({@code checkIn == false}) from a
     * {@code PROGRAMADA} or {@code ASISTIDA} appointment. Both paths run in one
     * atomic transaction together with the audit entry (RNF-05, RN-12).
     * </p>
     *
     * @param idCita    appointment to update
     * @param state     target status declared by RN-06
     * @param idUsuario user performing the change, recorded in the audit log
     * @param checkIn   {@code true} when reception registers the patient arrival
     * @param idDermatologo when not {@code null}, the appointment must be in
     *                      this dermatologist agenda
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if the status is invalid or the
     *                                  transition is not allowed
     */
    private void updateStatus(int idCita, String state, int idUsuario,
            boolean checkIn) throws SQLException {
        updateStatus(idCita, state, idUsuario, checkIn, null);
    }

    /**
     * Applies an attendance status change, optionally restricted to one
     * dermatologist agenda.
     *
     * <p>
     * The row is locked with {@code SELECT ... FOR UPDATE} so two concurrent
     * check-ins or attendance marks on the same appointment serialize instead
     * of both succeeding (RNF-05). Specialized transitions are rejected because
     * the attending patient can no longer be marked as absent:
     * {@code ASISTIDA} and {@code ATENDIDA} are only reachable from their
     * previous states.
     * </p>
     *
     * @param idCita        appointment to update
     * @param state         target status
     * @param idUsuario     user performing the change
     * @param checkIn       {@code true} when it is a reception check-in
     * @param idDermatologo when not {@code null}, the appointment must be in
     *                      this dermatologist agenda
     * @throws SQLException             if the database operation fails
     * @throws IllegalArgumentException if the status or the transition is not
     *                                  allowed
     * @throws SecurityException        if the dermatologist does not own the
     *                                  appointment
     */
    private void updateStatus(int idCita, String state, int idUsuario,
            boolean checkIn, Integer idDermatologo) throws SQLException {
        if (!ATTENDANCE_STATES.contains(state)) {
            throw new IllegalArgumentException("Estado de atención inválido");
        }
        if (checkIn && !ARRIVAL_STATES.contains(state)) {
            throw new IllegalArgumentException(
                    "El ingreso del paciente debe registrarse como ASISTIDA");
        }
        TransactionManager.runAtomically("actualizar estado de cita", connection -> {
            lockForStatusChange(connection, idCita, idDermatologo);
            // One placeholder per bound value; indexes start at 1, never 0
            String sql = checkIn
                    ? "UPDATE cita SET estado = ?, hora_llegada = NOW(), "
                            + "fecha_modificacion = NOW() "
                            + "WHERE id_cita = ? AND estado = 'PROGRAMADA'"
                    : "UPDATE cita SET estado = ?, fecha_modificacion = NOW() "
                            + "WHERE id_cita = ? AND estado IN (" + previousStatesFor(state)
                            + ")";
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

    /**
     * Returns the quoted status list an appointment must be in to move to
     * {@code state}.
     */
    private String previousStatesFor(String state) {
        return switch (state) {
            // The dermatologist may close a walk-in or an already checked in patient
            case "ATENDIDA", "NO_ATENDIDA" -> "'PROGRAMADA', 'ASISTIDA'";
            // Reception marks a no-show only while the appointment is still open
            case "NO_ASISTIDA" -> "'PROGRAMADA'";
            // Registering the arrival again requires a free appointment
            default -> "'PROGRAMADA'";
        };
    }

    private boolean existsCrossing(Connection connection, int dermatologistId,
            int officeId, int patientId, LocalDate date,
            LocalTime start, int duration,
            Integer excludedCitaId) throws SQLException {
        String sql = "SELECT 1 FROM cita c"
                + " JOIN servicio s ON s.id_servicio = c.id_servicio"
                + " WHERE " + OCCUPYING_STATES_CONDITION
                + " AND c.fecha = ?"
                + " AND (? < " + SERVICE_END_TIME + " AND ADDTIME(?, SEC_TO_TIME(? * 60))"
                + " > c.hora_inicio)"
                + " AND (c.id_dermatologo = ? OR c.id_consultorio = ? OR c.id_paciente = ?)"
                + (excludedCitaId == null ? "" : " AND c.id_cita <> ?");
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
        String sql = "SELECT " + CITA_COLUMNS
                + " FROM cita WHERE id_cita = ? AND estado = 'PROGRAMADA' FOR UPDATE";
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
     * both succeeding (RNF-05). Cancelled appointments are never transitioned,
     * in line with RN-06.
     * </p>
     *
     * @param connection    transactional connection supplied by
     *                      {@link TransactionManager}
     * @param idCita        appointment whose status is about to change
     * @param idDermatologo optional dermatologist that must own the appointment
     * @throws SQLException             if the lock cannot be taken
     * @throws IllegalArgumentException if the appointment does not exist or is
     *                                  already CANCELADA
     * @throws SecurityException        if the dermatologist does not own it
     */
    private void lockForStatusChange(Connection connection, int idCita,
            Integer idDermatologo) throws SQLException {
        String sql = "SELECT estado, id_dermatologo FROM cita "
                + "WHERE id_cita = ? FOR UPDATE";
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
                if (idDermatologo != null
                        && result.getInt("id_dermatologo") != idDermatologo) {
                    throw new SecurityException(
                            "El dermatólogo solo puede actualizar su propia agenda");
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
        try (PreparedStatement statement = connection.prepareStatement(
                sql + " FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(error);
                }
            }
        }
    }

    /**
     * Validates RN-14 and RN-04 inside the transaction: the service belongs to
     * the dermatologist specialty, all records are active and the appointment
     * fits completely inside an active schedule of the selected office.
     */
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
                            "Servicio, especialidad u horario no coinciden");
                }
            }
        }
    }

    private void validateFuture(LocalDate date, LocalTime time) {
        LocalDateTime now = LocalDateTime.now();
        if (!date.atTime(time).isAfter(now)) {
            throw new IllegalArgumentException(
                    "La cita debe estar en una fecha y hora futura");
        }
    }

    private void requireValues(LocalDate date, LocalTime time) {
        if (date == null || time == null) {
            throw new IllegalArgumentException("La fecha y la hora son obligatorias");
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
