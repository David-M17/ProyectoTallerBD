package dao;

import config.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import model.Materia;

/**
 *
 * @author David MD
 */
public class MateriaDao implements CrudDao<Materia> {
// Codigo de error de MySQL 1451: no se puede borrar la fila padre (llave foranea)
     private static final int FK_VIOLATION = 1451;
     
     @Override
     public Materia insertar(Materia m) throws DaoException{
          String sql = "INSERT INTO materia (nombre, creditos) VALUES (?, ?)";
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
               ps.setString(1, m.nombre());
               ps.setInt(2, m.creditos());
               ps.executeUpdate();
               try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    return new Materia(rs.getInt(1),m.nombre(), m.creditos());
               }
          } catch (SQLException e) {
               throw new DaoException(ErroresSql.mensaje(e, "No se pudo insertar la materia."), e);
          }
     }
     
     @Override
     public List<Materia> consultar() throws DaoException {
          String sql = "SELECT id_materia, nombre, creditos FROM materia ORDER BY id_materia";
          List<Materia> lista = new ArrayList<>();
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql);
               ResultSet rs = ps.executeQuery()) {
               while (rs.next()) {
                    lista.add(new Materia(
                            rs.getInt("id_materia"),
                            rs.getString("nombre"),
                            rs.getInt("creditos")));
               }
               return lista;
          } catch (SQLException e){
               throw new DaoException("No se pudo consultar las materias.", e);
          }
     }
     
     @Override
     public void modificar(Materia m) throws DaoException {
          String sql = "UPDATE materia SET nombre = ?, creditos = ? WHERE id_materia = ?";
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql)){
               ps.setString(1, m.nombre());
               ps.setInt(2, m.creditos());
               ps.setInt(3, m.idMateria());
               if (ps.executeUpdate() == 0) {
                    throw new DaoException("La materia " + m.idMateria() + " ya no existe.");
               }
          } catch (SQLException e) {
               throw new DaoException(ErroresSql.mensaje(e, "No se pudo modificar la materia."), e);
          }
     }
     
     @Override 
     public void eliminar(Materia m) throws DaoException {
          String sql = "DELETE FROM materia WHERE id_materia = ?";
          try(Connection con = ConnectionFactory.getConnection();
              PreparedStatement ps = con.prepareStatement(sql)) {
               ps.setInt(1, m.idMateria());
               ps.executeUpdate();
               
          } catch (SQLException e) {
               if (e.getErrorCode() == FK_VIOLATION) {
                    throw new RegistrosRelacionadosException(
                            "No se puede eliminar la materia porque tiene inscripciones.",
                            contarInscripciones(m.idMateria()));
               }
               throw new DaoException("No se pudo eliminar la materia.", e);
          }
     }
     
     @Override
     public void eliminarEnCascada(Materia m) throws DaoException {
          String sqlHijos = "DELETE FROM inscripcion WHERE id_materia = ?";
          String sqlPadre = "DELETE FROM materia WHERE id_materia = ?";
          try (Connection con = ConnectionFactory.getConnection()) {
               con.setAutoCommit(false);
               try (PreparedStatement hijos = con.prepareStatement(sqlHijos);
                    PreparedStatement padre = con.prepareStatement(sqlPadre)) {
                    hijos.setInt(1, m.idMateria());
                    hijos.executeUpdate();
                    padre.setInt(1, m.idMateria());
                    padre.executeUpdate();
                    con.commit();
               } catch (SQLException e) {
                    con.rollback();
                    throw e;
               }
               
          } catch (SQLException e) {
               throw new DaoException("No se pudo eliminar la materia y sus inscripciones.", e);
          }
     }
     
     private int contarInscripciones(int idMateria) throws DaoException{
          String sql = "SELECT COUNT(*) FROM inscripcion WHERE id_materia = ?";
          try (Connection con = ConnectionFactory.getConnection();
               PreparedStatement ps = con.prepareStatement(sql)) {
               ps.setInt(1, idMateria);
               try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
               }
          } catch (SQLException e){
               throw new DaoException("No se pudo contar las inscripciones.", e);
          }
     }
}
