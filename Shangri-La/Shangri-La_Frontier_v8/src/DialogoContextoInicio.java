import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.prefs.Preferences;

/**
 * Pantalla de bienvenida mostrada al iniciar el juego por primera vez.
 * Explica de manera simple el contexto del juego (basado en Shangri-La Frontier)
 * y su tema principal: el algoritmo Heap Sort.
 */
public class DialogoContextoInicio extends JDialog {

    private static final String PREF_OCULTAR_INTRO = "ocultar_contexto_inicio";

    private static final Color FONDO = EstilosUI.FONDO_NOCHE;
    private static final Color PANEL = EstilosUI.FONDO_PANEL;
    private static final Color TARJETA = EstilosUI.FONDO_TARJETA;
    private static final Color DORADO = EstilosUI.DORADO;
    private static final Color CIAN = EstilosUI.CIAN;
    private static final Color ESMERALDA = EstilosUI.ESMERALDA;
    private static final Color TEXTO = EstilosUI.TEXTO_CLARO;

    private boolean abrirAcademiaAlCerrar = false;

    private DialogoContextoInicio(Frame dueno) {
        super(dueno, "Bienvenido — El Último Sello de Valen", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(980, 680);
        setMinimumSize(new Dimension(880, 600));
        setLocationRelativeTo(dueno);
        setResizable(true);

        JPanel raiz = new JPanel(new BorderLayout(16, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, FONDO, getWidth(), getHeight(), EstilosUI.FONDO_INDIGO));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(56, 189, 248, 85));
                g2.drawRect(10, 10, getWidth() - 21, getHeight() - 21);
                EstilosUI.dibujarEsquinasTacticas(g2, getWidth(), getHeight(), new Color(245, 212, 118, 175), 10, 20);
                g2.dispose();
            }
        };
        raiz.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));

        raiz.add(crearCabecera(), BorderLayout.NORTH);
        raiz.add(crearCuerpo(), BorderLayout.CENTER);
        raiz.add(crearPie(), BorderLayout.SOUTH);

        setContentPane(raiz);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    /**
     * Muestra la introduccion al iniciar el juego si el usuario no marco
     * la opcion de ocultarla automaticamente.
     */
    public static void mostrarSiCorresponde(MenuPrincipal menu) {
        Preferences prefs = Preferences.userNodeForPackage(MenuPrincipal.class);
        if (prefs.getBoolean(PREF_OCULTAR_INTRO, false)) {
            return;
        }
        mostrar(menu);
    }

    /** Muestra siempre el contexto inicial (por ejemplo desde el boton del menu). */
    public static void mostrar(MenuPrincipal menu) {
        DialogoContextoInicio dlg = new DialogoContextoInicio(menu);
        dlg.setVisible(true);
        if (dlg.abrirAcademiaAlCerrar && menu != null) {
            AcademiaHeapSort.mostrar(menu);
        }
    }

    private JPanel crearCabecera() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);

        JLabel badge = new JLabel("[ CONTEXTO DEL JUEGO // BASADO EN SHANGRI-LA FRONTIER · HEAP SORT ]");
        badge.setFont(new Font("Monospaced", Font.BOLD, 12));
        badge.setForeground(CIAN);

        JLabel titulo = new JLabel("El Último Sello de Valen — Tu aventura con Heap Sort");
        titulo.setFont(new Font("Serif", Font.BOLD, 26));
        titulo.setForeground(DORADO);

        JLabel sub = new JLabel("Antes de empezar, conoce de qué trata este juego y cómo funciona su algoritmo principal.");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 14));
        sub.setForeground(new Color(203, 213, 225));

        JPanel textos = new JPanel(new GridLayout(3, 1, 0, 3));
        textos.setOpaque(false);
        textos.add(badge);
        textos.add(titulo);
        textos.add(sub);

        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearCuerpo() {
        JPanel cuerpo = new JPanel(new BorderLayout(16, 0));
        cuerpo.setOpaque(false);

        cuerpo.add(crearPanelPortadaMini(), BorderLayout.WEST);

        JPanel tarjetas = new JPanel();
        tarjetas.setOpaque(false);
        tarjetas.setLayout(new BoxLayout(tarjetas, BoxLayout.Y_AXIS));

        tarjetas.add(crearTarjeta(
                "1. ¿De qué trata este juego? (Basado en el anime Shangri-La Frontier)",
                DORADO,
                "Es un juego táctico por turnos inspirado en el anime Shangri-La Frontier.\n"
                        + "Juegas una precuela como un Cazador de Reliquias que desciende por el Castillo de Valen "
                        + "para sellar el Corazón de Éter y enfrentar a guardianes inspirados en la serie, incluido Wethermon."
        ));
        tarjetas.add(Box.createVerticalStrut(12));

        tarjetas.add(crearTarjeta(
                "2. Tema principal: el algoritmo Heap Sort",
                CIAN,
                "El corazón de todo el juego es el algoritmo Heap Sort (Ordenamiento por Montículos).\n"
                        + "Lo usarás todo el tiempo: en combate para encontrar al enemigo más peligroso (★) y ganar +25% de daño, "
                        + "para ver en qué orden atacan los enemigos, y en minijuegos para descansar, abrir cofres y debilitar jefes."
        ));
        tarjetas.add(Box.createVerticalStrut(12));

        tarjetas.add(crearTarjeta(
                "3. ¿En qué consiste Heap Sort? (Explicación simple)",
                ESMERALDA,
                "Imagina una pirámide (Montículo Máximo) donde el más peligroso o el número más grande SIEMPRE va en la cima. "
                        + "Cada elemento puede tener máximo 2 debajo, y el de arriba siempre es mayor que los dos de abajo.\n\n"
                        + "• Paso 1 — Armar la pirámide: Acomoda los elementos desde abajo hacia arriba para que el mayor suba a la cima.\n"
                        + "• Paso 2 — Sacar al de la cima uno por uno: Toma al mayor de la cima, apártalo como 'ya ordenado', "
                        + "sube al último a la cima y bájalo ('húndelo') hasta su lugar para que suba el siguiente mayor.\n\n"
                        + "💡 En tu primer combate, al pulsar «Ordenar por prioridad», verás todo este algoritmo explicado paso a paso."
        ));

        JScrollPane scroll = new JScrollPane(tarjetas);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        EstilosUI.estilizarScroll(scroll);

        cuerpo.add(scroll, BorderLayout.CENTER);
        return cuerpo;
    }

    private JPanel crearPanelPortadaMini() {
        BufferedImage portada = EstilosUI.cargarPortada();

        JPanel lateral = new JPanel(new BorderLayout(0, 10));
        lateral.setOpaque(false);
        lateral.setPreferredSize(new Dimension(245, 100));

        JPanel marco = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int w = getWidth();
                int h = getHeight();

                g2.setPaint(new GradientPaint(0, 0, PANEL, 0, h, new Color(22, 32, 66)));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);

                if (portada != null) {
                    Shape clipAnt = g2.getClip();
                    g2.setClip(new RoundRectangle2D.Float(3, 3, w - 7, h - 7, 14, 14));
                    double esc = Math.max((double) w / portada.getWidth(), (double) h / portada.getHeight());
                    int dw = (int) (portada.getWidth() * esc);
                    int dh = (int) (portada.getHeight() * esc);
                    g2.drawImage(portada, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                    g2.setPaint(new GradientPaint(0, h * 0.52f, new Color(10, 14, 30, 35),
                            0, h, new Color(10, 14, 30, 235)));
                    g2.fillRect(0, 0, w, h);
                    g2.setClip(clipAnt);
                }

                // Mini esquema visual de piramide Heap en la parte inferior
                g2.setColor(new Color(10, 15, 34, 215));
                g2.fillRoundRect(10, h - 122, w - 20, 112, 12, 12);
                g2.setColor(new Color(56, 189, 248, 120));
                g2.drawRoundRect(10, h - 122, w - 20, 112, 12, 12);

                int cx = w / 2;
                int yTop = h - 92;
                int yBot = h - 42;
                g2.setStroke(new BasicStroke(1.8f));
                g2.setColor(new Color(148, 163, 184));
                g2.drawLine(cx, yTop, cx - 50, yBot);
                g2.drawLine(cx, yTop, cx + 50, yBot);

                dibujarMiniNodo(g2, cx, yTop, "★ 95", DORADO, new Color(120, 86, 14));
                dibujarMiniNodo(g2, cx - 50, yBot, "72", CIAN, new Color(14, 74, 110));
                dibujarMiniNodo(g2, cx + 50, yBot, "64", CIAN, new Color(14, 74, 110));

                g2.setFont(new Font("Monospaced", Font.BOLD, 11));
                g2.setColor(DORADO);
                String pie = "Cima = mayor peligro";
                g2.drawString(pie, cx - g2.getFontMetrics().stringWidth(pie) / 2, h - 16);

                g2.setStroke(new BasicStroke(1.8f));
                g2.setColor(new Color(245, 212, 118, 180));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 16, 16);
                g2.dispose();
            }

            private void dibujarMiniNodo(Graphics2D g2, int x, int y, String txt, Color borde, Color fondo) {
                g2.setColor(fondo);
                g2.fillOval(x - 22, y - 16, 44, 32);
                g2.setColor(borde);
                g2.drawOval(x - 22, y - 16, 44, 32);
                g2.setFont(new Font("Monospaced", Font.BOLD, 12));
                g2.setColor(Color.WHITE);
                g2.drawString(txt, x - g2.getFontMetrics().stringWidth(txt) / 2, y + 5);
            }
        };
        marco.setOpaque(false);
        lateral.add(marco, BorderLayout.CENTER);
        return lateral;
    }

    private JPanel crearTarjeta(String titulo, Color acento, String cuerpo) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(TARJETA);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 150), 1),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTit = new JLabel(titulo);
        lblTit.setFont(new Font("Serif", Font.BOLD, 18));
        lblTit.setForeground(acento);

        JTextArea area = new JTextArea(cuerpo);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setFont(new Font("SansSerif", Font.PLAIN, 14));
        area.setForeground(TEXTO);

        card.add(lblTit, BorderLayout.NORTH);
        card.add(area, BorderLayout.CENTER);
        return card;
    }

    private JPanel crearPie() {
        JPanel pie = new JPanel(new BorderLayout(12, 0));
        pie.setOpaque(false);

        Preferences prefs = Preferences.userNodeForPackage(MenuPrincipal.class);
        JCheckBox chkNoMostrar = new JCheckBox("No mostrar automáticamente al iniciar",
                prefs.getBoolean(PREF_OCULTAR_INTRO, false));
        chkNoMostrar.setOpaque(false);
        chkNoMostrar.setForeground(EstilosUI.TEXTO_TENUE);
        chkNoMostrar.setFont(new Font("SansSerif", Font.PLAIN, 13));
        chkNoMostrar.addActionListener(e -> prefs.putBoolean(PREF_OCULTAR_INTRO, chkNoMostrar.isSelected()));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botones.setOpaque(false);

        JButton btnAcademia = EstilosUI.crearBoton("📘 Academia Heap Sort", new Color(24, 42, 86),
                new Color(38, 64, 124), CIAN);
        btnAcademia.setPreferredSize(new Dimension(210, 42));
        btnAcademia.addActionListener(e -> {
            abrirAcademiaAlCerrar = true;
            dispose();
        });

        JButton btnContinuar = EstilosUI.crearBoton("⚔ Entrar al juego ▸", new Color(168, 114, 24),
                new Color(208, 145, 36), DORADO);
        btnContinuar.setPreferredSize(new Dimension(210, 42));
        btnContinuar.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(btnContinuar);

        botones.add(btnAcademia);
        botones.add(btnContinuar);

        pie.add(chkNoMostrar, BorderLayout.WEST);
        pie.add(botones, BorderLayout.EAST);
        return pie;
    }
}
