package dao;

import config.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Consultas de solo lectura para los reportes
public class ReporteDao {

    // Resultado generico de un reporte: nombres de columnas y filas.
    public record Resultado(String[] columnas, List<Object[]> filas) { }

    /** Reporte 1: inscripciones con nombres legibles y estado (vista vw_inscripciones_detalle).
      * @return 
      * @throws dao.DaoException */
    public Resultado inscripcionesDetalle() throws DaoException {
        return ejecutar("SELECT id_alumno AS `IdAlumno`, alumno AS `Alumno`, materia AS `Materia`, "
                + "creditos AS `Créditos`, calificacion AS `Calificación`, estado AS `Estado` "
                + "FROM vw_inscripciones_detalle ORDER BY alumno, materia",
                "No se pudo generar el reporte de inscripciones.");
    }

    /** Reporte 2: materias y promedio por alumno (procedimiento sp_reporte_alumnos).
      * @return 
      * @throws dao.DaoException */
    public Resultado promedioPorAlumno() throws DaoException {
        return ejecutar("CALL sp_reporte_alumnos()",
                "No se pudo generar el reporte de promedios.");
    }

    /** Reporte 3: cupo de las materias (vista vw_cupo_materias, mantenida por los triggers).
      * @return
      * @throws dao.DaoException  */
    public Resultado cupoMaterias() throws DaoException {
        return ejecutar("SELECT id_materia AS `IdMateria`, nombre AS `Materia`, cupo AS `Cupo`, "
                + "inscritos AS `Inscritos`, disponibles AS `Disponibles` "
                + "FROM vw_cupo_materias ORDER BY id_materia",
                "No se pudo generar el reporte de cupo.");
    }

    /** Reporte 4: bitacora de auditoria llenada por el trigger, lo mas reciente primero.
      * @return 
      * @throws dao.DaoException */
    public Resultado bitacora() throws DaoException {
        return ejecutar("SELECT id_bitacora AS `Id`, tabla AS `Tabla`, operacion AS `Operación`, "
                + "detalle AS `Detalle`, fecha AS `Fecha`, usuario AS `Usuario` "
                + "FROM bitacora ORDER BY id_bitacora DESC",
                "No se pudo generar la bitácora.");
    }

    private Resultado ejecutar(String sql, String errorPorDefecto) throws DaoException {
        try (Connection c = ConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData md = rs.getMetaData();
            int n = md.getColumnCount();
            String[] columnas = new String[n];
            for (int i = 0; i < n; i++) {
                columnas[i] = md.getColumnLabel(i + 1);
            }
            List<Object[]> filas = new ArrayList<>();
            while (rs.next()) {
                Object[] fila = new Object[n];
                for (int i = 0; i < n; i++) {
                    fila[i] = rs.getObject(i + 1);
                }
                filas.add(fila);
            }
            return new Resultado(columnas, filas);
        } catch (SQLException e) {
            throw new DaoException(errorPorDefecto + " " + e.getMessage()
                    + "\nAsegurate de haber ejecutado sql/02_extras.sql", e);
        }
    }
}
