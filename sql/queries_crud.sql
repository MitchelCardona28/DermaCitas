-- DermaCitas | Consultas por requerimiento funcional RF-01 a RF-26.
-- Usar PreparedStatement para todos los parámetros (marcadores ?); no concatenar
-- datos recibidos. Las autorizaciones por rol y propiedad se verifican también
-- en la capa de aplicación. Ejecutar escrituras de varios pasos en transacción.
USE dermacitas;

-- MÓDULO: SEGURIDAD Y USUARIOS

-- RF-01. Consultar credenciales; comparar el hash en la aplicación y actualizar
-- ultimo_acceso únicamente después de autenticar correctamente.
SELECT u.id_usuario, u.nombre_usuario, u.contrasena_hash, u.estado,
       r.nombre AS rol
FROM usuario u
JOIN rol r ON r.id_rol = u.id_rol
WHERE u.nombre_usuario = ?;
UPDATE usuario SET ultimo_acceso = NOW()
WHERE id_usuario = ? AND estado = 'ACTIVO';

-- RF-02. Consultar el rol de una cuenta autenticada.
SELECT r.nombre AS rol
FROM usuario u
JOIN rol r ON r.id_rol = u.id_rol
WHERE u.id_usuario = ? AND u.estado = 'ACTIVO';

-- RF-03. Actualizar contraseña solo de la cuenta activa autenticada.
UPDATE usuario
SET contrasena_hash = ?
WHERE id_usuario = ? AND estado = 'ACTIVO';

-- RF-04. Crear cuenta de personal: insertar persona y usuario en una transacción;
-- recuperar id_persona con getGeneratedKeys(). Un duplicado debe reportarse.
INSERT INTO persona
(tipo_documento, numero_documento, nombres, apellidos, fecha_nacimiento,
 telefono, correo, direccion)
VALUES (?, ?, ?, ?, ?, ?, ?, ?);
INSERT INTO usuario
(id_persona, id_rol, nombre_usuario, contrasena_hash)
VALUES (?, ?, ?, ?);
SELECT u.id_usuario, u.nombre_usuario,
       CONCAT(p.nombres, ' ', p.apellidos) AS persona, r.nombre AS rol, u.estado
FROM usuario u
JOIN persona p ON p.id_persona = u.id_persona
JOIN rol r ON r.id_rol = u.id_rol
ORDER BY u.nombre_usuario;
UPDATE usuario SET id_rol = ? WHERE id_usuario = ?;
UPDATE usuario SET estado = 'INACTIVO' WHERE id_usuario = ?;

-- MÓDULO: PACIENTES Y CATÁLOGOS

-- RF-05. Registrar paciente y crear su cuenta (una transacción atómica).
START TRANSACTION;
INSERT INTO persona
(tipo_documento, numero_documento, nombres, apellidos, fecha_nacimiento,
 telefono, correo, direccion)
VALUES (?, ?, ?, ?, ?, ?, ?, ?);
-- Recuperar la llave generada en Java.
INSERT INTO paciente (id_persona, fecha_registro)
VALUES (?, CURDATE());
INSERT INTO usuario (id_persona, id_rol, nombre_usuario, contrasena_hash)
SELECT ?, r.id_rol, ?, ?
FROM rol r
WHERE r.nombre = 'Paciente';
COMMIT;

-- RF-06. Consultar y modificar datos propios/de paciente autorizado.
SELECT pa.id_paciente, p.id_persona, p.nombres, p.apellidos,
       p.telefono, p.correo
FROM persona p
JOIN paciente pa ON pa.id_persona = p.id_persona
WHERE p.tipo_documento = ? AND p.numero_documento = ?;
UPDATE persona
SET telefono = ?, correo = ?, direccion = ?
WHERE id_persona = ?;

-- RF-07. Gestionar especialidades y servicios; las bajas son lógicas.
INSERT INTO especialidad (nombre, descripcion) VALUES (?, ?);
UPDATE especialidad SET nombre = ?, descripcion = ?
WHERE id_especialidad = ?;
UPDATE especialidad SET estado = 'INACTIVO'
WHERE id_especialidad = ?;
INSERT INTO servicio
(id_especialidad, nombre, descripcion, duracion_min, precio)
VALUES (?, ?, ?, ?, ?);
UPDATE servicio
SET id_especialidad = ?, nombre = ?, descripcion = ?, duracion_min = ?,
    precio = ?
WHERE id_servicio = ?;
UPDATE servicio SET estado = 'INACTIVO'
WHERE id_servicio = ?;

-- RF-08. Crear dermatólogo y su usuario con la misma persona y rol Dermatólogo.
START TRANSACTION;
INSERT INTO persona
(tipo_documento, numero_documento, nombres, apellidos, fecha_nacimiento,
 telefono, correo, direccion)
VALUES (?, ?, ?, ?, ?, ?, ?, ?);
-- Recuperar id_persona con getGeneratedKeys().
INSERT INTO dermatologo (id_persona, id_especialidad, registro_medico)
VALUES (?, ?, ?);
INSERT INTO usuario (id_persona, id_rol, nombre_usuario, contrasena_hash)
SELECT ?, r.id_rol, ?, ?
FROM rol r
WHERE r.nombre = 'Dermatólogo';
COMMIT;
UPDATE dermatologo
SET id_especialidad = ?, registro_medico = ?
WHERE id_dermatologo = ?;
-- Baja lógica coordinada con la desactivación de la cuenta (una transacción).
START TRANSACTION;
UPDATE dermatologo SET estado = 'INACTIVO'
WHERE id_dermatologo = ?;
UPDATE usuario u
JOIN dermatologo d ON d.id_persona = u.id_persona
SET u.estado = 'INACTIVO'
WHERE d.id_dermatologo = ?;
COMMIT;

-- RF-09. Gestionar consultorios y horarios. Validar cruces de jornada en Java,
-- dentro de transacción; las restricciones locales también están en schema.sql.
INSERT INTO consultorio (nombre, ubicacion) VALUES (?, ?);
UPDATE consultorio SET nombre = ?, ubicacion = ?
WHERE id_consultorio = ?;
UPDATE consultorio SET estado = 'INACTIVO'
WHERE id_consultorio = ?;
INSERT INTO horario_atencion
(id_dermatologo, id_consultorio, dia_semana, hora_inicio, hora_fin)
VALUES (?, ?, ?, ?, ?);
SELECT 1
FROM horario_atencion h
WHERE h.estado = 'ACTIVO'
  AND h.dia_semana = ?
  AND (h.id_dermatologo = ? OR h.id_consultorio = ?)
  AND h.hora_inicio < ?
  AND h.hora_fin > ?
LIMIT 1;
UPDATE horario_atencion
SET id_dermatologo = ?, id_consultorio = ?, dia_semana = ?,
    hora_inicio = ?, hora_fin = ?
WHERE id_horario = ?;
UPDATE horario_atencion SET estado = 'INACTIVO'
WHERE id_horario = ?;

-- MÓDULO: CITAS

-- RF-10. Horarios vigentes y franjas ya ocupadas para dermatólogo y fecha.
SELECT h.hora_inicio, h.hora_fin, c.id_consultorio, c.nombre AS consultorio
FROM horario_atencion h
JOIN consultorio c ON c.id_consultorio = h.id_consultorio
WHERE h.id_dermatologo = ?
  AND h.dia_semana = DAYOFWEEK(?)
  AND h.estado = 'ACTIVO';
SELECT ci.hora_inicio,
       ADDTIME(ci.hora_inicio, SEC_TO_TIME(s.duracion_min * 60)) AS hora_fin
FROM cita ci
JOIN servicio s ON s.id_servicio = ci.id_servicio
WHERE ci.id_dermatologo = ?
  AND ci.fecha = ?
  AND ci.estado = 'PROGRAMADA'
ORDER BY ci.hora_inicio;

-- RF-11. Agendar cita (parámetros repetidos para las validaciones). Ejecutar
-- en transacción; si no se inserta una fila, informar que el horario no está
-- disponible. La capa de aplicación valida también los cruces concurrentes.
INSERT INTO cita
(id_paciente, id_dermatologo, id_servicio, id_consultorio,
 id_usuario_registra, fecha, hora_inicio)
SELECT ?, d.id_dermatologo, s.id_servicio, ?, ?, ?, ?
FROM dermatologo d
JOIN servicio s ON s.id_servicio = ?
WHERE d.id_dermatologo = ?
  AND d.estado = 'ACTIVO'
  AND s.estado = 'ACTIVO'
  AND s.id_especialidad = d.id_especialidad
  AND TIMESTAMP(?, ?) > NOW()
  AND EXISTS (
      SELECT 1
      FROM horario_atencion h
      WHERE h.id_dermatologo = d.id_dermatologo
        AND h.id_consultorio = ?
        AND h.dia_semana = DAYOFWEEK(?)
        AND h.estado = 'ACTIVO'
        AND ? >= h.hora_inicio
        AND ADDTIME(?, SEC_TO_TIME(s.duracion_min * 60)) <= h.hora_fin
  )
  AND NOT EXISTS (
      SELECT 1
      FROM cita c
      JOIN servicio sc ON sc.id_servicio = c.id_servicio
      WHERE c.fecha = ?
        AND c.estado = 'PROGRAMADA'
        AND (c.id_dermatologo = d.id_dermatologo
             OR c.id_consultorio = ?
             OR c.id_paciente = ?)
        AND c.hora_inicio < ADDTIME(?, SEC_TO_TIME(s.duracion_min * 60))
        AND ADDTIME(c.hora_inicio, SEC_TO_TIME(sc.duracion_min * 60)) > ?
  );

-- RF-12. Reprogramar cita (consulta de disponibilidad equivalente a RF-11).
-- Aplicar propiedad del paciente y antelación solo al rol Paciente; personal
-- autorizado omite las dos últimas condiciones.
UPDATE cita c
JOIN servicio s ON s.id_servicio = c.id_servicio
SET c.fecha = ?, c.hora_inicio = ?, c.fecha_modificacion = NOW()
WHERE c.id_cita = ?
  AND c.estado = 'PROGRAMADA'
  AND TIMESTAMP(?, ?) > NOW()
  AND EXISTS (
      SELECT 1 FROM horario_atencion h
      WHERE h.id_dermatologo = c.id_dermatologo
        AND h.id_consultorio = c.id_consultorio
        AND h.dia_semana = DAYOFWEEK(?)
        AND h.estado = 'ACTIVO'
        AND ? >= h.hora_inicio
        AND ADDTIME(?, SEC_TO_TIME(s.duracion_min * 60)) <= h.hora_fin
  )
  AND NOT EXISTS (
      SELECT 1
      FROM (SELECT * FROM cita) o
      JOIN servicio so ON so.id_servicio = o.id_servicio
      WHERE o.id_cita <> c.id_cita
        AND o.fecha = ?
        AND o.estado = 'PROGRAMADA'
        AND (o.id_dermatologo = c.id_dermatologo
             OR o.id_consultorio = c.id_consultorio
             OR o.id_paciente = c.id_paciente)
        AND o.hora_inicio < ADDTIME(?, SEC_TO_TIME(s.duracion_min * 60))
        AND ADDTIME(o.hora_inicio, SEC_TO_TIME(so.duracion_min * 60)) > ?
  )
  AND c.id_paciente = ?
  AND TIMESTAMP(c.fecha, c.hora_inicio) >= NOW() + INTERVAL ? HOUR;

-- RF-12 (Administrador/Recepcionista): mismas validaciones de horario y cruces,
-- omitiendo propiedad del paciente y antelación.
UPDATE cita c
JOIN servicio s ON s.id_servicio = c.id_servicio
SET c.fecha = ?, c.hora_inicio = ?, c.fecha_modificacion = NOW()
WHERE c.id_cita = ?
  AND c.estado = 'PROGRAMADA'
  AND TIMESTAMP(?, ?) > NOW()
  AND EXISTS (
      SELECT 1 FROM horario_atencion h
      WHERE h.id_dermatologo = c.id_dermatologo
        AND h.id_consultorio = c.id_consultorio
        AND h.dia_semana = DAYOFWEEK(?)
        AND h.estado = 'ACTIVO'
        AND ? >= h.hora_inicio
        AND ADDTIME(?, SEC_TO_TIME(s.duracion_min * 60)) <= h.hora_fin
  )
  AND NOT EXISTS (
      SELECT 1
      FROM (SELECT * FROM cita) o
      JOIN servicio so ON so.id_servicio = o.id_servicio
      WHERE o.id_cita <> c.id_cita
        AND o.fecha = ?
        AND o.estado = 'PROGRAMADA'
        AND (o.id_dermatologo = c.id_dermatologo
             OR o.id_consultorio = c.id_consultorio
             OR o.id_paciente = c.id_paciente)
        AND o.hora_inicio < ADDTIME(?, SEC_TO_TIME(s.duracion_min * 60))
        AND ADDTIME(o.hora_inicio, SEC_TO_TIME(so.duracion_min * 60)) > ?
  );

-- RF-13. Cancelar: paciente propietario con antelación; personal autorizado.
UPDATE cita
SET estado = 'CANCELADA', motivo_cancelacion = ?, fecha_modificacion = NOW()
WHERE id_cita = ?
  AND id_paciente = ?
  AND estado = 'PROGRAMADA'
  AND TIMESTAMP(fecha, hora_inicio) >= NOW() + INTERVAL ? HOUR;
UPDATE cita
SET estado = 'CANCELADA', motivo_cancelacion = ?, fecha_modificacion = NOW()
WHERE id_cita = ? AND estado = 'PROGRAMADA';

-- RF-14. Consultar historial propio (paciente) o agenda propia (dermatólogo).
SELECT c.id_cita, c.fecha, c.hora_inicio, c.estado, s.nombre AS servicio,
       CONCAT(pd.nombres, ' ', pd.apellidos) AS dermatologo
FROM cita c
JOIN servicio s ON s.id_servicio = c.id_servicio
JOIN dermatologo d ON d.id_dermatologo = c.id_dermatologo
JOIN persona pd ON pd.id_persona = d.id_persona
WHERE c.id_paciente = ?
ORDER BY c.fecha DESC, c.hora_inicio DESC;
SELECT c.id_cita, c.fecha, c.hora_inicio, c.estado,
       CONCAT(pp.nombres, ' ', pp.apellidos) AS paciente, s.nombre AS servicio
FROM cita c
JOIN paciente pa ON pa.id_paciente = c.id_paciente
JOIN persona pp ON pp.id_persona = pa.id_persona
JOIN servicio s ON s.id_servicio = c.id_servicio
WHERE c.id_dermatologo = ?
ORDER BY c.fecha DESC, c.hora_inicio DESC;

-- RF-15. Agenda diaria y consultorios disponibles para una franja.
SELECT c.hora_inicio, p.nombres, p.apellidos, s.nombre AS servicio,
       co.nombre AS consultorio, c.estado
FROM cita c
JOIN paciente pa ON pa.id_paciente = c.id_paciente
JOIN persona p ON p.id_persona = pa.id_persona
JOIN servicio s ON s.id_servicio = c.id_servicio
JOIN consultorio co ON co.id_consultorio = c.id_consultorio
WHERE c.id_dermatologo = ? AND c.fecha = ?
ORDER BY c.hora_inicio;
SELECT co.id_consultorio, co.nombre, co.ubicacion
FROM consultorio co
WHERE co.estado = 'ACTIVO'
  AND NOT EXISTS (
      SELECT 1
      FROM cita c
      JOIN servicio s ON s.id_servicio = c.id_servicio
      WHERE c.id_consultorio = co.id_consultorio
        AND c.fecha = ?
        AND c.estado = 'PROGRAMADA'
        AND c.hora_inicio < ?
        AND ADDTIME(c.hora_inicio, SEC_TO_TIME(s.duracion_min * 60)) > ?
  )
ORDER BY co.nombre;

-- RF-16. Dermatólogo marca asistencia solo en sus citas programadas.
UPDATE cita
SET estado = 'ATENDIDA', fecha_modificacion = NOW()
WHERE id_cita = ? AND id_dermatologo = ? AND estado = 'PROGRAMADA';
UPDATE cita
SET estado = 'NO_ATENDIDA', fecha_modificacion = NOW()
WHERE id_cita = ? AND id_dermatologo = ? AND estado = 'PROGRAMADA';
-- Administrador/Recepcionista: mismas operaciones sin id_dermatologo.

-- RF-17. Panel de recepción: registrar ingreso del día e historial por documento.
UPDATE cita SET hora_llegada = NOW()
WHERE id_cita = ? AND fecha = CURDATE() AND estado = 'PROGRAMADA';
SELECT c.fecha, c.hora_inicio, s.nombre AS servicio,
       CONCAT(pd.nombres, ' ', pd.apellidos) AS dermatologo, c.estado
FROM cita c
JOIN paciente pa ON pa.id_paciente = c.id_paciente
JOIN persona p ON p.id_persona = pa.id_persona
JOIN servicio s ON s.id_servicio = c.id_servicio
JOIN dermatologo d ON d.id_dermatologo = c.id_dermatologo
JOIN persona pd ON pd.id_persona = d.id_persona
WHERE p.tipo_documento = ? AND p.numero_documento = ?
ORDER BY c.fecha DESC, c.hora_inicio DESC;

-- MÓDULO: INVENTARIO

-- RF-18. Catálogo de productos y categorías; bajas lógicas.
INSERT INTO producto
(id_categoria, codigo, nombre, descripcion, unidad_medida,
 stock_minimo, precio_unitario)
VALUES (?, ?, ?, ?, ?, ?, ?);
UPDATE producto
SET nombre = ?, descripcion = ?, stock_minimo = ?, precio_unitario = ?
WHERE id_producto = ?;
UPDATE producto SET estado = 'INACTIVO' WHERE id_producto = ?;
INSERT INTO categoria_producto (nombre, descripcion) VALUES (?, ?);
UPDATE categoria_producto SET estado = 'INACTIVO'
WHERE id_categoria = ?;

-- RF-19. Registrar entrada y actualizar existencias de manera atómica.
START TRANSACTION;
INSERT INTO movimiento_inventario
(id_producto, id_usuario, tipo, cantidad, motivo)
VALUES (?, ?, 'ENTRADA', ?, ?);
UPDATE producto SET stock_actual = stock_actual + ?
WHERE id_producto = ?;
COMMIT;

-- RF-20. Salida con control de concurrencia y stock suficiente. Si cualquiera
-- de las sentencias falla o no actualiza una fila, hacer ROLLBACK.
START TRANSACTION;
UPDATE producto
SET stock_actual = stock_actual - ?
WHERE id_producto = ? AND stock_actual >= ?;
-- Exigir executeUpdate() = 1 antes de continuar.
INSERT INTO movimiento_inventario
(id_producto, id_usuario, id_cita, tipo, cantidad, motivo)
VALUES (?, ?, ?, 'SALIDA', ?, ?);
COMMIT;

-- RF-21. Respaldo a la alerta automática, sin duplicar alerta activa.
INSERT INTO alerta_stock (id_producto, fecha_generacion, stock_registrado)
SELECT p.id_producto, NOW(), p.stock_actual
FROM producto p
WHERE p.id_producto = ?
  AND p.stock_actual <= p.stock_minimo
  AND NOT EXISTS (
      SELECT 1 FROM alerta_stock a
      WHERE a.id_producto = p.id_producto AND a.estado = 'ACTIVA'
  );
SELECT a.id_alerta, p.nombre, a.stock_registrado, p.stock_minimo,
       a.fecha_generacion
FROM alerta_stock a
JOIN producto p ON p.id_producto = a.id_producto
WHERE a.estado = 'ACTIVA'
ORDER BY a.fecha_generacion DESC;
UPDATE alerta_stock
SET estado = 'ATENDIDA', fecha_atencion = NOW()
WHERE id_alerta = ? AND estado = 'ACTIVA';

-- RF-22. Consulta de existencias y movimientos.
SELECT p.codigo, p.nombre, p.stock_actual, p.stock_minimo,
       c.nombre AS categoria
FROM producto p
JOIN categoria_producto c ON c.id_categoria = p.id_categoria
WHERE p.estado = 'ACTIVO'
ORDER BY p.nombre;
SELECT m.fecha_hora, p.nombre AS producto, m.tipo, m.cantidad,
       u.nombre_usuario
FROM movimiento_inventario m
JOIN producto p ON p.id_producto = m.id_producto
JOIN usuario u ON u.id_usuario = m.id_usuario
WHERE m.id_producto = ?
ORDER BY m.fecha_hora DESC;

-- MÓDULO: REPORTES Y CONTROL

-- RF-23. Ocupación por profesional en un periodo. Los parámetros de fecha se
-- enlazan con PreparedStatement. NULLIF evita división por cero en agenda vacía.
-- La consulta fuente incluye el nombre del dermatólogo; el texto general de
-- privacidad limita al Auditor a datos agregados, por lo que su proyección debe
-- ajustarse por rol antes de exponerle esta consulta.
WITH RECURSIVE dias AS (
    SELECT CAST(? AS DATE) AS fecha
    UNION ALL
    SELECT fecha + INTERVAL 1 DAY FROM dias WHERE fecha < ?
),
disponible AS (
    SELECT h.id_dermatologo,
           SUM(TIME_TO_SEC(TIMEDIFF(h.hora_fin, h.hora_inicio)) / 60)
             AS min_disponibles
    FROM dias d
    JOIN horario_atencion h
      ON h.dia_semana = DAYOFWEEK(d.fecha) AND h.estado = 'ACTIVO'
    GROUP BY h.id_dermatologo
),
uso AS (
    SELECT c.id_dermatologo,
           SUM(c.estado = 'PROGRAMADA') AS programadas,
           SUM(c.estado = 'ATENDIDA') AS atendidas,
           SUM(c.estado = 'CANCELADA') AS canceladas,
           SUM(c.estado = 'NO_ATENDIDA') AS no_atendidas,
           SUM(CASE WHEN c.estado = 'ATENDIDA'
                    THEN s.duracion_min ELSE 0 END) AS min_atendidos
    FROM cita c
    JOIN servicio s ON s.id_servicio = c.id_servicio
    WHERE c.fecha BETWEEN ? AND ?
    GROUP BY c.id_dermatologo
)
SELECT CONCAT(pe.nombres, ' ', pe.apellidos) AS dermatologo,
       COALESCE(u.programadas, 0) AS programadas,
       COALESCE(u.atendidas, 0) AS atendidas,
       COALESCE(u.canceladas, 0) AS canceladas,
       COALESCE(u.no_atendidas, 0) AS no_atendidas,
       ROUND(
         100 * COALESCE(u.min_atendidos, 0) / NULLIF(dis.min_disponibles, 0),
         1
       ) AS ocupacion_pct
FROM dermatologo d
JOIN persona pe ON pe.id_persona = d.id_persona
JOIN disponible dis ON dis.id_dermatologo = d.id_dermatologo
LEFT JOIN uso u ON u.id_dermatologo = d.id_dermatologo
ORDER BY dermatologo;

-- RF-24. Existencias y movimientos; incluir la fecha final completa.
SELECT p.nombre, p.stock_actual, p.stock_minimo,
       COALESCE(SUM(CASE WHEN m.tipo = 'ENTRADA' THEN m.cantidad END), 0)
         AS entradas,
       COALESCE(SUM(CASE WHEN m.tipo = 'SALIDA' THEN m.cantidad END), 0)
         AS salidas
FROM producto p
LEFT JOIN movimiento_inventario m
  ON m.id_producto = p.id_producto
 AND m.fecha_hora >= ?
 AND m.fecha_hora < ? + INTERVAL 1 DAY
GROUP BY p.id_producto, p.nombre, p.stock_actual, p.stock_minimo
ORDER BY p.nombre;

-- RF-25. Registrar y consultar bitácora. Solo Administrador/Auditor consultan;
-- schema.sql bloquea UPDATE y DELETE para todos los roles.
-- [triggers de solo inserción: ver bloque al final del archivo]
INSERT INTO bitacora
(id_usuario, accion, entidad, id_registro_afectado, detalle)
VALUES (?, ?, ?, ?, ?);
SELECT b.fecha_hora, u.nombre_usuario, b.accion, b.entidad,
       b.id_registro_afectado, b.detalle
FROM bitacora b
JOIN usuario u ON u.id_usuario = b.id_usuario
ORDER BY b.fecha_hora DESC;

-- RF-26. La baja es lógica: Recepcionista, Dermatólogo y Paciente nunca
-- eliminan ni dan de baja registros sensibles; solo cambian estado. El
-- Administrador tampoco emite DELETE físico (RN-06, RN-07, RNF-12): desactiva
-- la cuenta, que es el único cambio de estado admitido sobre usuario.
UPDATE usuario
SET estado = 'INACTIVO'
WHERE id_usuario = ? AND estado = 'ACTIVO';
-- Verificación de solo inserción (RNF-12): tanto el UPDATE como el DELETE sobre
-- bitacora deben fallar con SQLSTATE 45000.
UPDATE bitacora SET detalle = detalle WHERE id_bitacora = ?;
DELETE FROM bitacora WHERE id_bitacora = ?;

-- RNF-12. Protección de solo inserción de la bitácora.
-- Se crea aquí, y no en schema.sql, porque seed.sql inserta datos de prueba y
-- schema.sql se ejecuta antes: un trigger que bloqueara DELETE en ese momento
-- impediría recargar el seed y no tendría sentido sobre una base vacía.
-- La bitácora solo guarda altas y cambios; nunca se corrige ni se borra.
DELIMITER @@
CREATE TRIGGER trg_bitacora_no_update
BEFORE UPDATE ON bitacora
FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'La bitacora es de solo insercion';
END @@

CREATE TRIGGER trg_bitacora_no_delete
BEFORE DELETE ON bitacora
FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'La bitacora es de solo insercion';
END @@
DELIMITER ;
