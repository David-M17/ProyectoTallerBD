package dao;

import java.sql.SQLException;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

/**
 * Traduce los errores de PostgreSQL a mensajes que el usuario pueda entender.
 * Los mensajes de los procedimientos y triggers (RAISE EXCEPTION) se muestran tal cual;
 * las violaciones de CHECK y de UNIQUE se traducen segun el nombre de la restriccion.
 */
final class ErroresSql {

    private static final String RAISE_EXCEPTION = "P0001";
    private static final String VIOLACION_UNICO = "23505";
    private static final String VIOLACION_CHECK = "23514";

    private ErroresSql() { }

    // Devuelve el mensaje para el usuario, o porDefecto si no se reconoce el error.
    static String mensaje(SQLException e, String porDefecto) {
        String estado = e.getSQLState();
        String restriccion = null;
        String textoServidor = null;
        if (e instanceof PSQLException p && p.getServerErrorMessage() != null) {
            ServerErrorMessage s = p.getServerErrorMessage();
            restriccion = s.getConstraint();
            textoServidor = s.getMessage();
        }

        if (RAISE_EXCEPTION.equals(estado) && textoServidor != null) {
            return textoServidor;
        }
        if (restriccion != null && (VIOLACION_CHECK.equals(estado) || VIOLACION_UNICO.equals(estado))) {
            switch (restriccion) {
                case "chk_alumno_nombre" -> {
                     return "El nombre del alumno no puede estar vacío.";
                  }
                case "chk_alumno_correo" -> {
                     return "El correo no tiene un formato válido (Utilice la forma: nombre@dominio.com).";
                  }
                case "chk_materia_nombre" -> {
                     return "El nombre de la materia no puede estar vacío.";
                  }
                case "chk_materia_creditos" -> {
                     return "Los créditos deben estar entre 1 y 10.";
                  }
                case "chk_insc_calificacion" -> {
                     return "La calificación debe estar entre 0 y 100.";
                  }
                case "ux_alumno_correo" -> {
                     return "Ya existe un alumno con ese correo.";
                  }
                case "pk_inscripcion" -> {
                     return "El alumno ya está inscrito en esa materia.";
                  }
                default -> {
                  }
            }
        }
        return porDefecto;
    }
}
