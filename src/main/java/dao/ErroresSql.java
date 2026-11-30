package dao;

import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traduce los errores de MySQL a mensajes que el usuario pueda entender.
 * Los mensajes de los procedimientos y triggers (SIGNAL SQLSTATE '45000', error 1644)
 * se muestran tal cual; las violaciones de CHECK (3819) y de UNIQUE (1062) se traducen
 * segun el nombre de la restriccion que MySQL menciona en su mensaje.
 */
final class ErroresSql {

    private static final int SIGNAL_PERSONALIZADO = 1644;
    private static final int VIOLACION_UNICO = 1062;
    private static final int VIOLACION_CHECK = 3819;

    // "Check constraint 'chk_alumno_nombre' is violated."
    private static final Pattern PATRON_CHECK = Pattern.compile("Check constraint '([^']+)'");
    // "Duplicate entry 'x' for key 'alumno.ux_alumno_correo'"
    private static final Pattern PATRON_UNICO = Pattern.compile("for key '([^']+)'");

    private ErroresSql() { }

    /** Devuelve el mensaje para el usuario, o porDefecto si no se reconoce el error. */
    static String mensaje(SQLException e, String porDefecto) {
        int codigo = e.getErrorCode();
        String texto = e.getMessage() == null ? "" : e.getMessage();

        if (codigo == SIGNAL_PERSONALIZADO) {
            // ya viene en espanol desde el procedimiento / trigger
            // (algunos drivers antepone "(conn=NN) ", se lo quitamos)
            return texto.replaceFirst("^\\(conn=\\d+\\)\\s*", "");
        }
        String restriccion = null;
        if (codigo == VIOLACION_CHECK) {
            Matcher m = PATRON_CHECK.matcher(texto);
            if (m.find()) restriccion = m.group(1);
        } else if (codigo == VIOLACION_UNICO) {
            Matcher m = PATRON_UNICO.matcher(texto);
            if (m.find()) {
                restriccion = m.group(1);
                int punto = restriccion.lastIndexOf('.');
                if (punto >= 0) restriccion = restriccion.substring(punto + 1);
            }
        }
        if (restriccion != null) {
            switch (restriccion) {
                case "chk_alumno_nombre":     return "El nombre del alumno no puede estar vacío.";
                case "chk_alumno_correo":     return "El correo no tiene un formato válido (ejemplo: nombre@dominio.com).";
                case "chk_materia_nombre":    return "El nombre de la materia no puede estar vacío.";
                case "chk_materia_creditos":  return "Los créditos deben estar entre 1 y 10.";
                case "chk_insc_calificacion": return "La calificación debe estar entre 0 y 100.";
                case "ux_alumno_correo":      return "Ya existe un alumno con ese correo.";
                case "PRIMARY":               return "El alumno ya está inscrito en esa materia.";
                default: break;
            }
        }
        return porDefecto;
    }
}
