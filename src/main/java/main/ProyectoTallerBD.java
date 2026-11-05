package main;

import dao.*;
import model.*;
import java.math.BigDecimal;
/**
 *
 * @author David MD
 */

public class ProyectoTallerBD {

    public static void main(String[] args) {
    MateriaDao materiaDao = new MateriaDao();
    InscripcionDao inscDao = new InscripcionDao();
    try {
        materiaDao.consultar().forEach(m ->
            System.out.println(m.idMateria() + " - " + m.nombre() + " - " + m.creditos()));
        inscDao.consultar().forEach(i ->
            System.out.println(i.idAlumno() + "/" + i.idMateria() + " = " + i.calificacion()));

        inscDao.insertar(new Inscripcion(2, 2, null));
        inscDao.modificar(new Inscripcion(2, 2, new BigDecimal("95.5")));
        inscDao.eliminar(new Inscripcion(2, 2, null));
        System.out.println("CRUD de inscripcion OK");

        Materia m = materiaDao.insertar(new Materia(0, "Prueba", 3));
        materiaDao.modificar(new Materia(m.idMateria(), "Prueba 2", 4));
        materiaDao.eliminar(m);
        System.out.println("CRUD de materia OK");
        
        AlumnoDao alumnoDao = new AlumnoDao();
        Alumno t = alumnoDao.insertar(new Alumno(0, "Cascada", null));
        inscDao.insertar(new Inscripcion(t.idAlumno(), 1, null));
        try {
          alumnoDao.eliminar(t);
        } catch (RegistrosRelacionadosException e) {
          System.out.println("Hijos encontrados: " + e.getCantidad());   // debe ser 1
        }
        alumnoDao.eliminarEnCascada(t);
        System.out.println("Cascada OK");
    } catch (DaoException e) {
        e.printStackTrace();
    }

    // Casos de error esperados
    try {
        inscDao.insertar(new Inscripcion(1, 1, null));        // ya existe
    } catch (DaoException e) {
        System.out.println("Esperado: " + e.getMessage());
    }
    try {
        inscDao.insertar(new Inscripcion(99, 1, null));       // alumno inexistente
    } catch (DaoException e) {
        System.out.println("Esperado: " + e.getMessage());
    }
    try {
        materiaDao.eliminar(new Materia(1, "Bases de Datos", 5));   // tiene inscripciones
    } catch (RegistrosRelacionadosException e) {
        System.out.println(e.getMessage() + " (" + e.getCantidad() + " registros)");
    } catch (DaoException e) {
        e.printStackTrace();
    }
}
}
