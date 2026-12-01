import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * Minijuego de esquiva: un marcador recorre una barra de un lado a otro.
 * El jugador debe pulsar ESPACIO (o el boton) cuando el marcador esta dentro
 * de la zona verde. Si falla, o se acaba el tiempo, recibe el golpe completo.
 */
public class DialogoEsquiva extends JDialog {

    /** Solo para pruebas automaticas: si no es null, el dialogo no se muestra y devuelve este valor. */
    public static Boolean resultadoForzado = null;

    private static final double VELOCIDAD = 2.1;       // recorridos de barra por segundo
    private static final int TIEMPO_LIMITE_MS = 2200;
    private static final double ANCHO_ZONA_BASE = 0.11;

    private final double anchoZona;
    private final double inicioZona;
    private double posicion = 0.0;
    private int direccion = 1;
    private boolean terminado = false;
    private boolean esquivo = false;
    private long inicio;
    private int ultimasDecimas = -1;
    private final Timer timer;
    private final JPanel barra;
    private final JLabel lblEstado = new JLabel(" ", SwingConstants.CENTER);

    private DialogoEsquiva(Window dueno, String atacante, int dano, double factorZona) {
        super(dueno, "¡ESQUIVA!", ModalityType.APPLICATION_MODAL);
        Random azar = new Random();
        anchoZona = Math.min(0.6, ANCHO_ZONA_BASE * factorZona);
        inicioZona = 0.25 + azar.nextDouble() * (0.75 - anchoZona - 0.25);

        setUndecorated(true);
        JPanel raiz = new JPanel(new BorderLayout(0, 10));
        raiz.setBackground(new Color(15, 18, 36));
        raiz.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(248, 113, 113), 3),
                BorderFactory.createEmptyBorder(18, 26, 18, 26)));

        JLabel titulo = new JLabel("⚠ ¡" + atacante.toUpperCase() + " LIBERA SU GOLPE CARGADO!", SwingConstants.CENTER);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 18));
        titulo.setForeground(new Color(248, 113, 113));

        JLabel ayuda = new JLabel("<html><center>Pulsa <b>ESPACIO</b> cuando el marcador esté en la zona <font color='#4ade80'>verde</font>.<br>"
                + "Si fallas recibirás <b>" + dano + "</b> de daño. Si esquivas, el enemigo queda <b>expuesto</b> (+50% daño).</center></html>",
                SwingConstants.CENTER);
        ayuda.setFont(new Font("SansSerif", Font.PLAIN, 13));
        ayuda.setForeground(new Color(226, 232, 240));

        JPanel arriba = new JPanel(new GridLayout(2, 1, 0, 6));
        arriba.setOpaque(false);
        arriba.add(titulo);
        arriba.add(ayuda);

        barra = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g.setColor(new Color(22, 30, 52));
                g.fill(new RoundRectangle2D.Double(0, 10, w, h - 20, 16, 16));
                int zx = (int) (inicioZona * w);
                int zw = (int) (anchoZona * w);
                g.setPaint(new GradientPaint(zx, 10, new Color(34, 197, 94),
                        zx + zw, h - 10, new Color(74, 222, 128)));
                g.fillRoundRect(zx, 10, zw, h - 20, 10, 10);
                g.setColor(new Color(187, 247, 208, 190));
                g.drawRoundRect(zx, 10, zw, h - 20, 10, 10);
                g.setColor(new Color(100, 116, 139));
                g.draw(new RoundRectangle2D.Double(0, 10, w - 1, h - 21, 16, 16));
                int x = (int) (posicion * w);
                g.setColor(new Color(251, 191, 36, 95));
                g.fillRoundRect(x - 6, 0, 12, h, 8, 8);
                g.setColor(new Color(251, 191, 36));
                g.fillRoundRect(x - 3, 2, 6, h - 4, 4, 4);
                g.dispose();
            }
        };
        barra.setPreferredSize(new Dimension(520, 56));
        barra.setOpaque(false);

        lblEstado.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblEstado.setForeground(Color.WHITE);

        JButton boton = EstilosUI.crearBoton("⚡ ESQUIVAR  [ESPACIO]",
                new Color(168, 114, 24), new Color(208, 145, 36), EstilosUI.DORADO);
        boton.setFont(new Font("SansSerif", Font.BOLD, 15));
        boton.setPreferredSize(new Dimension(240, 42));
        boton.setFocusable(false);
        boton.addActionListener(e -> intentar());

        JPanel abajo = new JPanel(new GridLayout(2, 1, 0, 8));
        abajo.setOpaque(false);
        abajo.add(lblEstado);
        abajo.add(boton);

        raiz.add(arriba, BorderLayout.NORTH);
        raiz.add(barra, BorderLayout.CENTER);
        raiz.add(abajo, BorderLayout.SOUTH);
        setContentPane(raiz);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                    intentar();
                }
            }
        });
        // Tambien captura el espacio aunque el foco este en otro componente
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "esquivar");
        raiz.getActionMap().put("esquivar", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                intentar();
            }
        });

        pack();
        setLocationRelativeTo(dueno);

        inicio = System.currentTimeMillis();
        timer = new Timer(16, e -> avanzar());
    }

    private void avanzar() {
        if (terminado) {
            return;
        }
        posicion += direccion * VELOCIDAD * 0.016;
        if (posicion >= 1.0) {
            posicion = 1.0;
            direccion = -1;
        } else if (posicion <= 0.0) {
            posicion = 0.0;
            direccion = 1;
        }
        long restante = TIEMPO_LIMITE_MS - (System.currentTimeMillis() - inicio);
        if (restante <= 0) {
            terminar(false, "¡Demasiado tarde!");
            return;
        }
        int decimas = (int) (restante / 100);
        if (decimas != ultimasDecimas) {
            ultimasDecimas = decimas;
            lblEstado.setText("Tiempo: " + (decimas / 10) + "." + (decimas % 10) + " s");
        }
        barra.repaint();
    }

    private void intentar() {
        if (terminado) {
            return;
        }
        boolean dentro = posicion >= inicioZona && posicion <= inicioZona + anchoZona;
        terminar(dentro, dentro ? "¡ESQUIVA PERFECTA!" : "¡Fallaste el momento!");
    }

    private void terminar(boolean exito, String texto) {
        terminado = true;
        esquivo = exito;
        timer.stop();
        lblEstado.setText(texto);
        lblEstado.setForeground(exito ? new Color(74, 222, 128) : new Color(248, 113, 113));
        barra.repaint();
        Timer cierre = new Timer(700, e -> dispose());
        cierre.setRepeats(false);
        cierre.start();
    }

    /** Muestra el minijuego (modal) y devuelve true si el jugador esquivo. */
    public static boolean mostrar(Window dueno, String atacante, int dano, double factorZona) {
        if (resultadoForzado != null) {
            return resultadoForzado;
        }
        DialogoEsquiva d = new DialogoEsquiva(dueno, atacante, dano, factorZona);
        d.timer.start();
        SwingUtilities.invokeLater(d::requestFocusInWindow);
        d.setVisible(true);
        return d.esquivo;
    }
}
