package main;

import dao.AlumnoDao;
import dao.DaoException;
import dao.RegistrosRelacionadosException;
import model.Alumno;

/**
 *
 * @author David MD
 */

public class ProyectoTallerBD {

    public static void main(String[] args) {
        AlumnoDao dao = new AlumnoDao();
        try {
            for (Alumno a : dao.consultar()) {
                System.out.println(a.idAlumno() + " - " + a.nombre() + " - " + a.correo());
            }

            Alumno nuevo = dao.insertar(new Alumno(0, "Prueba", null));
            System.out.println("Insertado con id " + nuevo.idAlumno());

            dao.modificar(new Alumno(nuevo.idAlumno(), "Prueba 2", "prueba@mail.com"));
            dao.eliminar(nuevo);
            System.out.println("Prueba eliminada sin problema");

            dao.eliminar(new Alumno(1, "Ana López", null));   // tiene inscripciones
        } catch (RegistrosRelacionadosException e) {
            System.out.println(e.getMessage() + " (" + e.getCantidad() + " registros)");
        } catch (DaoException e) {
            e.printStackTrace();
            if ( e.getCause() != null ) {
                 System.out.println("Causa: " + e.getCause().getMessage());
            }
                 
        }
    }
}
