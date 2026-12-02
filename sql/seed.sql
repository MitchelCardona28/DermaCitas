-- Datos de prueba DermaCitas. Ejecutar después de sql/schema.sql.
-- Los hashes bcrypt son marcadores de ejemplo, no credenciales conocidas.
-- Aunque la aplicación verifica hashes bcrypt $2a$, estos valores no garantizan
-- una contraseña de prueba utilizable; reemplazarlos por hashes reales antes
-- de probar inicio de sesión y nunca usar estas cuentas en producción.
USE dermacitas;
START TRANSACTION;

INSERT INTO rol (id_rol, nombre, descripcion) VALUES
(1, 'Administrador', 'Administración del sistema'),
(2, 'Recepcionista', 'Gestión de agenda y recepción'),
(3, 'Dermatólogo', 'Atención dermatológica'),
(4, 'Paciente', 'Consulta y gestión de citas propias'),
(5, 'Auditor', 'Consulta de reportes y bitácora');

INSERT INTO persona
(id_persona, tipo_documento, numero_documento, nombres, apellidos,
 fecha_nacimiento, telefono, correo, direccion) VALUES
(1, 'CC', '100000001', 'Ana', 'Administradora', '1980-04-12', '3001000001', 'ana.admin@example.test', 'Calle 1'),
(2, 'CC', '100000002', 'Rosa', 'Recepción', '1988-08-03', '3001000002', 'rosa.recepcion@example.test', 'Calle 2'),
(3, 'CC', '100000003', 'Diana', 'Dermatóloga Uno', '1982-02-14', '3001000003', 'diana.derm@example.test', 'Calle 3'),
(4, 'CC', '100000004', 'David', 'Dermatólogo Dos', '1979-06-22', '3001000004', 'david.derm@example.test', 'Calle 4'),
(5, 'CC', '100000005', 'Patricia', 'Paciente Uno', '1993-10-10', '3001000005', 'patricia.paciente@example.test', 'Calle 5'),
(6, 'CC', '100000006', 'Aurelio', 'Auditor', '1985-01-19', '3001000006', 'aurelio.audit@example.test', 'Calle 6'),
(7, 'CC', '100000007', 'Camila', 'Paciente Dos', '1990-03-11', '3001000007', 'camila@example.test', 'Calle 7'),
(8, 'CC', '100000008', 'Daniel', 'Paciente Tres', '1991-04-12', '3001000008', 'daniel@example.test', 'Calle 8'),
(9, 'CC', '100000009', 'Elena', 'Paciente Cuatro', '1992-05-13', '3001000009', 'elena@example.test', 'Calle 9'),
(10, 'CC', '100000010', 'Felipe', 'Paciente Cinco', '1994-06-14', '3001000010', 'felipe@example.test', 'Calle 10'),
(11, 'CC', '100000011', 'Gabriela', 'Paciente Seis', '1995-07-15', '3001000011', 'gabriela@example.test', 'Calle 11'),
(12, 'CC', '100000012', 'Hugo', 'Paciente Siete', '1996-08-16', '3001000012', 'hugo@example.test', 'Calle 12'),
(13, 'CC', '100000013', 'Inés', 'Paciente Ocho', '1997-09-17', '3001000013', 'ines@example.test', 'Calle 13'),
(14, 'CC', '100000014', 'Julián', 'Paciente Nueve', '1998-10-18', '3001000014', 'julian@example.test', 'Calle 14'),
(15, 'CC', '100000015', 'Karen', 'Paciente Diez', '1999-11-19', '3001000015', 'karen@example.test', 'Calle 15'),
(16, 'CC', '100000016', 'Luis', 'Paciente Once', '2000-12-20', '3001000016', 'luis@example.test', 'Calle 16');

INSERT INTO usuario
(id_usuario, id_persona, id_rol, nombre_usuario, contrasena_hash, estado) VALUES
(1, 1, 1, 'admin_demo', '$2a$12$2bjWET.ardRbvGTYtDq86et4TxihdjkAsh2ltQzqKObMd55v5D0ee', 'ACTIVO'),
(2, 2, 2, 'recepcion_demo', '$2a$12$2bjWET.ardRbvGTYtDq86et4TxihdjkAsh2ltQzqKObMd55v5D0ee', 'ACTIVO'),
(3, 3, 3, 'dermatologo_uno', '$2a$12$2bjWET.ardRbvGTYtDq86et4TxihdjkAsh2ltQzqKObMd55v5D0ee', 'ACTIVO'),
(4, 4, 3, 'dermatologo_dos', '$2a$12$2bjWET.ardRbvGTYtDq86et4TxihdjkAsh2ltQzqKObMd55v5D0ee', 'ACTIVO'),
(5, 5, 4, 'paciente_demo', '$2a$12$2bjWET.ardRbvGTYtDq86et4TxihdjkAsh2ltQzqKObMd55v5D0ee', 'ACTIVO'),
(6, 6, 5, 'auditor_demo', '$2a$12$2bjWET.ardRbvGTYtDq86et4TxihdjkAsh2ltQzqKObMd55v5D0ee', 'ACTIVO');

UPDATE usuario u SET contrasena_hash = '$2a$12$2bjWET.ardRbvGTYtDq86et4TxihdjkAsh2ltQzqKObMd55v5D0ee' WHERE u.id_persona = 6;

INSERT INTO paciente (id_paciente, id_persona, fecha_registro, estado) VALUES
(1, 5, '2026-10-01', 'ACTIVO'),
(2, 7, '2026-10-02', 'ACTIVO'),
(3, 8, '2026-10-03', 'ACTIVO'),
(4, 9, '2026-10-04', 'ACTIVO'),
(5, 10, '2026-10-05', 'ACTIVO'),
(6, 11, '2026-10-06', 'ACTIVO'),
(7, 12, '2026-10-07', 'ACTIVO'),
(8, 13, '2026-10-08', 'ACTIVO'),
(9, 14, '2026-10-09', 'ACTIVO'),
(10, 15, '2026-10-10', 'ACTIVO'),
(11, 16, '2026-10-11', 'ACTIVO');

INSERT INTO especialidad (id_especialidad, estado, nombre, descripcion) VALUES
(1, 'ACTIVO', 'Dermatología general', 'Atención dermatológica general'),
(2, 'ACTIVO', 'Dermatología estética', 'Procedimientos y atención estética');

INSERT INTO dermatologo
(id_dermatologo, id_persona, id_especialidad, registro_medico, estado) VALUES
(1, 3, 1, 'RM-DEMO-001', 'ACTIVO'),
(2, 4, 2, 'RM-DEMO-002', 'ACTIVO');

INSERT INTO servicio
(id_servicio, id_especialidad, nombre, descripcion, duracion_min, precio, estado) VALUES
(1, 1, 'Consulta dermatológica', 'Consulta de dermatología general', 30, 80000.00, 'ACTIVO'),
(2, 1, 'Control dermatológico', 'Control de seguimiento', 30, 50000.00, 'ACTIVO'),
(3, 2, 'Consulta estética', 'Consulta dermatológica estética', 30, 90000.00, 'ACTIVO'),
(4, 2, 'Procedimiento dermatológico', 'Procedimiento dermatológico', 30, 120000.00, 'ACTIVO');

INSERT INTO consultorio (id_consultorio, nombre, ubicacion, estado) VALUES
(1, 'Consultorio 1', 'Primer piso', 'ACTIVO'),
(2, 'Consultorio 2', 'Primer piso', 'ACTIVO');

-- DAYOFWEEK de MySQL: domingo=1 y sábado=7. Ambos horarios tienen cobertura
-- diaria, para que las 50 citas de muestra correspondan a horarios activos.
INSERT INTO horario_atencion
(id_dermatologo, id_consultorio, dia_semana, hora_inicio, hora_fin, estado) VALUES
(1, 1, 1, '08:00:00', '17:00:00', 'ACTIVO'),
(1, 1, 2, '08:00:00', '17:00:00', 'ACTIVO'),
(1, 1, 3, '08:00:00', '17:00:00', 'ACTIVO'),
(1, 1, 4, '08:00:00', '17:00:00', 'ACTIVO'),
(1, 1, 5, '08:00:00', '17:00:00', 'ACTIVO'),
(1, 1, 6, '08:00:00', '17:00:00', 'ACTIVO'),
(1, 1, 7, '08:00:00', '17:00:00', 'ACTIVO'),
(2, 2, 1, '08:00:00', '17:00:00', 'ACTIVO'),
(2, 2, 2, '08:00:00', '17:00:00', 'ACTIVO'),
(2, 2, 3, '08:00:00', '17:00:00', 'ACTIVO'),
(2, 2, 4, '08:00:00', '17:00:00', 'ACTIVO'),
(2, 2, 5, '08:00:00', '17:00:00', 'ACTIVO'),
(2, 2, 6, '08:00:00', '17:00:00', 'ACTIVO'),
(2, 2, 7, '08:00:00', '17:00:00', 'ACTIVO');

-- 50 citas: una por día entre 2026-11-01 y 2026-12-20, alternando profesionales.
-- Los primeros 29 registros representan estados históricos; los demás quedan
-- programados. La generación de números no necesita tablas auxiliares.
INSERT INTO cita
(id_paciente, id_dermatologo, id_servicio, id_consultorio,
 id_usuario_registra, fecha, hora_inicio, estado, motivo_cancelacion,
 fecha_creacion)
SELECT
    MOD(n, 11) + 1,
    IF(MOD(n, 2) = 1, 1, 2),
    IF(MOD(n, 2) = 1, 1, 3),
    IF(MOD(n, 2) = 1, 1, 2),
    2,
    DATE_ADD('2026-11-01', INTERVAL n - 1 DAY),
    IF(MOD(n, 2) = 1, '09:00:00', '10:00:00'),
    CASE
      WHEN n > 29 THEN 'PROGRAMADA'
      WHEN MOD(n, 4) = 0 THEN 'ATENDIDA'
      WHEN MOD(n, 4) = 1 THEN 'NO_ATENDIDA'
      WHEN MOD(n, 4) = 2 THEN 'ASISTIDA'
      ELSE 'CANCELADA'
    END,
    IF(n <= 29 AND MOD(n, 4) = 3, 'Cancelación de muestra', ''),
    DATE_SUB(
      TIMESTAMP(
        DATE_ADD('2026-11-01', INTERVAL n - 1 DAY),
        IF(MOD(n, 2) = 1, '09:00:00', '10:00:00')
      ),
      INTERVAL 30 DAY
    )
FROM (
    SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
    UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20
    UNION ALL SELECT 21 UNION ALL SELECT 22 UNION ALL SELECT 23 UNION ALL SELECT 24 UNION ALL SELECT 25
    UNION ALL SELECT 26 UNION ALL SELECT 27 UNION ALL SELECT 28 UNION ALL SELECT 29 UNION ALL SELECT 30
    UNION ALL SELECT 31 UNION ALL SELECT 32 UNION ALL SELECT 33 UNION ALL SELECT 34 UNION ALL SELECT 35
    UNION ALL SELECT 36 UNION ALL SELECT 37 UNION ALL SELECT 38 UNION ALL SELECT 39 UNION ALL SELECT 40
    UNION ALL SELECT 41 UNION ALL SELECT 42 UNION ALL SELECT 43 UNION ALL SELECT 44 UNION ALL SELECT 45
    UNION ALL SELECT 46 UNION ALL SELECT 47 UNION ALL SELECT 48 UNION ALL SELECT 49 UNION ALL SELECT 50
) AS numeros;

INSERT INTO categoria_producto
(id_categoria, estado, nombre, descripcion) VALUES
(1, 'ACTIVO', 'Medicamento tópico', 'Cremas y ungüentos'),
(2, 'ACTIVO', 'Protector solar', 'Fotoprotectores'),
(3, 'ACTIVO', 'Limpiador facial', 'Geles y espumas de limpieza'),
(4, 'ACTIVO', 'Hidratante', 'Cremas y emulsiones hidratantes'),
(5, 'ACTIVO', 'Insumo de procedimiento', 'Material para procedimientos');

INSERT INTO producto
(id_categoria, codigo, nombre, descripcion, unidad_medida,
 stock_actual, stock_minimo, precio_unitario, estado) VALUES
(1, 'MED-001', 'Crema de hidrocortisona 1 %', 'Tubo de 30 g', 'tubo', 40, 10, 18500.00, 'ACTIVO'),
(2, 'PSO-001', 'Protector solar FPS 50', 'Frasco de 50 ml', 'frasco', 30, 15, 62000.00, 'ACTIVO'),
(3, 'LIM-001', 'Gel limpiador piel grasa', 'Frasco de 200 ml', 'frasco', 20, 8, 45000.00, 'ACTIVO'),
(4, 'HID-001', 'Crema hidratante con urea', 'Tubo de 100 g', 'tubo', 25, 10, 38000.00, 'ACTIVO'),
(5, 'INS-001', 'Ácido glicólico 30 %', 'Frasco de 30 ml', 'frasco', 12, 5, 95000.00, 'ACTIVO'),
(1, 'MED-002', 'Crema de clotrimazol 1 %', 'Tubo de 20 g', 'tubo', 22, 6, 16000.00, 'ACTIVO'),
(2, 'PSO-002', 'Protector solar FPS 30', 'Frasco de 60 ml', 'frasco', 28, 10, 52000.00, 'ACTIVO'),
(3, 'LIM-002', 'Espuma limpiadora suave', 'Frasco de 150 ml', 'frasco', 18, 7, 41000.00, 'ACTIVO'),
(4, 'HID-002', 'Loción hidratante facial', 'Frasco de 200 ml', 'frasco', 24, 8, 43000.00, 'ACTIVO'),
(5, 'INS-002', 'Gasas estériles', 'Paquete de 20 unidades', 'paquete', 35, 10, 12000.00, 'ACTIVO'),
(1, 'MED-003', 'Ungüento tópico', 'Tubo de 30 g', 'tubo', 16, 5, 22000.00, 'ACTIVO'),
(2, 'PSO-003', 'Protector solar mineral', 'Frasco de 50 ml', 'frasco', 19, 6, 71000.00, 'ACTIVO'),
(3, 'LIM-003', 'Gel limpiador piel sensible', 'Frasco de 200 ml', 'frasco', 21, 8, 47000.00, 'ACTIVO'),
(4, 'HID-003', 'Crema hidratante ligera', 'Tubo de 75 g', 'tubo', 27, 9, 36000.00, 'ACTIVO'),
(5, 'INS-003', 'Guantes de procedimiento', 'Caja de 100 unidades', 'caja', 32, 12, 28000.00, 'ACTIVO'),
(1, 'MED-004', 'Crema tópica de uso dermatológico', 'Tubo de 25 g', 'tubo', 14, 5, 19500.00, 'ACTIVO'),
(2, 'PSO-004', 'Protector solar facial', 'Frasco de 40 ml', 'frasco', 26, 9, 68000.00, 'ACTIVO'),
(3, 'LIM-004', 'Agua micelar', 'Frasco de 250 ml', 'frasco', 17, 6, 39000.00, 'ACTIVO'),
(4, 'HID-004', 'Emulsión hidratante corporal', 'Frasco de 250 ml', 'frasco', 23, 8, 49000.00, 'ACTIVO'),
(5, 'INS-004', 'Aplicadores desechables', 'Paquete de 50 unidades', 'paquete', 40, 12, 9000.00, 'ACTIVO'),
(1, 'MED-005', 'Crema dermatológica emoliente', 'Tubo de 50 g', 'tubo', 15, 5, 31000.00, 'ACTIVO'),
(2, 'PSO-005', 'Protector solar para piel sensible', 'Frasco de 50 ml', 'frasco', 20, 7, 74000.00, 'ACTIVO'),
(3, 'LIM-005', 'Limpiador facial en espuma', 'Frasco de 180 ml', 'frasco', 29, 10, 46000.00, 'ACTIVO'),
(4, 'HID-005', 'Crema hidratante intensiva', 'Tubo de 100 g', 'tubo', 18, 6, 54000.00, 'ACTIVO'),
(5, 'INS-005', 'Solución antiséptica', 'Frasco de 100 ml', 'frasco', 13, 5, 15000.00, 'ACTIVO'),
(1, 'MED-006', 'Loción tópica', 'Frasco de 60 ml', 'frasco', 31, 10, 27000.00, 'ACTIVO'),
(2, 'PSO-006', 'Protector solar en crema FPS 50', 'Tubo de 60 g', 'tubo', 33, 12, 59000.00, 'ACTIVO'),
(3, 'LIM-006', 'Limpiador facial hidratante', 'Frasco de 200 ml', 'frasco', 25, 8, 44000.00, 'ACTIVO'),
(4, 'HID-006', 'Gel hidratante facial', 'Frasco de 50 ml', 'frasco', 22, 7, 51000.00, 'ACTIVO'),
(5, 'INS-006', 'Mascarillas de procedimiento', 'Caja de 50 unidades', 'caja', 36, 12, 18000.00, 'ACTIVO');

-- Entradas iniciales para que el stock de cada producto tenga su movimiento.
INSERT INTO movimiento_inventario
(id_producto, id_usuario, tipo, cantidad, fecha_hora, motivo)
SELECT id_producto, 1, 'ENTRADA', stock_actual, '2026-10-20 09:00:00',
       'Existencia inicial de prueba'
FROM producto;

INSERT INTO bitacora
(id_usuario, fecha_hora, accion, entidad, id_registro_afectado, detalle) VALUES
(2, '2026-10-26 09:15:00', 'CREAR', 'cita', 1, 'Cita agendada por recepción'),
(1, '2026-10-20 09:00:00', 'MOVER', 'producto', 1, 'Entrada inicial de inventario'),
(6, '2026-11-18 20:05:00', 'CREAR', 'cita', 6, 'Registro de prueba');

COMMIT;
