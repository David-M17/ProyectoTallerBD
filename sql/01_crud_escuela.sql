/*
======================================================================================
01_crud_escuela.sql  -  Esquema base, CHECK y datos de ejemplo
Proyecto: ProyectoTallerBD (CRUD en Java + JDBC)
ATENCION: borra y vuelve a crear la base crud_escuela (para empezar de cero).
--------------------------------------------------------------------------------------
Uso:
  1) MySQL Workbench > abrir este archivo > ejecutar todo.
  2) Ejecutar despues 02_extras.sql  (funciones, vista, procedimientos y triggers).
  Requiere MySQL 8.0.16 o mas nuevo (desde esa version los CHECK si se aplican).
======================================================================================
*/
DROP DATABASE IF EXISTS crud_escuela;
CREATE DATABASE crud_escuela CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE crud_escuela;

/*
 ALUMNO
 materias_inscritas y promedio NO se capturan: los mantienen los triggers
 de la tabla inscripcion (ver 02_extras.sql)
*/
CREATE TABLE alumno (
    id_alumno          INT AUTO_INCREMENT PRIMARY KEY,
    nombre             VARCHAR(100) NOT NULL,
    correo             VARCHAR(100) NULL,
    materias_inscritas INT          NOT NULL DEFAULT 0,
    promedio           DECIMAL(5,2) NULL,
    -- El nombre no puede ser solo espacios
    CONSTRAINT chk_alumno_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    -- Formato basico algo@algo.algo, sin espacios. Si es NULL, se permite
    CONSTRAINT chk_alumno_correo CHECK (correo IS NULL OR correo REGEXP '^[^@ ]+@[^@ ]+\\.[^@ ]+$'),
    -- No se repite el correo (la coleccion utf8 no distingue mayusculas);
    -- UNIQUE permite varios NULL, asi que varios alumnos pueden no tener correo
    CONSTRAINT ux_alumno_correo UNIQUE (correo)
) ENGINE=InnoDB;

/*
 MATERIA
 inscritos lo mantienen los triggers; cupo es el maximo de alumnos
*/
CREATE TABLE materia (
    id_materia INT AUTO_INCREMENT PRIMARY KEY,
    nombre     VARCHAR(100) NOT NULL,
    creditos   INT NOT NULL,
    cupo       INT NOT NULL DEFAULT 30,
    inscritos  INT NOT NULL DEFAULT 0,
    CONSTRAINT chk_materia_nombre   CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    -- Creditos en un rango razonable: de 1 a 10
    CONSTRAINT chk_materia_creditos CHECK (creditos BETWEEN 1 AND 10),
    CONSTRAINT chk_materia_cupo     CHECK (cupo BETWEEN 1 AND 100),
    CONSTRAINT chk_materia_inscritos CHECK (inscritos >= 0 AND inscritos <= cupo)
) ENGINE=InnoDB;

/*
 INSCRIPCION (relacion entre alumno y materia, con su calificacion)
*/
CREATE TABLE inscripcion (
    id_alumno    INT NOT NULL,
    id_materia   INT NOT NULL,
    calificacion DECIMAL(4,1) NULL,
    CONSTRAINT pk_inscripcion  PRIMARY KEY (id_alumno, id_materia),
    CONSTRAINT fk_insc_alumno  FOREIGN KEY (id_alumno)  REFERENCES alumno(id_alumno),
    CONSTRAINT fk_insc_materia FOREIGN KEY (id_materia) REFERENCES materia(id_materia),
    -- Calificacion de 0 a 100. Si es NULL, aun no tiene calificacion
    CONSTRAINT chk_insc_calificacion CHECK (calificacion IS NULL OR calificacion BETWEEN 0 AND 100)
) ENGINE=InnoDB;

/*
 -----   BITACORA (la llenan los triggers de inscripcion)   -----
*/
CREATE TABLE bitacora (
    id_bitacora INT AUTO_INCREMENT PRIMARY KEY,
    tabla       VARCHAR(50)  NOT NULL,
    operacion   VARCHAR(10)  NOT NULL,
    detalle     VARCHAR(300) NULL,
    fecha       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario     VARCHAR(128) NOT NULL
) ENGINE=InnoDB;

/*
 Datos de prueba (solo alumnos y materias; las inscripciones se crean
 DESPUES de los triggers, para que alumno.promedio y materia.inscritos
 queden bien calculados)
*/
INSERT INTO alumno (nombre, correo) VALUES
    ('Ana López', 'ana@mail.com'),
    ('Luis Pérez', 'luis@mail.com');
INSERT INTO materia (nombre, creditos, cupo) VALUES
    ('Bases de Datos', 5, 30),
    ('Sistemas Operativos', 5, 30);
    
SELECT * FROM alumno;
SELECT * FROM materia;
