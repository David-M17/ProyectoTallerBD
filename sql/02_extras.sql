-- =====================================================================
-- 02_extras.sql  -  Triggers, funciones, procedimientos y vista (PostgreSQL)
-- Se puede correr varias veces (usa CREATE OR REPLACE / DROP ... IF EXISTS).
-- Requiere haber corrido 01_crud_escuela.sql en la base crud_escuela.
-- =====================================================================
SET client_encoding = 'UTF8';

-- ---------------------------------------------------------------------
-- 1) Bitacora de inscripciones  (tabla + TRIGGER AFTER INSERT/UPDATE/DELETE)
--    No lleva llaves foraneas a proposito: asi conserva el historial
--    aunque se borre el alumno o la materia (eliminacion en cascada).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bitacora_inscripcion (
    id_bitacora    INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha          TIMESTAMP   NOT NULL DEFAULT now(),
    usuario        TEXT        NOT NULL DEFAULT current_user,
    accion         VARCHAR(10) NOT NULL,
    id_alumno      INT,
    id_materia     INT,
    calif_anterior NUMERIC(4,1),
    calif_nueva    NUMERIC(4,1)
);

CREATE OR REPLACE FUNCTION fn_bitacora_inscripcion() RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO bitacora_inscripcion (accion, id_alumno, id_materia, calif_nueva)
        VALUES ('INSERT', NEW.id_alumno, NEW.id_materia, NEW.calificacion);
        RETURN NEW;
    ELSIF TG_OP = 'UPDATE' THEN
        INSERT INTO bitacora_inscripcion (accion, id_alumno, id_materia, calif_anterior, calif_nueva)
        VALUES ('UPDATE', NEW.id_alumno, NEW.id_materia, OLD.calificacion, NEW.calificacion);
        RETURN NEW;
    ELSE
        INSERT INTO bitacora_inscripcion (accion, id_alumno, id_materia, calif_anterior)
        VALUES ('DELETE', OLD.id_alumno, OLD.id_materia, OLD.calificacion);
        RETURN OLD;
    END IF;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_bitacora_inscripcion ON inscripcion;
CREATE TRIGGER trg_bitacora_inscripcion
    AFTER INSERT OR UPDATE OR DELETE ON inscripcion
    FOR EACH ROW EXECUTE FUNCTION fn_bitacora_inscripcion();

-- ---------------------------------------------------------------------
-- 2) Normalizar datos del alumno  (TRIGGER BEFORE INSERT/UPDATE)
--    Quita espacios del nombre y deja el correo en minusculas.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_normaliza_alumno() RETURNS TRIGGER AS $$
BEGIN
    NEW.nombre := trim(NEW.nombre);
    IF NEW.correo IS NOT NULL THEN
        NEW.correo := NULLIF(lower(trim(NEW.correo)), '');
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_normaliza_alumno ON alumno;
CREATE TRIGGER trg_normaliza_alumno
    BEFORE INSERT OR UPDATE ON alumno
    FOR EACH ROW EXECUTE FUNCTION fn_normaliza_alumno();

-- ---------------------------------------------------------------------
-- 3) Regla de negocio: maximo de materias por alumno  (TRIGGER BEFORE INSERT)
--    Cambia c_max si quieren otro limite.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_limite_inscripciones() RETURNS TRIGGER AS $$
DECLARE
    c_max   CONSTANT INT := 6;
    v_total INT;
BEGIN
    SELECT count(*) INTO v_total FROM inscripcion WHERE id_alumno = NEW.id_alumno;
    IF v_total >= c_max THEN
        RAISE EXCEPTION 'El alumno % ya tiene el máximo de % materias inscritas.',
            NEW.id_alumno, c_max;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_limite_inscripciones ON inscripcion;
CREATE TRIGGER trg_limite_inscripciones
    BEFORE INSERT ON inscripcion
    FOR EACH ROW EXECUTE FUNCTION fn_limite_inscripciones();

-- ---------------------------------------------------------------------
-- 4) FUNCIONES
-- ---------------------------------------------------------------------
-- Promedio de un alumno (NULL si no tiene calificaciones).
CREATE OR REPLACE FUNCTION promedio_alumno(p_id_alumno INT) RETURNS NUMERIC AS $$
    SELECT round(avg(calificacion), 1)
    FROM inscripcion
    WHERE id_alumno = p_id_alumno;
$$ LANGUAGE sql STABLE;

-- Estado de una calificacion (se aprueba con 70 o mas; ajustalo si hace falta).
CREATE OR REPLACE FUNCTION estado_inscripcion(p_calificacion NUMERIC) RETURNS TEXT AS $$
    SELECT CASE
        WHEN p_calificacion IS NULL THEN 'Sin calificar'
        WHEN p_calificacion >= 70   THEN 'Aprobado'
        ELSE 'Reprobado'
    END;
$$ LANGUAGE sql IMMUTABLE;

-- ---------------------------------------------------------------------
-- 5) PROCEDIMIENTOS
-- ---------------------------------------------------------------------
-- Inscribe validando que existan alumno y materia y que no este ya inscrito.
CREATE OR REPLACE PROCEDURE inscribir_alumno(
    p_id_alumno INT, p_id_materia INT, p_calificacion NUMERIC DEFAULT NULL)
LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM alumno WHERE id_alumno = p_id_alumno) THEN
        RAISE EXCEPTION 'No existe el alumno %.', p_id_alumno;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM materia WHERE id_materia = p_id_materia) THEN
        RAISE EXCEPTION 'No existe la materia %.', p_id_materia;
    END IF;
    IF EXISTS (SELECT 1 FROM inscripcion
               WHERE id_alumno = p_id_alumno AND id_materia = p_id_materia) THEN
        RAISE EXCEPTION 'El alumno % ya está inscrito en la materia %.',
            p_id_alumno, p_id_materia;
    END IF;
    INSERT INTO inscripcion (id_alumno, id_materia, calificacion)
    VALUES (p_id_alumno, p_id_materia, p_calificacion);
END;
$$;

-- Eliminacion en cascada como unidad atomica: o se borra todo o no se borra nada.
CREATE OR REPLACE PROCEDURE eliminar_alumno_cascada(p_id_alumno INT)
LANGUAGE plpgsql AS $$
BEGIN
    DELETE FROM inscripcion WHERE id_alumno = p_id_alumno;
    DELETE FROM alumno      WHERE id_alumno = p_id_alumno;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'No existe el alumno %.', p_id_alumno;   -- deshace el DELETE anterior
    END IF;
END;
$$;

-- ---------------------------------------------------------------------
-- 6) VISTA con nombres (util para mostrar inscripciones en la interfaz)
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_inscripciones AS
SELECT i.id_alumno,
       a.nombre  AS alumno,
       i.id_materia,
       m.nombre  AS materia,
       m.creditos,
       i.calificacion,
       estado_inscripcion(i.calificacion) AS estado
FROM inscripcion i
JOIN alumno  a ON a.id_alumno  = i.id_alumno
JOIN materia m ON m.id_materia = i.id_materia;

-- =====================================================================
-- PRUEBAS (quita los "-- " y ejecuta de una en una)
-- =====================================================================
-- SELECT promedio_alumno(1);                         -- 87.5 con los datos de ejemplo
-- SELECT * FROM v_inscripciones;
-- CALL inscribir_alumno(2, 2, 88);                   -- OK
-- CALL inscribir_alumno(2, 2);                       -- error: ya inscrito
-- UPDATE inscripcion SET calificacion = 101
--     WHERE id_alumno = 1 AND id_materia = 1;        -- error: viola el CHECK
-- INSERT INTO alumno (nombre, correo) VALUES ('  Pepe ', ' PEPE@Mail.COM ');
-- SELECT * FROM alumno;                              -- Pepe / pepe@mail.com (normalizado)
-- SELECT * FROM bitacora_inscripcion;
--
-- Transaccion: se deshace todo con ROLLBACK
-- BEGIN;
--     DELETE FROM inscripcion WHERE id_alumno = 1;
--     SELECT count(*) FROM inscripcion;              -- 1
-- ROLLBACK;
-- SELECT count(*) FROM inscripcion;                  -- vuelve a ser 3 (o los que tengas)
