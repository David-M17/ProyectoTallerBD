-- =====================================================================
-- 02_extras.sql  -  Bitacora, funciones, vista, procedimientos y triggers
-- Equivalente en PostgreSQL del script SQL Server de Salvador.
-- Se puede correr varias veces (CREATE OR REPLACE / DROP ... IF EXISTS).
-- Requiere haber corrido 01_crud_escuela.sql en la base crud_escuela.
--
-- Equivalencias de nombres:
--   SQL Server (Salvador)            PostgreSQL (este archivo)
--   Bitacora                         bitacora
--   fn_Estado                        fn_estado
--   fn_PromedioAlumno                fn_promedio_alumno
--   vw_InscripcionesDetalle          vw_inscripciones_detalle
--   sp_ReporteAlumnos                fn_reporte_alumnos   (*)
--   sp_InscribirAlumno               sp_inscribir_alumno
--   trg_Inscripcion_Auditoria        trg_inscripcion_auditoria
--   trg_Inscripcion_LimiteMaterias   trg_inscripcion_limite_materias
--
-- (*) En PostgreSQL un PROCEDURE no devuelve filas (solo se usa con CALL),
--     asi que el reporte, que devuelve una tabla, es una FUNCION:
--     SELECT * FROM fn_reporte_alumnos();
-- =====================================================================
SET client_encoding = 'UTF8';

-- ---------------------------------------------------------------------
-- TABLA DE BITACORA (la usa el trigger de auditoria)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bitacora (
    id_bitacora INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tabla       VARCHAR(50)  NOT NULL,
    operacion   VARCHAR(10)  NOT NULL,
    detalle     VARCHAR(300),
    fecha       TIMESTAMP    NOT NULL DEFAULT now(),
    usuario     VARCHAR(128) NOT NULL DEFAULT current_user
);

-- ---------------------------------------------------------------------
-- FUNCIONES
-- ---------------------------------------------------------------------
-- Texto del estado segun la calificacion (70 es la minima aprobatoria)
CREATE OR REPLACE FUNCTION fn_estado(p_calificacion NUMERIC) RETURNS VARCHAR AS $$
    SELECT CASE
        WHEN p_calificacion IS NULL THEN 'Sin calificar'
        WHEN p_calificacion >= 70   THEN 'Aprobado'
        ELSE 'Reprobado'
    END::varchar;
$$ LANGUAGE sql IMMUTABLE;

-- Promedio de calificaciones de un alumno (NULL si aun no tiene calificaciones)
CREATE OR REPLACE FUNCTION fn_promedio_alumno(p_id_alumno INT) RETURNS NUMERIC(5,2) AS $$
    SELECT round(avg(calificacion), 2)::numeric(5,2)
    FROM inscripcion
    WHERE id_alumno = p_id_alumno;
$$ LANGUAGE sql STABLE;

-- ---------------------------------------------------------------------
-- VISTA
-- Inscripciones con nombres legibles y el estado calculado por la funcion
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW vw_inscripciones_detalle AS
SELECT a.id_alumno,
       a.nombre       AS alumno,
       m.nombre       AS materia,
       m.creditos,
       i.calificacion,
       fn_estado(i.calificacion) AS estado
FROM inscripcion i
JOIN alumno  a ON a.id_alumno  = i.id_alumno
JOIN materia m ON m.id_materia = i.id_materia;

-- ---------------------------------------------------------------------
-- REPORTE: una fila por alumno con su numero de materias y su promedio
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_reporte_alumnos()
RETURNS TABLE (id_alumno INT, nombre VARCHAR, materias BIGINT, promedio NUMERIC(5,2)) AS $$
    SELECT a.id_alumno,
           a.nombre,
           count(i.id_materia),
           fn_promedio_alumno(a.id_alumno)
    FROM alumno a
    LEFT JOIN inscripcion i ON i.id_alumno = a.id_alumno
    GROUP BY a.id_alumno, a.nombre
    ORDER BY a.nombre;
$$ LANGUAGE sql STABLE;

-- ---------------------------------------------------------------------
-- PROCEDIMIENTO: inscribe a un alumno validando todo.
-- Si algo falla, RAISE EXCEPTION cancela la operacion completa
-- (en PostgreSQL el procedimiento corre dentro de la transaccion de quien lo llama).
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_inscribir_alumno(
    p_id_alumno     INT,
    p_id_materia    INT,
    p_calificacion  NUMERIC DEFAULT NULL)
LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM alumno WHERE id_alumno = p_id_alumno) THEN
        RAISE EXCEPTION 'El alumno no existe.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM materia WHERE id_materia = p_id_materia) THEN
        RAISE EXCEPTION 'La materia no existe.';
    END IF;
    IF EXISTS (SELECT 1 FROM inscripcion
               WHERE id_alumno = p_id_alumno AND id_materia = p_id_materia) THEN
        RAISE EXCEPTION 'El alumno ya está inscrito en esa materia.';
    END IF;

    INSERT INTO inscripcion (id_alumno, id_materia, calificacion)
    VALUES (p_id_alumno, p_id_materia, p_calificacion);
END;
$$;

-- ---------------------------------------------------------------------
-- TRIGGER 1) Auditoria: registra en bitacora cada INSERT, UPDATE y DELETE
--            sobre inscripcion (en UPDATE guarda el valor anterior y el nuevo)
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_inscripcion_auditoria() RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO bitacora (tabla, operacion, detalle)
        VALUES ('Inscripcion', 'INSERT',
                concat('Alumno ', NEW.id_alumno, ', materia ', NEW.id_materia,
                       ', calificacion ', NEW.calificacion));
        RETURN NEW;
    ELSIF TG_OP = 'UPDATE' THEN
        INSERT INTO bitacora (tabla, operacion, detalle)
        VALUES ('Inscripcion', 'UPDATE',
                concat('Alumno ', NEW.id_alumno, ', materia ', NEW.id_materia,
                       ', calificacion ', OLD.calificacion, ' -> ', NEW.calificacion));
        RETURN NEW;
    ELSE
        INSERT INTO bitacora (tabla, operacion, detalle)
        VALUES ('Inscripcion', 'DELETE',
                concat('Alumno ', OLD.id_alumno, ', materia ', OLD.id_materia,
                       ', calificacion ', OLD.calificacion));
        RETURN OLD;
    END IF;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_inscripcion_auditoria ON inscripcion;
CREATE TRIGGER trg_inscripcion_auditoria
    AFTER INSERT OR UPDATE OR DELETE ON inscripcion
    FOR EACH ROW EXECUTE FUNCTION fn_trg_inscripcion_auditoria();

-- ---------------------------------------------------------------------
-- TRIGGER 2) Regla de negocio: un alumno no puede tener mas de 5 materias.
--            En SQL Server era AFTER INSERT + ROLLBACK; en PostgreSQL lo
--            correcto es BEFORE INSERT y rechazar la fila con una excepcion.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_trg_inscripcion_limite_materias() RETURNS TRIGGER AS $$
BEGIN
    IF (SELECT count(*) FROM inscripcion WHERE id_alumno = NEW.id_alumno) >= 5 THEN
        RAISE EXCEPTION 'Un alumno no puede estar inscrito en más de 5 materias.';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_inscripcion_limite_materias ON inscripcion;
CREATE TRIGGER trg_inscripcion_limite_materias
    BEFORE INSERT ON inscripcion
    FOR EACH ROW EXECUTE FUNCTION fn_trg_inscripcion_limite_materias();

-- =====================================================================
-- PRUEBAS (quita los "-- " y ejecuta de una en una)
-- =====================================================================
-- SELECT * FROM vw_inscripciones_detalle;
-- SELECT * FROM fn_reporte_alumnos();
-- SELECT fn_promedio_alumno(1);                          -- 87.50 con los datos de ejemplo
-- SELECT * FROM bitacora ORDER BY id_bitacora DESC;
-- CALL sp_inscribir_alumno(2, 2, 88);                    -- OK
-- CALL sp_inscribir_alumno(2, 2);                        -- error: ya inscrito
-- CALL sp_inscribir_alumno(99, 1);                       -- error: el alumno no existe
-- UPDATE inscripcion SET calificacion = 101
--     WHERE id_alumno = 1 AND id_materia = 1;            -- error: viola el CHECK
-- INSERT INTO materia (nombre, creditos) VALUES ('Redes', 11);   -- error: creditos 1 a 10
--
-- Transaccion: se deshace todo con ROLLBACK
-- BEGIN;
--     DELETE FROM inscripcion WHERE id_alumno = 1;
--     SELECT count(*) FROM inscripcion;                  -- 1
-- ROLLBACK;
-- SELECT count(*) FROM inscripcion;                      -- vuelve a ser 3
