import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Ventana modal independiente donde se visualiza paso a paso
 * el algoritmo Heap Sort (con navegacion manual, pseudocodigo en vivo y formula
 * de prioridad) y se sincroniza el objetivo optimo en combate.
 */
public class VentanaOrdenamientoHeap extends JDialog {

    private static final Color FONDO = new Color(10, 14, 30);
    private static final Color PANEL_CODIGO = new Color(14, 20, 42);
    private static final Color DORADO = new Color(245, 208, 108);
    private static final Color CIAN = new Color(56, 189, 248);

    private final PanelVisualHeap panelVisual = new PanelVisualHeap();
    private final List<PasoOrdenamiento> pasos;
    private final List<Enemigo> resultadoOrdenado = new ArrayList<>();
    private final Consumer<List<Enemigo>> alActualizarPaso;
    private final boolean modoGuiado;

    private javax.swing.Timer timer;
    private int indicePaso = 0; // indice del ultimo paso mostrado (0..pasos.size()-1)
    private boolean pausado = false;
    private boolean completado = false;
    private boolean rapido = false;

    private final JLabel lblProgreso = new JLabel("Paso 0 / 0", SwingConstants.RIGHT);
    private final JList<String> listaCodigo = new JList<>(Monticulo.PSEUDOCODIGO_HEAP_SORT);
    private final JTextArea areaExplicacionLinea = new JTextArea();
    private final JButton btnAnterior = new JButton("◀ Paso");
    private final JButton btnSiguiente = new JButton("Siguiente paso ▶");
    private final JButton btnVelocidad = new JButton("⚡ 1x");
    private final JButton btnPausar = new JButton("⏸ Pausar");
    private final JButton btnInstantaneo = new JButton("⏩ Finalizar");
    private final JButton btnConfirmar = new JButton("✔ Aplicar al combate");

    private VentanaOrdenamientoHeap(Window dueno, List<Enemigo> enemigosActuales,
                                    Consumer<List<Enemigo>> alActualizarPaso, boolean modoGuiado) {
        super(dueno, "Ordenar por prioridad — Heap Sort", ModalityType.APPLICATION_MODAL);
        this.alActualizarPaso = alActualizarPaso;
        this.modoGuiado = modoGuiado;
        this.resultadoOrdenado.addAll(enemigosActuales);
        this.pasos = Monticulo.generarPasosHeapSort(enemigosActuales);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Rectangle limites = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setBounds(limites);
        setMinimumSize(new Dimension(1000, 680));
        setResizable(true);

        JPanel raiz = new JPanel(new BorderLayout(12, 12));
        raiz.setBackground(FONDO);
        raiz.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 120), 1),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)
        ));

        raiz.add(crearCabecera(), BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(12, 0));
        centro.setOpaque(false);
        centro.add(panelVisual, BorderLayout.CENTER);
        centro.add(crearPanelCodigo(), BorderLayout.EAST);
        raiz.add(centro, BorderLayout.CENTER);

        raiz.add(crearBarraControles(), BorderLayout.SOUTH);
        setContentPane(raiz);

        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cerrar");
        am.put("cerrar", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                cerrarYAplicar();
            }
        });
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "pasoSig");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "pasoSig");
        am.put("pasoSig", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (btnSiguiente.isEnabled()) {
                    irAPaso(indicePaso + 1, true);
                }
            }
        });
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "pasoAnt");
        am.put("pasoAnt", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (btnAnterior.isEnabled()) {
                    irAPaso(indicePaso - 1, true);
                }
            }
        });

        panelVisual.mostrarEstadoInicial(enemigosActuales);
        iniciarAnimacion();
    }

    /**
     * Abre la ventana modal de Heap Sort, ejecuta la animacion y devuelve
     * la lista final de enemigos ordenada de mayor a menor prioridad.
     */
    public static List<Enemigo> ordenarVisualmente(Window dueno, List<Enemigo> enemigosActuales,
                                                   Consumer<List<Enemigo>> alActualizarPaso) {
        return ordenarVisualmente(dueno, enemigosActuales, alActualizarPaso, false);
    }

    /**
     * Abre la ventana modal de Heap Sort. Si modoGuiado es true (primer ordenamiento),
     * inicia pausado en el paso 1 para que el jugador avance y lea cada paso con calma.
     */
    public static List<Enemigo> ordenarVisualmente(Window dueno, List<Enemigo> enemigosActuales,
                                                   Consumer<List<Enemigo>> alActualizarPaso,
                                                   boolean modoGuiado) {
        VentanaOrdenamientoHeap ventana = new VentanaOrdenamientoHeap(dueno, enemigosActuales, alActualizarPaso, modoGuiado);
        ventana.setVisible(true);
        return ventana.resultadoOrdenado;
    }

    private JPanel crearCabecera() {
        JPanel p = new JPanel(new BorderLayout(8, 6));
        p.setOpaque(false);

        JPanel izq = new JPanel(new GridLayout(modoGuiado ? 3 : 2, 1, 0, 3));
        izq.setOpaque(false);
        if (modoGuiado) {
            JLabel guia = new JLabel("📘 PRIMER ORDENAMIENTO — MODO GUIADO: pulsa «Siguiente paso ▶» (o Espacio / →) para ver cómo Heap Sort ordena paso a paso.");
            guia.setFont(new Font("SansSerif", Font.BOLD, 13));
            guia.setForeground(new Color(125, 211, 252));
            izq.add(guia);
        }
        JLabel titulo = new JLabel("Prioridad de amenazas — Heap Sort Paso a Paso");
        titulo.setFont(new Font("Serif", Font.BOLD, 24));
        titulo.setForeground(DORADO);
        JLabel sub = new JLabel("Peligro (P) = Daño × 8 + vida perdida   ·   El enemigo en la cima (★) recibe +25% de daño extra");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        sub.setForeground(new Color(203, 213, 225));
        izq.add(titulo);
        izq.add(sub);

        lblProgreso.setFont(new Font("Monospaced", Font.BOLD, 14));
        lblProgreso.setForeground(CIAN);
        lblProgreso.setText("Paso 0 / " + pasos.size());

        p.add(izq, BorderLayout.WEST);
        p.add(lblProgreso, BorderLayout.EAST);
        return p;
    }

    private JPanel crearPanelCodigo() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(PANEL_CODIGO);
        panel.setPreferredSize(new Dimension(340, 100));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 120), 1),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));

        JLabel tit = new JLabel("Algoritmo en ejecución");
        tit.setFont(new Font("SansSerif", Font.BOLD, 14));
        tit.setForeground(DORADO);

        listaCodigo.setFont(new Font("Monospaced", Font.PLAIN, 12));
        listaCodigo.setBackground(new Color(9, 13, 28));
        listaCodigo.setForeground(new Color(203, 213, 225));
        listaCodigo.setSelectionBackground(new Color(14, 116, 144));
        listaCodigo.setSelectionForeground(DORADO);
        listaCodigo.setFixedCellHeight(24);
        listaCodigo.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel c = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, false);
                String txt = String.valueOf(value);
                if (txt.trim().contains("//")) {
                    c.setForeground(isSelected ? DORADO : new Color(125, 211, 252));
                }
                c.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                return c;
            }
        });

        JPanel panelSimple = new JPanel(new BorderLayout(0, 6));
        panelSimple.setBackground(new Color(11, 17, 36));
        panelSimple.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 95)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        JLabel lblSimpleTit = new JLabel("💡 En palabras simples:");
        lblSimpleTit.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblSimpleTit.setForeground(CIAN);

        areaExplicacionLinea.setEditable(false);
        areaExplicacionLinea.setLineWrap(true);
        areaExplicacionLinea.setWrapStyleWord(true);
        areaExplicacionLinea.setOpaque(false);
        areaExplicacionLinea.setRows(4);
        areaExplicacionLinea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        areaExplicacionLinea.setForeground(new Color(236, 242, 252));
        areaExplicacionLinea.setText("Fase 1 arma una pirámide para subir al más peligroso; Fase 2 lo saca al final uno por uno.");

        JLabel resumen = new JLabel("<html><span style='color:#94a3b8'>1) Armar pirámide: O(n) · 2) Ordenar: O(n log n)</span></html>");
        resumen.setFont(new Font("Monospaced", Font.PLAIN, 11));

        panelSimple.add(lblSimpleTit, BorderLayout.NORTH);
        panelSimple.add(areaExplicacionLinea, BorderLayout.CENTER);
        panelSimple.add(resumen, BorderLayout.SOUTH);

        panel.add(tit, BorderLayout.NORTH);
        panel.add(new JScrollPane(listaCodigo), BorderLayout.CENTER);
        panel.add(panelSimple, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearBarraControles() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        barra.setOpaque(false);

        estilizarBoton(btnAnterior, new Color(36, 48, 82), 106);
        btnAnterior.addActionListener(e -> irAPaso(indicePaso - 1, true));

        Color fondoSig = modoGuiado ? new Color(14, 116, 144) : new Color(36, 48, 82);
        estilizarBoton(btnSiguiente, fondoSig, modoGuiado ? 172 : 148);
        btnSiguiente.addActionListener(e -> irAPaso(indicePaso + 1, true));

        estilizarBoton(btnVelocidad, new Color(36, 48, 82), 86);
        btnVelocidad.addActionListener(e -> alternarVelocidad());

        estilizarBoton(btnPausar, new Color(51, 65, 85), 146);
        btnPausar.addActionListener(e -> alternarPausa());

        estilizarBoton(btnInstantaneo, new Color(30, 64, 175), 146);
        btnInstantaneo.addActionListener(e -> completarAlInstante());

        estilizarBoton(btnConfirmar, new Color(21, 128, 61), 210);
        btnConfirmar.addActionListener(e -> cerrarYAplicar());

        barra.add(btnAnterior);
        barra.add(btnSiguiente);
        barra.add(btnVelocidad);
        barra.add(btnPausar);
        barra.add(btnInstantaneo);
        barra.add(btnConfirmar);
        return barra;
    }

    private void iniciarAnimacion() {
        if (pasos.isEmpty()) {
            completado = true;
            return;
        }
        timer = new javax.swing.Timer(360, e -> avanzarPaso());
        mostrarIndice(0);
        if (modoGuiado && pasos.size() > 1) {
            pausado = true;
            btnPausar.setText("▶ Auto-reproducir");
            getRootPane().setDefaultButton(btnSiguiente);
        } else {
            timer.start();
        }
    }

    private void avanzarPaso() {
        if (indicePaso + 1 >= pasos.size()) {
            marcarCompletado();
            return;
        }
        mostrarIndice(indicePaso + 1);
    }

    private void irAPaso(int objetivo, boolean pausar) {
        if (pasos.isEmpty()) {
            return;
        }
        if (pausar && timer != null && timer.isRunning()) {
            timer.stop();
        }
        if (pausar) {
            pausado = true;
            btnPausar.setText(modoGuiado ? "▶ Auto-reproducir" : "▶ Reanudar");
        }
        int clamped = Math.max(0, Math.min(pasos.size() - 1, objetivo));
        completado = (clamped == pasos.size() - 1);
        mostrarIndice(clamped);
        if (completado) {
            marcarCompletado();
        } else {
            btnPausar.setEnabled(true);
            btnVelocidad.setEnabled(true);
            btnInstantaneo.setEnabled(true);
        }
    }

    private void mostrarIndice(int idx) {
        this.indicePaso = idx;
        PasoOrdenamiento paso = pasos.get(idx);
        panelVisual.mostrarPaso(paso, idx + 1, pasos.size());
        lblProgreso.setText("Paso " + (idx + 1) + " / " + pasos.size());
        int linea = paso.getLineaCodigo();
        if (linea >= 0 && linea < listaCodigo.getModel().getSize()) {
            listaCodigo.setSelectedIndex(linea);
            listaCodigo.ensureIndexIsVisible(linea);
            if (linea < Monticulo.EXPLICACION_LINEA_HEAP_SORT.length) {
                areaExplicacionLinea.setText(Monticulo.EXPLICACION_LINEA_HEAP_SORT[linea]);
            }
        } else {
            listaCodigo.clearSelection();
        }

        btnAnterior.setEnabled(idx > 0);
        btnSiguiente.setEnabled(idx < pasos.size() - 1);

        resultadoOrdenado.clear();
        resultadoOrdenado.addAll(paso.comoLista());
        if (alActualizarPaso != null) {
            alActualizarPaso.accept(new ArrayList<>(resultadoOrdenado));
        }

        if (paso.getTipo() == PasoOrdenamiento.Tipo.COMPLETADO || idx >= pasos.size() - 1) {
            marcarCompletado();
        }
    }

    private void alternarVelocidad() {
        rapido = !rapido;
        btnVelocidad.setText(rapido ? "⚡ 2x" : "⚡ 1x");
        if (timer != null) {
            timer.setDelay(rapido ? 150 : 360);
        }
    }

    private void alternarPausa() {
        if (completado || timer == null) {
            return;
        }
        pausado = !pausado;
        if (pausado) {
            timer.stop();
            btnPausar.setText(modoGuiado ? "▶ Auto-reproducir" : "▶ Reanudar");
        } else {
            timer.start();
            btnPausar.setText("⏸ Pausar");
        }
    }

    private void completarAlInstante() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        if (!pasos.isEmpty()) {
            mostrarIndice(pasos.size() - 1);
        }
        marcarCompletado();
    }

    private void marcarCompletado() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        completado = true;
        btnVelocidad.setEnabled(false);
        btnPausar.setEnabled(false);
        btnInstantaneo.setEnabled(false);
        btnSiguiente.setEnabled(false);
        btnConfirmar.setBackground(new Color(180, 120, 24));
        getRootPane().setDefaultButton(btnConfirmar);
    }

    private void cerrarYAplicar() {
        if (!completado) {
            completarAlInstante();
        }
        dispose();
    }

    @Override
    public void dispose() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        super.dispose();
    }

    private static void estilizarBoton(JButton boton, Color fondo, int ancho) {
        Color hover = new Color(
                Math.min(255, fondo.getRed() + 26),
                Math.min(255, fondo.getGreen() + 26),
                Math.min(255, fondo.getBlue() + 26)
        );
        EstilosUI.estilizarBotonExistente(boton, fondo, hover, new Color(56, 189, 248, 150));
        boton.setFont(new Font("SansSerif", Font.BOLD, 13));
        boton.setPreferredSize(new Dimension(ancho, 42));
    }
}
