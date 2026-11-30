-- DermaCitas | MySQL 8.0.16+
-- Modelo relacional derivado de las Tablas 12-14 y las secciones 4.2.2-4.2.4.
-- Las especializaciones usan FK UNIQUE a persona; los catálogos se referencian
-- por FK para evitar dependencias transitivas y conservar 3FN.
CREATE DATABASE IF NOT EXISTS dermacitas
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
USE dermacitas;

CREATE TABLE rol (
    id_rol INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(30) NOT NULL,
    descripcion VARCHAR(150),
    PRIMARY KEY (id_rol),
    UNIQUE KEY uq_rol_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE persona (
    id_persona INT NOT NULL AUTO_INCREMENT,
    tipo_documento VARCHAR(5) NOT NULL,
    numero_documento VARCHAR(20) NOT NULL,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    fecha_nacimiento DATE,
    telefono VARCHAR(20),
    correo VARCHAR(100),
    direccion VARCHAR(120),
    PRIMARY KEY (id_persona),
    UNIQUE KEY uq_persona_documento (tipo_documento, numero_documento),
    KEY ix_persona_nombres_apellidos (apellidos, nombres),
    CONSTRAINT ck_persona_tipo_documento
      CHECK (tipo_documento IN ('CC', 'TI', 'CE', 'PA'))
) ENGINE=InnoDB;

CREATE TABLE especialidad (
    id_especialidad INT NOT NULL AUTO_INCREMENT,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    nombre VARCHAR(60) NOT NULL,
    descripcion VARCHAR(200),
    PRIMARY KEY (id_especialidad),
    UNIQUE KEY uq_especialidad_nombre (nombre),
    CONSTRAINT ck_especialidad_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE usuario (
    id_usuario INT NOT NULL AUTO_INCREMENT,
    id_persona INT NOT NULL,
    id_rol INT NOT NULL,
    nombre_usuario VARCHAR(40) NOT NULL,
    contrasena_hash VARCHAR(255) NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    ultimo_acceso DATETIME,
    PRIMARY KEY (id_usuario),
    UNIQUE KEY uq_usuario_persona (id_persona),
    UNIQUE KEY uq_usuario_nombre (nombre_usuario),
    KEY ix_usuario_rol (id_rol),
    CONSTRAINT fk_usuario_persona FOREIGN KEY (id_persona)
      REFERENCES persona (id_persona),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol)
      REFERENCES rol (id_rol),
    CONSTRAINT ck_usuario_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE paciente (
    id_paciente INT NOT NULL AUTO_INCREMENT,
    id_persona INT NOT NULL,
    fecha_registro DATE NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id_paciente),
    UNIQUE KEY uq_paciente_persona (id_persona),
    CONSTRAINT fk_paciente_persona FOREIGN KEY (id_persona)
      REFERENCES persona (id_persona),
    CONSTRAINT ck_paciente_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE dermatologo (
    id_dermatologo INT NOT NULL AUTO_INCREMENT,
    id_persona INT NOT NULL,
    id_especialidad INT NOT NULL,
    registro_medico VARCHAR(30) NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id_dermatologo),
    UNIQUE KEY uq_dermatologo_persona (id_persona),
    UNIQUE KEY uq_dermatologo_registro (registro_medico),
    KEY ix_dermatologo_especialidad (id_especialidad),
    CONSTRAINT fk_dermatologo_persona FOREIGN KEY (id_persona)
      REFERENCES persona (id_persona),
    CONSTRAINT fk_dermatologo_especialidad FOREIGN KEY (id_especialidad)
      REFERENCES especialidad (id_especialidad),
    CONSTRAINT ck_dermatologo_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE servicio (
    id_servicio INT NOT NULL AUTO_INCREMENT,
    id_especialidad INT NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    descripcion VARCHAR(200),
    duracion_min INT NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id_servicio),
    KEY ix_servicio_especialidad (id_especialidad),
    KEY ix_servicio_nombre_estado (nombre, estado),
    CONSTRAINT fk_servicio_especialidad FOREIGN KEY (id_especialidad)
      REFERENCES especialidad (id_especialidad),
    CONSTRAINT ck_servicio_duracion CHECK (duracion_min > 0),
    CONSTRAINT ck_servicio_precio CHECK (precio >= 0),
    CONSTRAINT ck_servicio_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE consultorio (
    id_consultorio INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(40) NOT NULL,
    ubicacion VARCHAR(80),
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id_consultorio),
    UNIQUE KEY uq_consultorio_nombre (nombre),
    CONSTRAINT ck_consultorio_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE horario_atencion (
    id_horario INT NOT NULL AUTO_INCREMENT,
    id_dermatologo INT NOT NULL,
    id_consultorio INT NOT NULL,
    dia_semana TINYINT NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id_horario),
    KEY ix_horario_dermatologo_dia (id_dermatologo, dia_semana, estado),
    KEY ix_horario_consultorio (id_consultorio),
    CONSTRAINT fk_horario_dermatologo FOREIGN KEY (id_dermatologo)
      REFERENCES dermatologo (id_dermatologo),
    CONSTRAINT fk_horario_consultorio FOREIGN KEY (id_consultorio)
      REFERENCES consultorio (id_consultorio),
    CONSTRAINT ck_horario_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT ck_horario_intervalo CHECK (hora_fin > hora_inicio),
    CONSTRAINT ck_horario_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE cita (
    id_cita INT NOT NULL AUTO_INCREMENT,
    id_paciente INT NOT NULL,
    id_dermatologo INT NOT NULL,
    id_servicio INT NOT NULL,
    id_consultorio INT NOT NULL,
    id_usuario_registra INT NOT NULL,
    fecha DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    estado VARCHAR(12) NOT NULL DEFAULT 'PROGRAMADA',
    -- El CRUD omite el motivo al crear; vacío hasta cancelar, pero sigue NOT NULL.
    motivo_cancelacion VARCHAR(200) NOT NULL DEFAULT '',
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion DATETIME,
    -- hora_llegada aparece en RF-17, aunque no está en la Tabla 13.
    hora_llegada DATETIME,
    PRIMARY KEY (id_cita),
    KEY ix_cita_paciente_fecha (id_paciente, fecha, hora_inicio),
    KEY ix_cita_dermatologo_fecha_estado
      (id_dermatologo, fecha, estado, hora_inicio),
    KEY ix_cita_consultorio_fecha_estado
      (id_consultorio, fecha, estado, hora_inicio),
    KEY ix_cita_servicio (id_servicio),
    KEY ix_cita_usuario_registra (id_usuario_registra),
    CONSTRAINT fk_cita_paciente FOREIGN KEY (id_paciente)
      REFERENCES paciente (id_paciente),
    CONSTRAINT fk_cita_dermatologo FOREIGN KEY (id_dermatologo)
      REFERENCES dermatologo (id_dermatologo),
    CONSTRAINT fk_cita_servicio FOREIGN KEY (id_servicio)
      REFERENCES servicio (id_servicio),
    CONSTRAINT fk_cita_consultorio FOREIGN KEY (id_consultorio)
      REFERENCES consultorio (id_consultorio),
    CONSTRAINT fk_cita_usuario_registra FOREIGN KEY (id_usuario_registra)
      REFERENCES usuario (id_usuario),
    CONSTRAINT ck_cita_estado CHECK (
      estado IN ('PROGRAMADA', 'CANCELADA', 'ASISTIDA', 'NO_ASISTIDA',
                 'ATENDIDA', 'NO_ATENDIDA')
    )
) ENGINE=InnoDB;

CREATE TABLE categoria_producto (
    id_categoria INT NOT NULL AUTO_INCREMENT,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    nombre VARCHAR(60) NOT NULL,
    descripcion VARCHAR(200),
    PRIMARY KEY (id_categoria),
    UNIQUE KEY uq_categoria_producto_nombre (nombre),
    CONSTRAINT ck_categoria_producto_estado
      CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE producto (
    id_producto INT NOT NULL AUTO_INCREMENT,
    id_categoria INT NOT NULL,
    codigo VARCHAR(20) NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(200),
    unidad_medida VARCHAR(20) NOT NULL,
    stock_actual INT NOT NULL DEFAULT 0,
    stock_minimo INT NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
    PRIMARY KEY (id_producto),
    UNIQUE KEY uq_producto_codigo (codigo),
    KEY ix_producto_categoria (id_categoria),
    KEY ix_producto_nombre_estado (nombre, estado),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria)
      REFERENCES categoria_producto (id_categoria),
    CONSTRAINT ck_producto_stock CHECK (stock_actual >= 0),
    CONSTRAINT ck_producto_stock_minimo CHECK (stock_minimo >= 0),
    CONSTRAINT ck_producto_precio CHECK (precio_unitario >= 0),
    CONSTRAINT ck_producto_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
) ENGINE=InnoDB;

CREATE TABLE movimiento_inventario (
    id_movimiento INT NOT NULL AUTO_INCREMENT,
    id_producto INT NOT NULL,
    id_usuario INT NOT NULL,
    id_cita INT,
    tipo VARCHAR(7) NOT NULL,
    cantidad INT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motivo VARCHAR(150),
    PRIMARY KEY (id_movimiento),
    KEY ix_movimiento_producto_fecha (id_producto, fecha_hora),
    KEY ix_movimiento_usuario (id_usuario),
    KEY ix_movimiento_cita (id_cita),
    CONSTRAINT fk_movimiento_producto FOREIGN KEY (id_producto)
      REFERENCES producto (id_producto),
    CONSTRAINT fk_movimiento_usuario FOREIGN KEY (id_usuario)
      REFERENCES usuario (id_usuario),
    CONSTRAINT fk_movimiento_cita FOREIGN KEY (id_cita)
      REFERENCES cita (id_cita),
    CONSTRAINT ck_movimiento_tipo CHECK (tipo IN ('ENTRADA', 'SALIDA')),
    CONSTRAINT ck_movimiento_cantidad CHECK (cantidad > 0)
) ENGINE=InnoDB;

CREATE TABLE alerta_stock (
    id_alerta INT NOT NULL AUTO_INCREMENT,
    id_producto INT NOT NULL,
    fecha_generacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    stock_registrado INT NOT NULL,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVA',
    fecha_atencion DATETIME,
    PRIMARY KEY (id_alerta),
    KEY ix_alerta_producto_estado (id_producto, estado),
    KEY ix_alerta_estado_fecha (estado, fecha_generacion),
    CONSTRAINT fk_alerta_producto FOREIGN KEY (id_producto)
      REFERENCES producto (id_producto),
    CONSTRAINT ck_alerta_stock_registrado CHECK (stock_registrado >= 0),
    CONSTRAINT ck_alerta_estado CHECK (estado IN ('ACTIVA', 'ATENDIDA'))
) ENGINE=InnoDB;

CREATE TABLE bitacora (
    id_bitacora INT NOT NULL AUTO_INCREMENT,
    id_usuario INT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accion VARCHAR(30) NOT NULL,
    entidad VARCHAR(40) NOT NULL,
    id_registro_afectado INT,
    detalle VARCHAR(250),
    PRIMARY KEY (id_bitacora),
    KEY ix_bitacora_usuario (id_usuario),
    KEY ix_bitacora_fecha_hora (fecha_hora),
    CONSTRAINT fk_bitacora_usuario FOREIGN KEY (id_usuario)
      REFERENCES usuario (id_usuario)
) ENGINE=InnoDB;

-- La regla RN-10 se dispara al cambiar stock; no duplica alertas activas.
DELIMITER @@
CREATE TRIGGER trg_alerta_stock
AFTER UPDATE ON producto
FOR EACH ROW
BEGIN
    IF NEW.stock_actual <> OLD.stock_actual
       AND NEW.stock_actual <= NEW.stock_minimo THEN
        INSERT INTO alerta_stock (id_producto, fecha_generacion, stock_registrado)
        SELECT NEW.id_producto, NOW(), NEW.stock_actual
        WHERE NOT EXISTS (
            SELECT 1
            FROM alerta_stock a
            WHERE a.id_producto = NEW.id_producto
              AND a.estado = 'ACTIVA'
        );
    END IF;
END @@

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
