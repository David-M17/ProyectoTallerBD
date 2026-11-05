package dao;

import config.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Inscripcion;

/**
 *
 * @author sajit
 */
public class InscripcionDao implements CrudDao<Inscripcion> {

    @Override
    public Inscripcion insertar(Inscripcion i) throws DaoException {
        String sql = "INSERT INTO inscripcion (id_alumno, id_materia, calificacion) VALUES (?, ?, ?)";
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, i.idAlumno());
                ps.setInt(2, i.idMateria());
                ps.setBigDecimal(3, i.calificacion());
                ps.executeUpdate();
                return i;
        } catch (SQLException e) {
               if ("23505".equals(e.getSQLState())) {
                    throw new DaoException("El alumno ya está inscrito en esa materia.", e);
               }
               if ("23503".equals(e.getSQLState())) {
                    throw new DaoException("El alumno o la materia no existe.", e);
               }
               throw new DaoException("No se pudo insertar la inscripción.", e);
        }
    }

    @Override
    public List<Inscripcion> consultar() throws DaoException {
        String sql = "SELECT id_alumno, id_materia, calificacion FROM inscripcion ORDER BY id_alumno, id_materia";
        List<Inscripcion> lista = new ArrayList<>();
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
             while (rs.next()) {
                 lista.add(new Inscripcion(
                        rs.getInt("id_alumno"),
                        rs.getInt("id_materia"),
                        rs.getBigDecimal("calificacion")));
                 }
            return lista;
        } catch (SQLException e) {
            throw new DaoException("No se pudo consultar las inscripciones.", e);
        }
    }

    @Override
    public void modificar(Inscripcion i) throws DaoException {
        String sql = "UPDATE inscripcion SET calificacion = ? WHERE id_alumno = ? AND id_materia = ?";
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setBigDecimal(1, i.calificacion());
                ps.setInt(2, i.idAlumno());
                ps.setInt(3, i.idMateria());
                if (ps.executeUpdate() == 0) {
                    throw new DaoException("La inscripción del alumno " + i.idAlumno() + 
                                           " en la materia " + i.idMateria() + " no existe.");
                }
        } catch (SQLException e) {
            throw new DaoException("No se pudo modificar la inscripción.", e);
        }
    }

    @Override
    public void eliminar(Inscripcion i) throws DaoException {
        String sql = "DELETE FROM inscripcion WHERE id_alumno = ? AND id_materia = ?";
        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, i.idAlumno());
                ps.setInt(2, i.idMateria());
                ps.executeUpdate(); 
        } catch (SQLException e) {
            throw new DaoException("No se pudo eliminar la inscripción.", e);
        }
    }

    @Override
    public void eliminarEnCascada(Inscripcion i) throws DaoException {
        // La tabla 'inscripcion' no tiene tablas hijas que dependan de ella (es el nivel más bajo),
        // por lo que la eliminación en cascada aquí es idéntica a una eliminación normal.
        eliminar(i);
    }
}