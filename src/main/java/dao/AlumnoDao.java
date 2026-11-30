package dao;

import config.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Alumno;

/**
 *
 * @author David MD
 */
public class AlumnoDao implements CrudDao<Alumno> {
     // Codigo de error de MySQL 1451: no se puede borrar la fila padre (llave foranea)
     private static final int FK_VIOLATION = 1451;
     
     @Override
     public Alumno insertar(Alumno a) throws DaoException{
          String sql = "INSERT INTO alumno (nombre, correo) VALUES (?, ?)";
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
               ps.setString(1, a.nombre());
               ps.setString(2, a.correo());
               ps.executeUpdate();
               try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    return new Alumno(rs.getInt(1),a.nombre(), a.correo());
               }
          } catch (SQLException e) {
               throw new DaoException(ErroresSql.mensaje(e, "No se pudo insertar el alumno."), e);
          }
     }
     
     @Override
     public List<Alumno> consultar() throws DaoException {
          String sql = "SELECT id_alumno, nombre, correo FROM alumno ORDER BY id_alumno";
          List<Alumno> lista = new ArrayList<>();
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql);
               ResultSet rs = ps.executeQuery()) {
               while (rs.next()) {
                    lista.add(new Alumno(
                            rs.getInt("id_alumno"),
                            rs.getString("nombre"),
                            rs.getString("correo")));
               }
               return lista;
          } catch (SQLException e){
               throw new DaoException("No se pudo consultar los alumnos.", e);
          }
     }
     
     @Override
     public void modificar(Alumno a) throws DaoException {
          String sql = "UPDATE alumno SET nombre = ?, correo = ? WHERE id_alumno = ?";
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql)){
               ps.setString(1, a.nombre());
               ps.setString(2, a.correo());
               ps.setInt(3, a.idAlumno());
               if (ps.executeUpdate() == 0) {
                    throw new DaoException("El alumno " + a.idAlumno() + " ya no existe.");
               }
          } catch (SQLException e) {
               throw new DaoException(ErroresSql.mensaje(e, "No se pudo modificar el alumno."), e);
          }
     }
     
     @Override 
     public void eliminar(Alumno a) throws DaoException {
          String sql = "DELETE FROM alumno WHERE id_alumno = ?";
          try(Connection con = ConnectionFactory.getConnection();
              PreparedStatement ps = con.prepareStatement(sql)) {
               ps.setInt(1, a.idAlumno());
               ps.executeUpdate();
               
          } catch (SQLException e) {
               if (e.getErrorCode() == FK_VIOLATION) {
                    throw new RegistrosRelacionadosException(
                            "No se puede eliminar al alumno porque tiene inscripciones.",
                            contarInscripciones(a.idAlumno()));
               }
               throw new DaoException("No se pudo eliminar el alumno.", e);
          }
     }
     
     @Override
     public void eliminarEnCascada(Alumno a) throws DaoException {
          String sqlHijos = "DELETE FROM inscripcion WHERE id_alumno = ?";
          String sqlPadre = "DELETE FROM alumno WHERE id_alumno = ?";
          try (Connection con = ConnectionFactory.getConnection()) {
               con.setAutoCommit(false);
               try (PreparedStatement hijos = con.prepareStatement(sqlHijos);
                    PreparedStatement padre = con.prepareStatement(sqlPadre)) {
                    hijos.setInt(1, a.idAlumno());
                    hijos.executeUpdate();
                    padre.setInt(1, a.idAlumno());
                    padre.executeUpdate();
                    con.commit();
               } catch (SQLException e) {
                    con.rollback();
                    throw e;
               }
               
          } catch (SQLException e) {
               throw new DaoException("No se pudo eliminar el alumno y sus inscripciones.", e);
          }
     }
     
     private int contarInscripciones(int idAlumno) throws DaoException{
          String sql = "SELECT COUNT(*) FROM inscripcion WHERE id_alumno = ?";
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql)) {
               ps.setInt(1, idAlumno);
               try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
               }
          } catch (SQLException e){
               throw new DaoException("No se pudo contar las inscripciones.", e);
          }
     }
}
