package ui;

import dao.DaoException;
import dao.ReporteDao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Ventana de reportes (equivalente a FormReportes de la version .NET).
 * Hecha a mano (sin .form) para no chocar con la GUI generada de MenuIndex.
 *   1) Inscripciones detalle  -> vista vw_inscripciones_detalle (usa fn_estado)
 *   2) Promedio por alumno    -> procedimiento sp_reporte_alumnos (usa fn_promedio_alumno)
 *   3) Cupo de materias       -> vista vw_cupo_materias (la mantienen los triggers)
 *   4) Bitacora               -> tabla llenada por el trigger de auditoria
 */
public class VentanaReportes extends JDialog {

    private static final Color MORADO = new Color(102, 0, 153);

    private final ReporteDao dao = new ReporteDao();
    private final JTabbedPane pestanas = new JTabbedPane();
    private final JTable tblInscripciones = crearTabla();
    private final JTable tblPromedios = crearTabla();
    private final JTable tblCupo = crearTabla();
    private final JTable tblBitacora = crearTabla();

    public VentanaReportes(JFrame padre) {
        super(padre, "Reportes", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JLabel titulo = new JLabel("Reportes");
        titulo.setFont(new Font("Segoe UI Black", Font.PLAIN, 18));

        JButton btnActualizar = new JButton("Actualizar");
        btnActualizar.setBackground(MORADO);
        btnActualizar.setForeground(Color.WHITE);
        btnActualizar.addActionListener(e -> cargarTodo());

        JButton btnCerrar = new JButton("Cerrar");
        btnCerrar.addActionListener(e -> dispose());

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 12, 6, 12));
        arriba.add(titulo, BorderLayout.WEST);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.add(btnActualizar);
        botones.add(btnCerrar);
        arriba.add(botones, BorderLayout.EAST);

        pestanas.addTab("Inscripciones detalle", new JScrollPane(tblInscripciones));
        pestanas.addTab("Promedio por alumno", new JScrollPane(tblPromedios));
        pestanas.addTab("Cupo de materias", new JScrollPane(tblCupo));
        pestanas.addTab("Bitácora", new JScrollPane(tblBitacora));

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(arriba, BorderLayout.NORTH);
        getContentPane().add(pestanas, BorderLayout.CENTER);

        setSize(760, 460);
        setLocationRelativeTo(padre);
        cargarTodo();
    }

    private static JTable crearTabla() {
        JTable t = new JTable();
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }

    private void cargarTodo() {
        try {
            mostrar(tblInscripciones, dao.inscripcionesDetalle());
            mostrar(tblPromedios, dao.promedioPorAlumno());
            mostrar(tblCupo, dao.cupoMaterias());
            mostrar(tblBitacora, dao.bitacora());
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrar(JTable tabla, ReporteDao.Resultado r) {
        DefaultTableModel modelo = new DefaultTableModel(r.columnas(), 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        for (Object[] fila : r.filas()) {
            modelo.addRow(fila);
        }
        tabla.setModel(modelo);
    }
}
