/*  
 ======================================================================================
 02_extras.sql  -  Funciones, vista, procedimientos y triggers (MySQL 8)
 Correr DESPUES de 01_crud_escuela.sql. Se puede volver a correr (DROP ... IF EXISTS).
 Usa DELIMITER: en MySQL Workbench funciona tal cual (ejecutar todo con el rayo).
 --------------------------------------------------------------------------------------
 Contenido
   Funciones      : fn_estado, fn_promedio_alumno
   Vistas         : vw_inscripciones_detalle, vw_cupo_materias
   Procedimientos : sp_inscribir_alumno (con TRANSACCION), sp_reporte_alumnos
   Triggers       : 1. trg_insc_bi_validar, 
					2. trg_insc_ai_alta,
                    3. trg_insc_au_calificacion, 
                    4. trg_insc_ad_baja.
 Requisito: el trigger trg_insc_ai_alta (y el de baja) modifican
 atributos de DOS tablas distintas (|materia| |alumno|) y ademas escriben en bitacora.
 ======================================================================================
*/
USE crud_escuela;
SET NAMES utf8mb4;

/*
   =======================     FUNCIONES     =============================
*/
/*
   Ponemos el delimitador en $$ debido a que es que utilizaremos para funciones, 
   procedimientos, etc. Lo devolvemos a ; hasta después de los triggers.
*/
DELIMITER $$

-- Texto del estado segun la calificacion (siendo 70 la minima aprobatoria)

DROP FUNCTION IF EXISTS fn_estado;
CREATE FUNCTION fn_estado(p_calificacion DECIMAL(4,1))
RETURNS VARCHAR(20)
DETERMINISTIC NO SQL
BEGIN
    RETURN CASE
        WHEN p_calificacion IS NULL THEN 'Sin calificar'
        WHEN p_calificacion >= 70   THEN 'Aprobado'
        ELSE 'Reprobado'
    END;
END$$

-- Promedio de calificaciones de un alumno (NULL si aun no tiene calificaciones)
DROP FUNCTION IF EXISTS fn_promedio_alumno$$
CREATE FUNCTION fn_promedio_alumno(p_id_alumno INT)
RETURNS DECIMAL(5,2)
READS SQL DATA
BEGIN
    RETURN (SELECT ROUND(AVG(calificacion), 2)
            FROM inscripcion
            WHERE id_alumno = p_id_alumno);
END$$

/*
   =======================     PROCEDIMIENTOS     =============================
*/
-- Inscribe a un alumno validando todo. Usa una TRANSACCION: si el INSERT (o un
-- trigger) falla, se hace ROLLBACK y el error original se vuelve a lanzar (RESIGNAL).

DROP PROCEDURE IF EXISTS sp_inscribir_alumno$$

CREATE PROCEDURE sp_inscribir_alumno(
    IN p_id_alumno    INT,
    IN p_id_materia   INT,
    IN p_calificacion DECIMAL(4,1))
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    
    IF NOT EXISTS (SELECT 1 FROM alumno WHERE id_alumno = p_id_alumno) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El alumno no existe.';
    END IF;
    
    IF NOT EXISTS (SELECT 1 FROM materia WHERE id_materia = p_id_materia) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'La materia no existe.';
    END IF;
    
    IF EXISTS (SELECT 1 FROM inscripcion
               WHERE id_alumno = p_id_alumno AND id_materia = p_id_materia) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El alumno ya está inscrito en esa materia.';
    END IF;

    START TRANSACTION;
        INSERT INTO inscripcion (id_alumno, id_materia, calificacion)
        VALUES (p_id_alumno, p_id_materia, p_calificacion);
    COMMIT;
END$$

/*
 Reporte: una fila por alumno. Muestra el promedio que guardan los triggers
 (alumno.promedio) junto al calculado con la funcion, para comprobar que coinciden.
*/

DROP PROCEDURE IF EXISTS sp_reporte_alumnos$$

CREATE PROCEDURE sp_reporte_alumnos()
BEGIN
    SELECT a.id_alumno, a.nombre, 
		   COUNT(i.id_materia) AS materias,
           a.promedio AS promedio_guardado, 
           fn_promedio_alumno(a.id_alumno) AS promedio_funcion
    FROM alumno a
    LEFT JOIN inscripcion i ON i.id_alumno = a.id_alumno
    GROUP BY a.id_alumno, a.nombre, a.promedio
    ORDER BY a.nombre;
END$$

/*
   =======================     TRIGGERS     =============================

 1. BEFORE INSERT: reglas de negocio (consulta DOS tablas y rechaza la fila)
	- un alumno no puede tener mas de 5 materias
	- la materia no puede pasar de su cupo
*/

DROP TRIGGER IF EXISTS trg_insc_bi_validar$$

CREATE TRIGGER trg_insc_bi_validar
BEFORE INSERT ON inscripcion
FOR EACH ROW
BEGIN
    DECLARE v_total     INT DEFAULT 0;
    DECLARE v_cupo      INT;
    DECLARE v_inscritos INT;

    SELECT COUNT(*) INTO v_total
    FROM inscripcion WHERE id_alumno = NEW.id_alumno;
    IF v_total >= 5 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Un alumno no puede estar inscrito en más de 5 materias.';
    END IF;

    SELECT cupo, inscritos INTO v_cupo, v_inscritos
    FROM materia WHERE id_materia = NEW.id_materia;
    IF v_inscritos >= v_cupo THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La materia ya no tiene cupo disponible.';
    END IF;
END$$

/*
 2. AFTER INSERT: modifica DOS tablas (materia y alumno) y escribe en bitacora
	materia.inscritos + 1 ; alumno.materias_inscritas + 1 ; alumno.promedio recalculado
*/

DROP TRIGGER IF EXISTS trg_insc_ai_alta$$
CREATE TRIGGER trg_insc_ai_alta
AFTER INSERT ON inscripcion
FOR EACH ROW
BEGIN
    UPDATE materia
       SET inscritos = inscritos + 1
     WHERE id_materia = NEW.id_materia;

    UPDATE alumno
       SET materias_inscritas = materias_inscritas + 1,
           promedio = fn_promedio_alumno(NEW.id_alumno)
     WHERE id_alumno = NEW.id_alumno;

    INSERT INTO bitacora (tabla, operacion, detalle, usuario)
    VALUES ('Inscripcion', 'INSERT',
            CONCAT('Alumno ', NEW.id_alumno, ', materia ', NEW.id_materia,
                   ', calificacion ', IFNULL(NEW.calificacion, 'sin calificar'),
                   ' (', fn_estado(NEW.calificacion), ')'),
            USER());
END$$

/*
 3. AFTER UPDATE: si cambia la calificacion, recalcula el promedio del alumno
    y guarda en bitacora el valor anterior y el nuevo con su estado
*/

DROP TRIGGER IF EXISTS trg_insc_au_calificacion$$

CREATE TRIGGER trg_insc_au_calificacion
AFTER UPDATE ON inscripcion
FOR EACH ROW
BEGIN
    IF NOT (OLD.calificacion <=> NEW.calificacion) THEN
        UPDATE alumno
           SET promedio = fn_promedio_alumno(NEW.id_alumno)
         WHERE id_alumno = NEW.id_alumno;

        INSERT INTO bitacora (tabla, operacion, detalle, usuario)
        VALUES ('Inscripcion', 'UPDATE',
                CONCAT('Alumno ', NEW.id_alumno, ', materia ', NEW.id_materia,
                       ', calificacion ', IFNULL(OLD.calificacion, 'sin calificar'),
                       ' -> ', IFNULL(NEW.calificacion, 'sin calificar'),
                       ' (', fn_estado(OLD.calificacion), ' -> ', fn_estado(NEW.calificacion), ')'),
                USER());
    END IF;
END$$
/*
 4. AFTER DELETE: libera el cupo de la materia, actualiza al alumno y registra la baja
	materia.inscritos - 1 ; alumno.materias_inscritas - 1 ; alumno.promedio recalculado
*/
DROP TRIGGER IF EXISTS trg_insc_ad_baja$$
CREATE TRIGGER trg_insc_ad_baja
AFTER DELETE ON inscripcion
FOR EACH ROW
BEGIN
    UPDATE materia
       SET inscritos = GREATEST(inscritos - 1, 0)
     WHERE id_materia = OLD.id_materia;

    UPDATE alumno
       SET materias_inscritas = GREATEST(materias_inscritas - 1, 0),
           promedio           = fn_promedio_alumno(OLD.id_alumno)
     WHERE id_alumno = OLD.id_alumno;

    INSERT INTO bitacora (tabla, operacion, detalle, usuario)
    VALUES ('Inscripcion', 'DELETE',
            CONCAT('Alumno ', OLD.id_alumno, ', materia ', OLD.id_materia,
                   ', calificacion ', IFNULL(OLD.calificacion, 'sin calificar')),
            USER());
END$$

DELIMITER ;

/*
   =======================     VISTAS     =============================
*/

-- Inscripciones con nombres legibles y el estado calculado por la funcion
CREATE OR REPLACE VIEW vw_inscripciones_detalle AS
SELECT a.id_alumno, a.nombre AS alumno, m.nombre AS materia, 
	   m.creditos, i.calificacion, fn_estado(i.calificacion) AS estado
FROM inscripcion i
JOIN alumno  a ON a.id_alumno  = i.id_alumno
JOIN materia m ON m.id_materia = i.id_materia;

-- Cupo de cada materia (inscritos lo mantienen los triggers)
CREATE OR REPLACE VIEW vw_cupo_materias AS
SELECT id_materia,
       nombre,
       cupo,
       inscritos,
       cupo - inscritos AS disponibles
FROM materia;

/*
 Inscripciones de ejemplo. Se insertan DESPUES de crear los triggers para que
 alumno.promedio, alumno.materias_inscritas y materia.inscritos queden calculados.
 Luego se limpia la bitacora para empezar sin movimientos.
*/

DELIMITER $$
DROP PROCEDURE IF EXISTS sp_cargar_ejemplo$$

CREATE PROCEDURE sp_cargar_ejemplo()
BEGIN
    -- Solo si todavia no hay inscripciones (asi, volver a correr este script no borra la bitacora)
    IF (SELECT COUNT(*) FROM inscripcion) = 0 THEN
        INSERT INTO inscripcion (id_alumno, id_materia, calificacion)
        VALUES (1, 1, 90), (1, 2, 85), (2, 1, 70);
        TRUNCATE TABLE bitacora;
    END IF;
END$$

DELIMITER ;

CALL sp_cargar_ejemplo();
DROP PROCEDURE sp_cargar_ejemplo;

/*
==================================== PRUEBAS (quita los "-- ", y depués ejecuta de una en una) ===========================================
*/
-- SELECT * FROM alumno;                      	 									  -- materias_inscritas y promedio los puso el trigger
-- SELECT * FROM materia;                      										  -- inscritos lo puso el trigger
-- SELECT * FROM vw_inscripciones_detalle;
-- CALL sp_reporte_alumnos();
-- SELECT fn_promedio_alumno(1);               										  -- 87.50 con los datos de ejemplo
-- CALL sp_inscribir_alumno(2, 2, 88);         										  -- OK: cambian alumno 2 y materia 2 (trigger 2)
-- CALL sp_inscribir_alumno(2, 2, 88);         										  -- error: ya esta inscrito
-- CALL sp_inscribir_alumno(99, 1, NULL);      										  -- error: el alumno no existe
-- UPDATE inscripcion SET calificacion = 95 WHERE id_alumno = 2 AND id_materia = 2;   -- trigger 3
-- UPDATE inscripcion SET calificacion = 101 WHERE id_alumno = 2 AND id_materia = 2;  -- error CHECK
-- DELETE FROM inscripcion WHERE id_alumno = 2 AND id_materia = 2;                    -- trigger 4
-- SELECT * FROM bitacora ORDER BY id_bitacora DESC;

-- Transaccion con ROLLBACK:
/*
 START TRANSACTION;
     DELETE FROM inscripcion WHERE id_alumno = 1;
     SELECT COUNT(*) FROM inscripcion;       										  -- 1
 ROLLBACK;
 SELECT COUNT(*) FROM inscripcion;           										  -- vuelve a ser 3
*/