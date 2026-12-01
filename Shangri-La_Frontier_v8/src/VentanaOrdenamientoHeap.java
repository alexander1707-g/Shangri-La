import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Ventana modal independiente donde se visualiza paso a paso
 * el algoritmo Heap Sort y se actualiza la lista de enemigos del combate.
 */
public class VentanaOrdenamientoHeap extends JDialog {

    private static final Color FONDO = new Color(10, 14, 30);
    private static final Color DORADO = new Color(245, 208, 108);
    private static final Color CIAN = new Color(56, 189, 248);

    private final PanelVisualHeap panelVisual = new PanelVisualHeap();
    private final List<PasoOrdenamiento> pasos;
    private final List<Enemigo> resultadoOrdenado = new ArrayList<>();
    private final Consumer<List<Enemigo>> alActualizarPaso;

    private javax.swing.Timer timer;
    private int indicePaso = 0;
    private boolean pausado = false;
    private boolean completado = false;

    private final JButton btnPausar = new JButton("⏸ Pausar");
    private final JButton btnInstantaneo = new JButton("⏩ Instantáneo");
    private final JButton btnConfirmar = new JButton("✔ Volver al combate");

    private VentanaOrdenamientoHeap(Window dueno, List<Enemigo> enemigosActuales,
                                    Consumer<List<Enemigo>> alActualizarPaso) {
        super(dueno, "Ordenar por prioridad", ModalityType.APPLICATION_MODAL);
        this.alActualizarPaso = alActualizarPaso;
        this.resultadoOrdenado.addAll(enemigosActuales);
        this.pasos = Monticulo.generarPasosHeapSort(enemigosActuales);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1080, 730);
        setLocationRelativeTo(dueno);
        setResizable(true);

        JPanel raiz = new JPanel(new BorderLayout(12, 12));
        raiz.setBackground(FONDO);
        raiz.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 120), 1),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)
        ));

        raiz.add(crearCabecera(), BorderLayout.NORTH);
        raiz.add(panelVisual, BorderLayout.CENTER);
        raiz.add(crearBarraControles(), BorderLayout.SOUTH);
        setContentPane(raiz);

        getRootPane().registerKeyboardAction(
                e -> cerrarYAplicar(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        panelVisual.mostrarEstadoInicial(enemigosActuales);
        iniciarAnimacion();
    }

    /**
     * Abre la ventana modal de Heap Sort, ejecuta la animacion y devuelve
     * la lista final de enemigos ordenada de mayor a menor prioridad.
     */
    public static List<Enemigo> ordenarVisualmente(Window dueno, List<Enemigo> enemigosActuales,
                                                   Consumer<List<Enemigo>> alActualizarPaso) {
        VentanaOrdenamientoHeap ventana = new VentanaOrdenamientoHeap(dueno, enemigosActuales, alActualizarPaso);
        ventana.setVisible(true);
        return ventana.resultadoOrdenado;
    }

    private JPanel crearCabecera() {
        JPanel p = new JPanel(new BorderLayout(8, 4));
        p.setOpaque(false);

        JLabel titulo = new JLabel("Prioridad de amenazas");
        titulo.setFont(new Font("Serif", Font.BOLD, 24));
        titulo.setForeground(DORADO);

        p.add(titulo, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearBarraControles() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        barra.setOpaque(false);

        estilizarBoton(btnPausar, new Color(51, 65, 85), 140);
        btnPausar.addActionListener(e -> alternarPausa());

        estilizarBoton(btnInstantaneo, new Color(30, 64, 175), 170);
        btnInstantaneo.addActionListener(e -> completarAlInstante());

        estilizarBoton(btnConfirmar, new Color(21, 128, 61), 210);
        btnConfirmar.addActionListener(e -> cerrarYAplicar());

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
        avanzarPaso();
        timer = new javax.swing.Timer(300, e -> avanzarPaso());
        timer.start();
    }

    private void avanzarPaso() {
        if (indicePaso >= pasos.size()) {
            marcarCompletado();
            return;
        }

        PasoOrdenamiento paso = pasos.get(indicePaso);
        panelVisual.mostrarPaso(paso, indicePaso + 1, pasos.size());

        resultadoOrdenado.clear();
        resultadoOrdenado.addAll(paso.comoLista());
        if (alActualizarPaso != null) {
            alActualizarPaso.accept(new ArrayList<>(resultadoOrdenado));
        }

        indicePaso++;
        if (paso.getTipo() == PasoOrdenamiento.Tipo.COMPLETADO || indicePaso >= pasos.size()) {
            marcarCompletado();
        }
    }

    private void alternarPausa() {
        if (completado || timer == null) {
            return;
        }
        pausado = !pausado;
        if (pausado) {
            timer.stop();
            btnPausar.setText("▶ Reanudar");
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
            PasoOrdenamiento ultimo = pasos.get(pasos.size() - 1);
            panelVisual.mostrarPaso(ultimo, pasos.size(), pasos.size());
            resultadoOrdenado.clear();
            resultadoOrdenado.addAll(ultimo.comoLista());
            if (alActualizarPaso != null) {
                alActualizarPaso.accept(new ArrayList<>(resultadoOrdenado));
            }
        }
        marcarCompletado();
    }

    private void marcarCompletado() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        completado = true;
        btnPausar.setEnabled(false);
        btnInstantaneo.setEnabled(false);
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
        boton.setFont(new Font("SansSerif", Font.BOLD, 14));
        boton.setForeground(Color.WHITE);
        boton.setBackground(fondo);
        boton.setOpaque(true);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setPreferredSize(new Dimension(ancho, 42));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
}
