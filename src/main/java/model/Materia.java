package model;

/**
 *
 * @author David MD
 */
public record Materia(int idMateria, String nombre, int creditos) {
     
     @Override
     public String toString() {
          return nombre;
     }
}
