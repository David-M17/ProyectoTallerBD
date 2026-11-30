package main;

import ui.MenuIndex;

/**
 * Unico punto de entrada de la aplicacion (capa main).
 * Solo configura el aspecto y abre la ventana, no contiene logica.
 *
 * @author David MD
 */
public class ProyectoTallerBD {

    private static final java.util.logging.Logger logger =
            java.util.logging.Logger.getLogger(ProyectoTallerBD.class.getName());

    public static void main(String[] args) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.WARNING, "No se pudo aplicar Nimbus", ex);
        }
        java.awt.EventQueue.invokeLater(() -> new MenuIndex().setVisible(true));
    }
}
