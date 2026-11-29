-- =====================================================================
-- 01_crud_escuela.sql  -  Esquema base, CHECK y datos de ejemplo (PostgreSQL)
-- Proyecto: ProyectoT4TallerBD (CRUD en Java)
-- Equivalente en PostgreSQL del script SQL Server de Salvador (CrudEscuela).
--
-- Uso en una base NUEVA:
--   1) Conectado a la base "postgres":   CREATE DATABASE crud_escuela;
--   2) Conectate a crud_escuela (psql: \c crud_escuela) y corre este archivo.
--   3) Corre 02_extras.sql.
--
-- Para empezar de cero: borra la base (pgAdmin: clic derecho > Delete) y repite.
-- =====================================================================
SET client_encoding = 'UTF8';

CREATE TABLE alumno (
    id_alumno INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre    VARCHAR(100) NOT NULL,
    correo    VARCHAR(100),
    -- El nombre no puede ser solo espacios (una cadena con espacios si pasa el NOT NULL)
    CONSTRAINT chk_alumno_nombre CHECK (length(trim(nombre)) > 0),
    -- Formato basico algo@algo.algo, sin espacios. Si es NULL, se permite
    CONSTRAINT chk_alumno_correo CHECK (correo IS NULL OR correo ~ '^[^@ ]+@[^@ ]+\.[^@ ]+$')
);

-- No se repite el correo de los alumnos (sin distinguir mayusculas, como SQL Server)
CREATE UNIQUE INDEX ux_alumno_correo ON alumno (lower(correo)) WHERE correo IS NOT NULL;

CREATE TABLE materia (
    id_materia INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre     VARCHAR(100) NOT NULL,
    creditos   INT NOT NULL,
    CONSTRAINT chk_materia_nombre   CHECK (length(trim(nombre)) > 0),
    -- Creditos en un rango razonable: de 1 a 10
    CONSTRAINT chk_materia_creditos CHECK (creditos BETWEEN 1 AND 10)
);

CREATE TABLE inscripcion (
    id_alumno    INT NOT NULL,
    id_materia   INT NOT NULL,
    calificacion NUMERIC(4,1),
    CONSTRAINT pk_inscripcion  PRIMARY KEY (id_alumno, id_materia),
    CONSTRAINT fk_insc_alumno  FOREIGN KEY (id_alumno)  REFERENCES alumno(id_alumno),
    CONSTRAINT fk_insc_materia FOREIGN KEY (id_materia) REFERENCES materia(id_materia),
    -- Calificacion de 0 a 100. Si es NULL, aun no tiene calificacion
    CONSTRAINT chk_insc_calificacion CHECK (calificacion IS NULL OR calificacion BETWEEN 0 AND 100)
);

-- Datos de prueba
INSERT INTO alumno (nombre, correo) VALUES
    ('Ana López', 'ana@mail.com'),
    ('Luis Pérez', 'luis@mail.com');
INSERT INTO materia (nombre, creditos) VALUES
    ('Bases de Datos', 5),
    ('Sistemas Operativos', 5);
INSERT INTO inscripcion (id_alumno, id_materia, calificacion) VALUES
    (1, 1, 90), (1, 2, 85), (2, 1, 70);
