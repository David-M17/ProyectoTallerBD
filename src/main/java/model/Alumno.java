package model;

/**
 *
 * @author David MD
 */
public record Alumno(int idAlumno, String nombre, String correo) {
     @Override
     public String toString(){
          return nombre;
     }
}
