-- 01_crud_escuela.sql  -  Esquema base, CHECK y datos de ejemplo

DROP DATABASE IF EXISTS crud_escuela;
CREATE DATABASE crud_escuela CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE crud_escuela;

CREATE TABLE alumno (
    id_alumno          INT AUTO_INCREMENT PRIMARY KEY,
    nombre             VARCHAR(100) NOT NULL,
    correo             VARCHAR(100) NULL,
    materias_inscritas INT          NOT NULL DEFAULT 0,
    promedio           DECIMAL(5,2) NULL,
    CONSTRAINT chk_alumno_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    CONSTRAINT chk_alumno_correo CHECK (correo IS NULL OR correo REGEXP '^[^@ ]+@[^@ ]+\\.[^@ ]+$'),
    CONSTRAINT ux_alumno_correo UNIQUE (correo)
) ENGINE=InnoDB;

CREATE TABLE materia (
    id_materia INT AUTO_INCREMENT PRIMARY KEY,
    nombre     VARCHAR(100) NOT NULL,
    creditos   INT NOT NULL,
    cupo       INT NOT NULL DEFAULT 30,
    inscritos  INT NOT NULL DEFAULT 0,
    CONSTRAINT chk_materia_nombre   CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    CONSTRAINT chk_materia_creditos CHECK (creditos BETWEEN 1 AND 10),
    CONSTRAINT chk_materia_cupo     CHECK (cupo BETWEEN 1 AND 100),
    CONSTRAINT chk_materia_inscritos CHECK (inscritos >= 0 AND inscritos <= cupo)
) ENGINE=InnoDB;

CREATE TABLE inscripcion (
    id_alumno    INT NOT NULL,
    id_materia   INT NOT NULL,
    calificacion DECIMAL(4,1) NULL,
    CONSTRAINT pk_inscripcion  PRIMARY KEY (id_alumno, id_materia),
    CONSTRAINT fk_insc_alumno  FOREIGN KEY (id_alumno)  REFERENCES alumno(id_alumno),
    CONSTRAINT fk_insc_materia FOREIGN KEY (id_materia) REFERENCES materia(id_materia),
    CONSTRAINT chk_insc_calificacion CHECK (calificacion IS NULL OR calificacion BETWEEN 0 AND 100)
) ENGINE=InnoDB;

CREATE TABLE bitacora (
    id_bitacora INT AUTO_INCREMENT PRIMARY KEY,
    tabla       VARCHAR(50)  NOT NULL,
    operacion   VARCHAR(10)  NOT NULL,
    detalle     VARCHAR(300) NULL,
    fecha       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario     VARCHAR(128) NOT NULL
) ENGINE=InnoDB;

INSERT INTO alumno (nombre, correo) VALUES
    ('Ana López', 'ana@mail.com'),
    ('Luis Pérez', 'luis@mail.com');
INSERT INTO materia (nombre, creditos, cupo) VALUES
    ('Bases de Datos', 5, 30),
    ('Sistemas Operativos', 5, 30);
    
SELECT * FROM alumno;
SELECT * FROM materia;
