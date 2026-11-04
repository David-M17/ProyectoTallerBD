package dao;

/**
 *
 * @author David MD
 */
public class RegistrosRelacionadosException extends DaoException {
     private final int cantidad;
     
     public RegistrosRelacionadosException(String mensaje, int cantidad) {
          super(mensaje);
          this.cantidad = cantidad;
     }
     
     public int getCantidad(){
          return cantidad;
     }
     
}
