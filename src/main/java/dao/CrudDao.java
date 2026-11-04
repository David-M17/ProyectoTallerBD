package dao;

import java.util.List;

/**
 *
 * @author David MD
 * @param <T>
 */
public interface CrudDao<T> {
     T insertar(T entidad) throws DaoException;
     
     List<T> consultar() throws DaoException;
     
     void modificar(T entidad) throws DaoException;
     
     // Lanza RegistrosRelacionadosException si hay hijos que impiden la eliminación
     void eliminar(T entidad) throws DaoException;
     
     // Borra primero los hijos y después al padre en una transacción.
     void eliminarEnCascada(T entidad) throws DaoException;
}
