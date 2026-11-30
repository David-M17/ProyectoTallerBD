package ui;

import dao.*;
import model.*;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author sajit
 */
public class MenuIndex extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger
            .getLogger(MenuIndex.class.getName());

    private final AlumnoDao alumnoDao = new AlumnoDao();
    private final MateriaDao materiaDao = new MateriaDao();
    private final InscripcionDao inscripcionDao = new InscripcionDao();

    public MenuIndex() {
        initComponents();
        setLocationRelativeTo(null); // Centra la ventana
        // Al cambiar de tabla se borra la busqueda (igual que en la version .NET)
        cmbTabla.addActionListener(e -> {
            txtBuscar.setText("");
            cargarTabla();
        });
        crearBarraBusqueda();
        crearMenuReportes();
        cargarTabla();
    }

    // ---- Buscar / Limpiar (equivalente a Buscar() de la version .NET) ----
    // Se arma a mano, fuera del codigo generado. Filtra en memoria las filas ya
    // cargadas: una fila se muestra si CUALQUIER columna contiene el texto
    // (sin distinguir mayusculas). Con el texto vacio se muestran todas.
    private final JTextField txtBuscar = new JTextField(18);
    private final JLabel lblResultados = new JLabel(" ");

    private void crearBarraBusqueda() {
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.setBackground(new java.awt.Color(91, 42, 134));
        btnBuscar.setForeground(java.awt.Color.WHITE);
        btnBuscar.addActionListener(e -> buscar());
        JButton btnLimpiar = new JButton("Limpiar");
        btnLimpiar.setBackground(new java.awt.Color(177, 74, 237));
        btnLimpiar.setForeground(java.awt.Color.WHITE);
        btnLimpiar.addActionListener(e -> {
            txtBuscar.setText("");
            buscar();
            txtBuscar.requestFocusInWindow();
        });
        txtBuscar.addActionListener(e -> buscar()); // Enter = Buscar

        // Igual que en la version .NET: el campo de busqueda queda a la derecha del combo
        // y los botones Buscar/Limpiar a la derecha de Insertar/Modificar/Eliminar.
        // Se vuelve a definir el layout de jPanel1 (con los mismos componentes y medidas)
        // para no tocar initComponents.
        javax.swing.GroupLayout.Alignment IZQ = javax.swing.GroupLayout.Alignment.LEADING;
        javax.swing.GroupLayout.Alignment BASE = javax.swing.GroupLayout.Alignment.BASELINE;
        int P = javax.swing.GroupLayout.PREFERRED_SIZE;
        int D = javax.swing.GroupLayout.DEFAULT_SIZE;
        javax.swing.GroupLayout lay = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(lay);
        lay.setHorizontalGroup(
            lay.createParallelGroup(IZQ)
            .addGroup(lay.createSequentialGroup()
                .addContainerGap().addComponent(jLabel1))
            .addGroup(lay.createSequentialGroup()
                .addGap(91, 91, 91)
                .addGroup(lay.createParallelGroup(IZQ)
                    .addComponent(cmbTabla, P, 121, P)
                    .addGroup(lay.createSequentialGroup()
                        .addComponent(btnInsertar).addGap(26, 26, 26)
                        .addComponent(btnModificar).addGap(26, 26, 26)
                        .addComponent(btnEliminar)))
                .addGap(40, 40, 40)
                .addGroup(lay.createParallelGroup(IZQ)
                    .addComponent(txtBuscar, P, 260, P)
                    .addGroup(lay.createSequentialGroup()
                        .addComponent(btnBuscar).addGap(10, 10, 10)
                        .addComponent(btnLimpiar).addGap(12, 12, 12)
                        .addComponent(lblResultados)))
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(lay.createSequentialGroup()
                .addContainerGap().addComponent(jScrollPane1).addContainerGap())
        );
        lay.setVerticalGroup(
            lay.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(lay.createParallelGroup(BASE)
                    .addComponent(cmbTabla, P, D, P)
                    .addComponent(txtBuscar, P, D, P))
                .addGap(18, 18, 18)
                .addGroup(lay.createParallelGroup(BASE)
                    .addComponent(btnInsertar).addComponent(btnModificar).addComponent(btnEliminar)
                    .addComponent(btnBuscar).addComponent(btnLimpiar).addComponent(lblResultados))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 55, Short.MAX_VALUE)
                .addComponent(jScrollPane1, P, 348, P)
                .addContainerGap()
        );
    }

    private void buscar() {
        String texto = txtBuscar.getText().trim();
        javax.swing.table.TableModel modelo = tblDatos.getModel();
        javax.swing.table.TableRowSorter<javax.swing.table.TableModel> sorter =
                new javax.swing.table.TableRowSorter<>(modelo);
        if (!texto.isEmpty()) {
            // Pattern.quote: lo escrito se busca literal (comodines como . o * no cuentan)
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(texto)));
        }
        tblDatos.setRowSorter(sorter);
        int visibles = tblDatos.getRowCount();
        lblResultados.setText(texto.isEmpty() ? visibles + " registro(s)" : visibles + " resultado(s)");
    }

    // Menu "Reportes" (vista, promedio por alumno y bitacora). Se arma a mano,
    // fuera del codigo generado.
    private void crearMenuReportes() {
        JMenuBar barra = new JMenuBar();
        JMenu menu = new JMenu("Reportes");
        JMenuItem abrir = new JMenuItem("Abrir reportes...");
        abrir.addActionListener(e -> new VentanaReportes(this).setVisible(true));
        menu.add(abrir);
        barra.add(menu);
        setJMenuBar(barra);
        pack();
        setLocationRelativeTo(null);
    }

    private void cargarTabla() {
        String tabla = (String) cmbTabla.getSelectedItem();
        if (tabla == null)
            return;

        DefaultTableModel modelo = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Evita editar celdas directamente con doble clic
            }
        };

        try {
            switch (tabla) {
                case "Alumno" -> {
                    modelo.setColumnIdentifiers(new Object[] { "IdAlumno", "Nombre", "Correo" });
                    for (Alumno a : alumnoDao.consultar()) {
                        modelo.addRow(new Object[] { a.idAlumno(), a.nombre(), a.correo() });
                    }
                }
                case "Materia" -> {
                    modelo.setColumnIdentifiers(new Object[] { "IdMateria", "Nombre", "Créditos" });
                    for (Materia m : materiaDao.consultar()) {
                        modelo.addRow(new Object[] { m.idMateria(), m.nombre(), m.creditos() });
                    }
                }
                case "Inscripción" -> {
                    modelo.setColumnIdentifiers(new Object[] { "IdAlumno", "IdMateria", "Calificación" });
                    for (Inscripcion i : inscripcionDao.consultar()) {
                        modelo.addRow(new Object[] { i.idAlumno(), i.idMateria(), i.calificacion() });
                    }
                }
            }
            tblDatos.setModel(modelo);
            buscar(); // conserva el filtro despues de insertar, modificar o eliminar
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, "Error al consultar: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private BigDecimal parseCalificacion(String texto) {
        String limpio = texto.trim();
        if (limpio.isEmpty())
            return null;
        BigDecimal val = new BigDecimal(limpio);
        if (val.compareTo(BigDecimal.ZERO) < 0 || val.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("La calificación debe estar entre 0 y 100.");
        }
        return val;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated
    // Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        cmbTabla = new javax.swing.JComboBox<>();
        btnInsertar = new javax.swing.JButton();
        btnModificar = new javax.swing.JButton();
        btnEliminar = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblDatos = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel1.setFont(new java.awt.Font("Segoe UI Black", 0, 18)); // NOI18N
        jLabel1.setText("Administración de tablas");

        cmbTabla.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Alumno", "Materia", "Inscripción" }));

        btnInsertar.setBackground(new java.awt.Color(0, 0, 102));
        btnInsertar.setForeground(new java.awt.Color(255, 255, 255));
        btnInsertar.setText("Insertar");
        btnInsertar.addActionListener(this::btnInsertarActionPerformed);

        btnModificar.setBackground(new java.awt.Color(102, 0, 153));
        btnModificar.setForeground(new java.awt.Color(255, 255, 255));
        btnModificar.setText("Modificar");
        btnModificar.addActionListener(this::btnModificarActionPerformed);

        btnEliminar.setBackground(new java.awt.Color(102, 0, 102));
        btnEliminar.setForeground(new java.awt.Color(255, 255, 255));
        btnEliminar.setText("Eliminar");
        btnEliminar.addActionListener(this::btnEliminarActionPerformed);

        tblDatos.setModel(new javax.swing.table.DefaultTableModel(
                new Object[][] {
                        { null, null, null },
                        { null, null, null },
                        { null, null, null },
                        { null, null, null }
                },
                new String[] {
                        "IdAlumno", "Nombre", "Correo"
                }));
        jScrollPane1.setViewportView(tblDatos);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
                jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addGroup(jPanel1Layout
                                                        .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                                .addContainerGap()
                                                                .addComponent(jLabel1))
                                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                                .addGap(91, 91, 91)
                                                                .addGroup(jPanel1Layout.createParallelGroup(
                                                                        javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                                                .addComponent(btnInsertar)
                                                                                .addGap(26, 26, 26)
                                                                                .addComponent(btnModificar)
                                                                                .addGap(26, 26, 26)
                                                                                .addComponent(btnEliminar))
                                                                        .addComponent(cmbTabla,
                                                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                                                121,
                                                                                javax.swing.GroupLayout.PREFERRED_SIZE))))
                                                .addGap(0, 343, Short.MAX_VALUE))
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addContainerGap()
                                                .addComponent(jScrollPane1)))
                                .addContainerGap()));
        jPanel1Layout.setVerticalGroup(
                jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jLabel1)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(cmbTabla, javax.swing.GroupLayout.PREFERRED_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(btnInsertar)
                                        .addComponent(btnModificar)
                                        .addComponent(btnEliminar))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 55,
                                        Short.MAX_VALUE)
                                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 348,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap()));

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGap(0, 718, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(layout.createSequentialGroup()
                                        .addGap(0, 0, Short.MAX_VALUE)
                                        .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(0, 0, Short.MAX_VALUE))));
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGap(0, 515, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(layout.createSequentialGroup()
                                        .addGap(0, 0, Short.MAX_VALUE)
                                        .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(0, 0, Short.MAX_VALUE))));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnInsertarActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnInsertarActionPerformed
        // TODO add your handling code here:
        String tabla = (String) cmbTabla.getSelectedItem();
        try {
            switch (tabla) {
                case "Alumno" -> {
                    JTextField txtNombre = new JTextField();
                    JTextField txtCorreo = new JTextField();
                    JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
                    panel.add(new JLabel("Nombre:"));
                    panel.add(txtNombre);
                    panel.add(new JLabel("Correo (opcional):"));
                    panel.add(txtCorreo);

                    if (JOptionPane.showConfirmDialog(this, panel, "Insertar Alumno",
                            JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                        String correo = txtCorreo.getText().trim().isEmpty() ? null : txtCorreo.getText().trim();
                        alumnoDao.insertar(new Alumno(0, txtNombre.getText().trim(), correo));
                        cargarTabla();
                    }
                }
                case "Materia" -> {
                    JTextField txtNombre = new JTextField();
                    JTextField txtCreditos = new JTextField();
                    JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
                    panel.add(new JLabel("Nombre:"));
                    panel.add(txtNombre);
                    panel.add(new JLabel("Créditos:"));
                    panel.add(txtCreditos);

                    if (JOptionPane.showConfirmDialog(this, panel, "Insertar Materia",
                            JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                        int creditos = Integer.parseInt(txtCreditos.getText().trim());
                        materiaDao.insertar(new Materia(0, txtNombre.getText().trim(), creditos));
                        cargarTabla();
                    }
                }
                case "Inscripción" -> {
                    List<Alumno> alumnos = alumnoDao.consultar();
                    List<Materia> materias = materiaDao.consultar();
                    JComboBox<Alumno> cmbAlumno = new JComboBox<>(alumnos.toArray(Alumno[]::new));
                    JComboBox<Materia> cmbMateria = new JComboBox<>(materias.toArray(Materia[]::new));
                    JTextField txtCalif = new JTextField();

                    JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
                    panel.add(new JLabel("Alumno:"));
                    panel.add(cmbAlumno);
                    panel.add(new JLabel("Materia:"));
                    panel.add(cmbMateria);
                    panel.add(new JLabel("Calificación (0-100, opcional):"));
                    panel.add(txtCalif);

                    if (JOptionPane.showConfirmDialog(this, panel, "Insertar Inscripción",
                            JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                        Alumno a = (Alumno) cmbAlumno.getSelectedItem();
                        Materia m = (Materia) cmbMateria.getSelectedItem();
                        BigDecimal calif = parseCalificacion(txtCalif.getText());
                        inscripcionDao.insertar(new Inscripcion(a.idAlumno(), m.idMateria(), calif));
                        cargarTabla();
                    }
                }
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresa valores numéricos válidos.", "Error de formato",
                    JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException | DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }// GEN-LAST:event_btnInsertarActionPerformed

    private void btnModificarActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnModificarActionPerformed
        // TODO add your handling code here:
        int fila = tblDatos.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona una fila de la tabla primero.");
            return;
        }

        String tabla = (String) cmbTabla.getSelectedItem();
        try {
            switch (tabla) {
                case "Alumno" -> {
                    int id = (int) tblDatos.getValueAt(fila, 0);
                    String nombreAct = String.valueOf(tblDatos.getValueAt(fila, 1));
                    Object correoObj = tblDatos.getValueAt(fila, 2);

                    JTextField txtId = new JTextField(String.valueOf(id));
                    txtId.setEnabled(false);
                    JTextField txtNombre = new JTextField(nombreAct);
                    JTextField txtCorreo = new JTextField(correoObj == null ? "" : correoObj.toString());

                    JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
                    panel.add(new JLabel("ID Alumno (NE):"));
                    panel.add(txtId);
                    panel.add(new JLabel("Nombre:"));
                    panel.add(txtNombre);
                    panel.add(new JLabel("Correo:"));
                    panel.add(txtCorreo);

                    if (JOptionPane.showConfirmDialog(this, panel, "Modificar Alumno",
                            JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                        String correo = txtCorreo.getText().trim().isEmpty() ? null : txtCorreo.getText().trim();
                        alumnoDao.modificar(new Alumno(id, txtNombre.getText().trim(), correo));
                        cargarTabla();
                    }
                }
                case "Materia" -> {
                    int id = (int) tblDatos.getValueAt(fila, 0);
                    String nombreAct = String.valueOf(tblDatos.getValueAt(fila, 1));
                    int credAct = (int) tblDatos.getValueAt(fila, 2);

                    JTextField txtId = new JTextField(String.valueOf(id));
                    txtId.setEnabled(false);
                    JTextField txtNombre = new JTextField(nombreAct);
                    JTextField txtCreditos = new JTextField(String.valueOf(credAct));

                    JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
                    panel.add(new JLabel("ID Materia (NE):"));
                    panel.add(txtId);
                    panel.add(new JLabel("Nombre:"));
                    panel.add(txtNombre);
                    panel.add(new JLabel("Créditos:"));
                    panel.add(txtCreditos);

                    if (JOptionPane.showConfirmDialog(this, panel, "Modificar Materia",
                            JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                        int creditos = Integer.parseInt(txtCreditos.getText().trim());
                        materiaDao.modificar(new Materia(id, txtNombre.getText().trim(), creditos));
                        cargarTabla();
                    }
                }
                case "Inscripción" -> {
                    int idAlum = (int) tblDatos.getValueAt(fila, 0);
                    int idMat = (int) tblDatos.getValueAt(fila, 1);
                    Object califObj = tblDatos.getValueAt(fila, 2);

                    JTextField txtIdAlum = new JTextField(String.valueOf(idAlum));
                    txtIdAlum.setEnabled(false);
                    JTextField txtIdMat = new JTextField(String.valueOf(idMat));
                    txtIdMat.setEnabled(false);
                    JTextField txtCalif = new JTextField(califObj == null ? "" : califObj.toString());

                    JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
                    panel.add(new JLabel("ID Alumno (NE):"));
                    panel.add(txtIdAlum);
                    panel.add(new JLabel("ID Materia (NE):"));
                    panel.add(txtIdMat);
                    panel.add(new JLabel("Calificación (0-100, opcional):"));
                    panel.add(txtCalif);

                    if (JOptionPane.showConfirmDialog(this, panel, "Modificar Inscripción",
                            JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                        BigDecimal calif = parseCalificacion(txtCalif.getText());
                        inscripcionDao.modificar(new Inscripcion(idAlum, idMat, calif));
                        cargarTabla();
                    }
                }
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresa valores numéricos válidos.", "Error de formato",
                    JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException | DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }// GEN-LAST:event_btnModificarActionPerformed

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnEliminarActionPerformed
        // TODO add your handling code here:
        int fila = tblDatos.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona una fila de la tabla primero.");
            return;
        }

        if (JOptionPane.showConfirmDialog(this, "¿Seguro que deseas eliminar este registro?", "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        String tabla = (String) cmbTabla.getSelectedItem();
        try {
            switch (tabla) {
                case "Alumno" -> {
                    Alumno a = new Alumno((int) tblDatos.getValueAt(fila, 0), "", null);
                    try {
                        alumnoDao.eliminar(a);
                    } catch (RegistrosRelacionadosException ex) {
                        int cascada = JOptionPane.showConfirmDialog(this, ex.getMessage() + "\nSe eliminarán "
                                + ex.getCantidad()
                                + " inscripción(es) relacionada(s).\nSi continúas, PERDERÁS esa información y no se podrá deshacer.\n¿Deseas continuar?",
                                "Registros relacionados", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                        if (cascada == JOptionPane.YES_OPTION)
                            alumnoDao.eliminarEnCascada(a);
                    }
                }
                case "Materia" -> {
                    Materia m = new Materia((int) tblDatos.getValueAt(fila, 0), "", 0);
                    try {
                        materiaDao.eliminar(m);
                    } catch (RegistrosRelacionadosException ex) {
                        int cascada = JOptionPane.showConfirmDialog(this, ex.getMessage() + "\nSe eliminarán "
                                + ex.getCantidad()
                                + " inscripción(es) relacionada(s).\nSi continúas, PERDERÁS esa información y no se podrá deshacer.\n¿Deseas continuar?",
                                "Registros relacionados", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                        if (cascada == JOptionPane.YES_OPTION)
                            materiaDao.eliminarEnCascada(m);
                    }
                }
                case "Inscripción" -> {
                    int idAlum = (int) tblDatos.getValueAt(fila, 0);
                    int idMat = (int) tblDatos.getValueAt(fila, 1);
                    inscripcionDao.eliminar(new Inscripcion(idAlum, idMat, null));
                }
            }
            cargarTabla();
        } catch (DaoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error al eliminar", JOptionPane.ERROR_MESSAGE);
        }
    }// GEN-LAST:event_btnEliminarActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnEliminar;
    private javax.swing.JButton btnInsertar;
    private javax.swing.JButton btnModificar;
    private javax.swing.JComboBox<String> cmbTabla;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable tblDatos;
    // End of variables declaration//GEN-END:variables
}
