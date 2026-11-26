-- =====================================================================
-- 01_crud_escuela.sql  -  Esquema base y datos de ejemplo (PostgreSQL)
-- Proyecto: ProyectoT4TallerBD (CRUD en Java)
--
-- Uso en una base NUEVA:
--   1) Conectado a la base "postgres":   CREATE DATABASE crud_escuela;
--   2) Conectate a crud_escuela (psql: \c crud_escuela) y corre este archivo.
-- Despues corre 02_extras.sql.
-- =====================================================================
SET client_encoding = 'UTF8';

CREATE TABLE alumno (
    id_alumno INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre    VARCHAR(100) NOT NULL,
    correo    VARCHAR(100),
    CONSTRAINT chk_alumno_nombre CHECK (length(trim(nombre)) > 0),
    CONSTRAINT chk_alumno_correo CHECK (correo IS NULL OR position('@' IN correo) > 1)
);

CREATE TABLE materia (
    id_materia INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre     VARCHAR(100) NOT NULL,
    creditos   INT NOT NULL,
    CONSTRAINT chk_materia_nombre   CHECK (length(trim(nombre)) > 0),
    CONSTRAINT chk_materia_creditos CHECK (creditos > 0)
);

CREATE TABLE inscripcion (
    id_alumno    INT NOT NULL,
    id_materia   INT NOT NULL,
    calificacion NUMERIC(4,1),
    CONSTRAINT pk_inscripcion  PRIMARY KEY (id_alumno, id_materia),
    CONSTRAINT fk_insc_alumno  FOREIGN KEY (id_alumno)  REFERENCES alumno(id_alumno),
    CONSTRAINT fk_insc_materia FOREIGN KEY (id_materia) REFERENCES materia(id_materia),
    CONSTRAINT chk_insc_calificacion CHECK (calificacion IS NULL OR calificacion BETWEEN 0 AND 100)
);

INSERT INTO alumno (nombre, correo) VALUES
    ('Ana López', 'ana@mail.com'),
    ('Luis Pérez', 'luis@mail.com');
INSERT INTO materia (nombre, creditos) VALUES
    ('Bases de Datos', 5),
    ('Sistemas Operativos', 5);
INSERT INTO inscripcion (id_alumno, id_materia, calificacion) VALUES
    (1, 1, 90), (1, 2, 85), (2, 1, 70);

-- ---------------------------------------------------------------------
-- Si tu base YA existe (creada sin CHECK), agrega los CHECK una sola vez
-- quitando los "-- " de estas lineas:
--
-- ALTER TABLE alumno      ADD CONSTRAINT chk_alumno_nombre   CHECK (length(trim(nombre)) > 0);
-- ALTER TABLE alumno      ADD CONSTRAINT chk_alumno_correo   CHECK (correo IS NULL OR position('@' IN correo) > 1);
-- ALTER TABLE materia     ADD CONSTRAINT chk_materia_nombre  CHECK (length(trim(nombre)) > 0);
-- ALTER TABLE materia     ADD CONSTRAINT chk_materia_creditos CHECK (creditos > 0);
-- ALTER TABLE inscripcion ADD CONSTRAINT chk_insc_calificacion
--     CHECK (calificacion IS NULL OR calificacion BETWEEN 0 AND 100);
-- ---------------------------------------------------------------------
