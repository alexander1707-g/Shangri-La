import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Panel de historia, seleccion de reliquias y confirmaciones con estetica VRMMO
 * inspirada en Shangri-La Frontier.
 */
public class DialogoNarrativo extends JDialog {

    private static final Color FONDO_OSCURO = EstilosUI.FONDO_NOCHE;
    private static final Color FONDO_MEDIO = EstilosUI.FONDO_INDIGO;
    private static final Color PANEL_LECTURA = new Color(11, 16, 36, 235);
    private static final Color DORADO = EstilosUI.DORADO;
    private static final Color CIAN_SISTEMA = EstilosUI.CIAN;
    private static final Color TEXTO_CLARO = EstilosUI.TEXTO_CLARO;

    private static final String[] PALABRAS_DORADAS = {
            "Corazón de Éter", "Sello de Valen", "Códice del Montículo", "Gran Arquitecto",
            "Wethermon", "Abeja Reina Imperial", "Escorpión Gigante", "Conejo Vorpal de Élite",
            "Eclipse Carmesí", "Guardia de Éter", "Tajo Vorpal", "Torbellino de Éter",
            "Ataque Básico", "ESPACIO", "DEBILITADO", "FURIOSO", "EXPUESTO"
    };

    private static final String[] PALABRAS_CIAN = {
            "Heap Sort", "montículo máximo", "montículo", "raíz", "O(n log n)", "O(log n)",
            "O(n)", "O(1)", "Éter", "HP", "+50%", "-25%", "-10%", "+10%", "+15%"
    };

    private final boolean conVoz;
    private final Timer timerAmbiente;
    private double faseAnim = 0.0;
    private BufferedImage fondoCache;
    private int fondoCacheW = -1;
    private int fondoCacheH = -1;

    private JButton btnVozToggle;
    private JButton btnRepetir;
    private JButton btnSaltar;
    private JPanel panelOndas;
    private JPanel tarjetaArte;
    private boolean animarTarjeta = false;

    private DialogoNarrativo(Window dueno, String etiquetaSistema, String titulo,
                             String contenido, String textoBoton, boolean conVoz) {
        super(dueno, titulo, ModalityType.APPLICATION_MODAL);
        this.conVoz = conVoz;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(980, 640);
        setMinimumSize(new Dimension(860, 560));
        setLocationRelativeTo(dueno);
        setResizable(true);

        JPanel raiz = crearContenedorPrincipalAnimado();
        raiz.add(crearCabeceraHistoria(etiquetaSistema, titulo), BorderLayout.NORTH);
        raiz.add(crearCuerpoCentral(etiquetaSistema, titulo, contenido), BorderLayout.CENTER);
        raiz.add(crearPieBoton(textoBoton), BorderLayout.SOUTH);

        setContentPane(raiz);

        timerAmbiente = new Timer(60, e -> {
            boolean hablando = Narrador.estaHablando() && conVoz;
            if (!hablando && !animarTarjeta) {
                return;
            }
            faseAnim += 0.20;
            if (hablando && panelOndas != null) {
                panelOndas.repaint();
            }
            if (animarTarjeta && tarjetaArte != null) {
                tarjetaArte.repaint();
            }
        });
        timerAmbiente.start();

        Narrador.setAlCambiarEstado(this::actualizarEstadoVozUI);

        if (this.conVoz && Narrador.estaActivada()) {
            Narrador.hablar(titulo + ". " + contenido);
        }
        actualizarEstadoVozUI();

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    public static void mostrar(Window dueno, String etiquetaSistema, String titulo,
                               String contenido, String textoBoton) {
        new DialogoNarrativo(dueno, etiquetaSistema, titulo, contenido, textoBoton, true).setVisible(true);
    }

    /** Igual que mostrar(), pero sin narracion (guia, creditos). */
    public static void mostrarSinVoz(Window dueno, String etiquetaSistema, String titulo,
                                     String contenido, String textoBoton) {
        new DialogoNarrativo(dueno, etiquetaSistema, titulo, contenido, textoBoton, false).setVisible(true);
    }

    /** Confirmacion modal estilizada (reemplaza JOptionPane blanco). */
    public static boolean confirmar(Window dueno, String titulo, String mensaje,
                                    String textoSi, String textoNo) {
        JDialog dlg = new JDialog(dueno, titulo, ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        dlg.setSize(490, 260);
        dlg.setLocationRelativeTo(dueno);
        dlg.setResizable(false);

        final boolean[] aceptado = new boolean[]{false};

        JPanel raiz = crearContenedorPrincipal();
        raiz.setBorder(BorderFactory.createEmptyBorder(22, 26, 20, 26));
        raiz.add(crearCabecera("[ SISTEMA // CONFIRMACIÓN ]", titulo), BorderLayout.NORTH);

        JLabel lbl = new JLabel("<html><div style='text-align:center;line-height:1.4;'>"
                + mensaje.replace("\n", "<br>") + "</div></html>", SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 15));
        lbl.setForeground(TEXTO_CLARO);
        raiz.add(lbl, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        botones.setOpaque(false);

        JButton btnNo = EstilosUI.crearBoton(textoNo, new Color(45, 58, 92), new Color(62, 78, 118),
                new Color(100, 116, 139));
        btnNo.setPreferredSize(new Dimension(140, 40));
        btnNo.addActionListener(e -> dlg.dispose());

        JButton btnSi = EstilosUI.crearBoton(textoSi, new Color(165, 36, 48), new Color(200, 48, 62),
                EstilosUI.CARMESI);
        btnSi.setPreferredSize(new Dimension(140, 40));
        btnSi.addActionListener(e -> {
            aceptado[0] = true;
            dlg.dispose();
        });

        botones.add(btnNo);
        botones.add(btnSi);
        raiz.add(botones, BorderLayout.SOUTH);

        dlg.getRootPane().registerKeyboardAction(
                e -> dlg.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        dlg.setContentPane(raiz);
        dlg.setVisible(true);
        return aceptado[0];
    }

    @Override
    public void dispose() {
        if (timerAmbiente != null && timerAmbiente.isRunning()) {
            timerAmbiente.stop();
        }
        Narrador.setAlCambiarEstado(null);
        if (conVoz) {
            Narrador.detener();
        }
        super.dispose();
    }

    // ---------- Seleccion de reliquia ----------

    public static Mejora elegirMejora(Window dueno, List<Mejora> opciones) {
        return elegirMejora(dueno, opciones, "Suministros del Capitán");
    }

    public static Mejora elegirMejora(Window dueno, List<Mejora> opciones, String subtitulo) {
        JDialog dlg = new JDialog(dueno, "Selección de Reliquia", ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        dlg.setSize(960, 580);
        dlg.setLocationRelativeTo(dueno);
        dlg.setResizable(false);

        final Mejora[] seleccionada = new Mejora[]{opciones.get(0)};

        JPanel raiz = crearContenedorPrincipal();
        raiz.add(crearCabecera("[ RECOMPENSA DE EXPEDICIÓN // ELIGE UNA RELIQUIA ]", subtitulo), BorderLayout.NORTH);

        JPanel tarjetas = new JPanel(new GridLayout(1, opciones.size(), 18, 0));
        tarjetas.setOpaque(false);
        tarjetas.setBorder(BorderFactory.createEmptyBorder(14, 4, 10, 4));

        for (Mejora m : opciones) {
            tarjetas.add(crearTarjetaReliquia(m, () -> {
                seleccionada[0] = m;
                dlg.dispose();
            }));
        }

        JLabel nota = new JLabel("Haz clic en una tarjeta o en su botón para equipar la reliquia.", SwingConstants.CENTER);
        nota.setFont(new Font("SansSerif", Font.ITALIC, 13));
        nota.setForeground(EstilosUI.TEXTO_TENUE);

        raiz.add(tarjetas, BorderLayout.CENTER);
        raiz.add(nota, BorderLayout.SOUTH);
        dlg.setContentPane(raiz);
        dlg.setVisible(true);
        return seleccionada[0];
    }

    private static JPanel crearTarjetaReliquia(Mejora m, Runnable alElegir) {
        final boolean[] hover = new boolean[]{false};
        Color acento = colorAcentoReliquia(m);

        JPanel card = new JPanel(new BorderLayout(8, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                Color top = hover[0] ? new Color(26, 38, 78) : new Color(15, 22, 46);
                Color bot = hover[0] ? new Color(16, 24, 52) : new Color(10, 15, 34);
                g2.setPaint(new GradientPaint(0, 0, top, 0, h, bot));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);

                g2.setPaint(new GradientPaint(0, 0, new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), hover[0] ? 55 : 26),
                        0, 90, new Color(0, 0, 0, 0)));
                g2.fillRoundRect(1, 1, w - 3, 90, 16, 16);

                g2.setStroke(new BasicStroke(hover[0] ? 2.4f : 1.4f));
                g2.setColor(hover[0] ? DORADO : new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 145));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        // Icono procedural + Nombre + Pill de efecto
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));

        JPanel icono = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 38));
                g2.fillOval(cx - 28, cy - 28, 56, 56);
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(acento);
                g2.drawOval(cx - 28, cy - 28, 56, 56);
                dibujarIconoReliquia(g2, m, cx, cy, acento);
                g2.dispose();
            }
        };
        icono.setOpaque(false);
        icono.setPreferredSize(new Dimension(70, 64));
        icono.setMaximumSize(new Dimension(70, 64));
        icono.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblNom = new JLabel("<html><center>" + m.getNombre() + "</center></html>", SwingConstants.CENTER);
        lblNom.setFont(new Font("Serif", Font.BOLD, 19));
        lblNom.setForeground(DORADO);
        lblNom.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel pill = new JLabel(etiquetaBonoReliquia(m), SwingConstants.CENTER);
        pill.setOpaque(true);
        pill.setBackground(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 45));
        pill.setForeground(acento.brighter());
        pill.setFont(new Font("Monospaced", Font.BOLD, 12));
        pill.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 150), 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        pill.setAlignmentX(Component.CENTER_ALIGNMENT);

        cabecera.add(icono);
        cabecera.add(Box.createVerticalStrut(10));
        cabecera.add(lblNom);
        cabecera.add(Box.createVerticalStrut(8));
        cabecera.add(pill);

        JTextArea desc = new JTextArea(m.getDescripcion());
        desc.setEditable(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setOpaque(false);
        desc.setForeground(TEXTO_CLARO);
        desc.setFont(new Font("SansSerif", Font.PLAIN, 14));
        desc.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        desc.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JButton btn = EstilosUI.crearBoton("Equipar Reliquia ▸", new Color(168, 114, 24),
                new Color(205, 142, 34), DORADO);
        btn.setPreferredSize(new Dimension(180, 42));
        btn.addActionListener(e -> alElegir.run());

        MouseAdapter hoverAdapter = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover[0] = true;
                card.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), card);
                if (!card.contains(p)) {
                    hover[0] = false;
                    card.repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                alElegir.run();
            }
        };
        card.addMouseListener(hoverAdapter);
        desc.addMouseListener(hoverAdapter);

        card.add(cabecera, BorderLayout.NORTH);
        card.add(desc, BorderLayout.CENTER);
        card.add(btn, BorderLayout.SOUTH);
        return card;
    }

    private static Color colorAcentoReliquia(Mejora m) {
        switch (m) {
            case FILO_REFORZADO:
            case AGUIJON_DORADO:
            case SAL_DE_MAREA:
                return new Color(251, 146, 60);
            case VENDAS_Y_ELIXIR:
            case CAPARAZON_DORADO:
            case ANTIDOTO_DORADO:
                return EstilosUI.ESMERALDA;
            case CHISPA_ALQUIMICA:
            case PERLA_DE_ALIENTO:
            case BARRERA_DE_CRISTAL:
                return CIAN_SISTEMA;
            default:
                return DORADO;
        }
    }

    private static String etiquetaBonoReliquia(Mejora m) {
        switch (m) {
            case FILO_REFORZADO: return "+6 DAÑO BASE";
            case VENDAS_Y_ELIXIR: return "+60 HP MÁX · CURACIÓN";
            case CHISPA_ALQUIMICA: return "+25 ÉTER · +5 REGEN";
            case RAFAGA_CINETICA: return "AGILIDAD TÁCTICA";
            case BARRERA_DE_CRISTAL: return "DEFENSA DE ÉTER";
            case RELOJ_FRACTURADO: return "CONTROL TEMPORAL";
            case ANTIDOTO_DORADO: return "-50% DAÑO VENENO";
            case AGUIJON_DORADO: return "+5 DAÑO BASE";
            case CAPARAZON_DORADO: return "+50 HP MÁX · +80 HP";
            case FAROL_DEL_GUARDIAN: return "+50% ZONA DE ESQUIVA";
            case SAL_DE_MAREA: return "+7 DAÑO BASE";
            case PERLA_DE_ALIENTO: return "+35 ÉTER · +8 REGEN";
            default: return "RELIQUIA";
        }
    }

    private static void dibujarIconoReliquia(Graphics2D g2, Mejora m, int cx, int cy, Color c) {
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(c.brighter());
        switch (m) {
            case FILO_REFORZADO:
            case AGUIJON_DORADO:
            case SAL_DE_MAREA:
                g2.drawLine(cx - 10, cy + 10, cx + 11, cy - 11);
                g2.drawLine(cx - 8, cy + 2, cx - 2, cy + 8);
                g2.fillOval(cx + 8, cy - 13, 5, 5);
                break;
            case VENDAS_Y_ELIXIR:
            case ANTIDOTO_DORADO:
                g2.drawRoundRect(cx - 8, cy - 4, 16, 16, 6, 6);
                g2.drawLine(cx - 4, cy - 10, cx + 4, cy - 10);
                g2.drawLine(cx, cy - 10, cx, cy - 4);
                g2.drawLine(cx - 4, cy + 4, cx + 4, cy + 4);
                g2.drawLine(cx, cy, cx, cy + 8);
                break;
            case CAPARAZON_DORADO:
            case BARRERA_DE_CRISTAL:
                g2.drawPolygon(new int[]{cx, cx + 11, cx + 8, cx, cx - 8, cx - 11},
                        new int[]{cy - 12, cy - 6, cy + 6, cy + 13, cy + 6, cy - 6}, 6);
                break;
            case FAROL_DEL_GUARDIAN:
                g2.drawRect(cx - 6, cy - 6, 12, 14);
                g2.drawArc(cx - 5, cy - 12, 10, 8, 0, 180);
                g2.setColor(DORADO);
                g2.fillOval(cx - 3, cy - 2, 6, 6);
                break;
            default:
                g2.drawOval(cx - 10, cy - 10, 20, 20);
                g2.fillOval(cx - 4, cy - 4, 8, 8);
                break;
        }
    }

    // ---------- Construccion visual del panel de historia ----------

    private JPanel crearContenedorPrincipalAnimado() {
        JPanel panel = new JPanel(new BorderLayout(16, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }
                if (fondoCache == null || fondoCacheW != w || fondoCacheH != h) {
                    fondoCache = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
                    fondoCacheW = w;
                    fondoCacheH = h;
                    Graphics2D g2 = fondoCache.createGraphics();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setPaint(new GradientPaint(0, 0, FONDO_OSCURO, w, h, FONDO_MEDIO));
                    g2.fillRect(0, 0, w, h);

                    g2.setPaint(new RadialGradientPaint(w * 0.25f, h * 0.35f, Math.max(w, h) * 0.55f,
                            new float[]{0f, 1f},
                            new Color[]{new Color(56, 189, 248, 22), new Color(8, 12, 26, 0)}));
                    g2.fillRect(0, 0, w, h);

                    g2.setColor(new Color(56, 189, 248, 85));
                    g2.drawRect(7, 7, w - 15, h - 15);
                    g2.setColor(new Color(240, 208, 118, 125));
                    g2.drawRect(11, 11, w - 23, h - 23);
                    EstilosUI.dibujarEsquinasTacticas(g2, w, h, new Color(245, 212, 118, 175), 16, 20);
                    g2.dispose();
                }
                g.drawImage(fondoCache, 0, 0, null);
            }
        };
        panel.setBorder(BorderFactory.createEmptyBorder(24, 28, 22, 28));
        return panel;
    }

    private static JPanel crearContenedorPrincipal() {
        JPanel panel = new JPanel(new BorderLayout(12, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, FONDO_OSCURO, getWidth(), getHeight(), FONDO_MEDIO));
                g2.fillRect(0, 0, getWidth(), getHeight());

                g2.setColor(new Color(56, 189, 248, 90));
                g2.drawRect(6, 6, getWidth() - 13, getHeight() - 13);
                g2.setColor(new Color(240, 208, 118, 130));
                g2.drawRect(10, 10, getWidth() - 21, getHeight() - 21);
                g2.dispose();
            }
        };
        panel.setBorder(BorderFactory.createEmptyBorder(24, 28, 22, 28));
        return panel;
    }

    private JPanel crearCabeceraHistoria(String etiquetaSistema, String titulo) {
        JPanel cabecera = new JPanel(new BorderLayout(12, 6));
        cabecera.setOpaque(false);

        JPanel izquierda = new JPanel();
        izquierda.setOpaque(false);
        izquierda.setLayout(new BoxLayout(izquierda, BoxLayout.Y_AXIS));

        JLabel tag = new JLabel(etiquetaSistema);
        tag.setFont(new Font("Monospaced", Font.BOLD, 12));
        tag.setForeground(CIAN_SISTEMA);
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font("Serif", Font.BOLD, 27));
        lblTitulo.setForeground(DORADO);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        izquierda.add(tag);
        izquierda.add(Box.createVerticalStrut(4));
        izquierda.add(lblTitulo);

        cabecera.add(izquierda, BorderLayout.CENTER);

        if (conVoz) {
            btnVozToggle = EstilosUI.crearBoton("", new Color(22, 34, 68), new Color(34, 52, 98),
                    new Color(56, 189, 248, 160));
            btnVozToggle.setFont(new Font("SansSerif", Font.BOLD, 12));
            btnVozToggle.setPreferredSize(new Dimension(168, 36));
            btnVozToggle.addActionListener(e -> {
                boolean nuevo = !Narrador.estaActivada();
                Narrador.setActivada(nuevo);
                if (nuevo) {
                    Narrador.repetir();
                }
                actualizarEstadoVozUI();
            });
            JPanel wrapToggle = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
            wrapToggle.setOpaque(false);
            wrapToggle.add(btnVozToggle);
            cabecera.add(wrapToggle, BorderLayout.EAST);
        }

        JPanel separador = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int mid = w / 2;
                g2.setPaint(new GradientPaint(0, 2, new Color(245, 212, 118, 25),
                        mid, 2, new Color(245, 212, 118, 190)));
                g2.drawLine(0, 4, mid - 12, 4);
                g2.setPaint(new GradientPaint(mid, 2, new Color(245, 212, 118, 190),
                        w, 2, new Color(56, 189, 248, 30)));
                g2.drawLine(mid + 12, 4, w, 4);
                g2.setColor(DORADO);
                g2.fillPolygon(new int[]{mid, mid + 6, mid, mid - 6}, new int[]{0, 4, 8, 4}, 4);
                g2.dispose();
            }
        };
        separador.setOpaque(false);
        separador.setPreferredSize(new Dimension(100, 10));
        cabecera.add(separador, BorderLayout.SOUTH);
        return cabecera;
    }

    private static JPanel crearCabecera(String etiquetaSistema, String titulo) {
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));

        JLabel tag = new JLabel(etiquetaSistema);
        tag.setFont(new Font("Monospaced", Font.BOLD, 12));
        tag.setForeground(CIAN_SISTEMA);
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font("Serif", Font.BOLD, 24));
        lblTitulo.setForeground(DORADO);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(240, 208, 118, 110));
        sep.setBackground(new Color(56, 189, 248, 60));

        cabecera.add(tag);
        cabecera.add(Box.createVerticalStrut(4));
        cabecera.add(lblTitulo);
        cabecera.add(Box.createVerticalStrut(10));
        cabecera.add(sep);
        return cabecera;
    }

    private JPanel crearCuerpoCentral(String etiquetaSistema, String titulo, String contenido) {
        JPanel cuerpo = new JPanel(new BorderLayout(16, 0));
        cuerpo.setOpaque(false);

        JPanel panelIzquierdo = crearPanelEscena(etiquetaSistema, titulo);
        JScrollPane areaLectura = crearAreaLectura(contenido);

        cuerpo.add(panelIzquierdo, BorderLayout.WEST);
        cuerpo.add(areaLectura, BorderLayout.CENTER);
        return cuerpo;
    }

    private JPanel crearPanelEscena(String etiquetaSistema, String titulo) {
        String claveEscena = normalizarTexto(etiquetaSistema + " " + titulo);
        Color acentoEscena = colorPorEscena(claveEscena);
        String subEscena = subtituloPorEscena(claveEscena);
        BufferedImage spriteEscena = spritePorEscena(claveEscena);
        boolean usarPortada = (claveEscena.contains("prologo") || claveEscena.contains("eclipse")
                || claveEscena.contains("ultimo sello") || claveEscena.contains("final"))
                && EstilosUI.cargarPortada() != null;
        this.animarTarjeta = !usarPortada;

        JPanel lateral = new JPanel(new BorderLayout(0, 10));
        lateral.setOpaque(false);
        lateral.setPreferredSize(new Dimension(256, 100));

        tarjetaArte = new JPanel(new BorderLayout()) {
            private BufferedImage arteCache;
            private int cacheW = -1;
            private int cacheH = -1;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }
                if (arteCache == null || cacheW != w || cacheH != h) {
                    arteCache = construirCacheTarjeta(w, h, usarPortada, acentoEscena, subEscena);
                    cacheW = w;
                    cacheH = h;
                }
                g.drawImage(arteCache, 0, 0, null);

                if (!usarPortada) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    dibujarFondoEscena(g2, w, h, claveEscena, acentoEscena);
                    if (spriteEscena != null) {
                        int maxSz = Math.min(w - 40, h - 85);
                        int flot = (int) Math.round(Math.sin(faseAnim * 0.65) * 4);
                        int sx = (w - maxSz) / 2;
                        int sy = (h - maxSz) / 2 - 12 + flot;
                        g2.setColor(new Color(0, 0, 0, 110));
                        g2.fillOval(w / 2 - 48, sy + maxSz - 10, 96, 16);
                        g2.drawImage(spriteEscena, sx, sy, maxSz, maxSz, null);
                    }
                    g2.dispose();
                }
            }

            private BufferedImage construirCacheTarjeta(int w, int h, boolean portada, Color acento, String sub) {
                BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g2 = img.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                g2.setPaint(new GradientPaint(0, 0, new Color(13, 19, 40), 0, h, new Color(22, 30, 62)));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);

                if (portada) {
                    BufferedImage port = EstilosUI.cargarPortada();
                    Shape clipAnt = g2.getClip();
                    g2.setClip(new RoundRectangle2D.Float(3, 3, w - 7, h - 7, 14, 14));
                    double esc = Math.max((double) w / port.getWidth(), (double) h / port.getHeight());
                    int dw = (int) (port.getWidth() * esc);
                    int dh = (int) (port.getHeight() * esc);
                    g2.drawImage(port, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                    g2.setPaint(new GradientPaint(0, h * 0.45f, new Color(10, 14, 30, 30),
                            0, h, new Color(10, 14, 30, 225)));
                    g2.fillRect(0, 0, w, h);
                    g2.setClip(clipAnt);
                } else {
                    g2.setPaint(new RadialGradientPaint(w * 0.5f, h * 0.42f, w * 0.65f,
                            new float[]{0f, 1f},
                            new Color[]{new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 52),
                                    new Color(10, 14, 30, 0)}));
                    g2.fillRect(0, 0, w, h);
                }

                g2.setColor(new Color(8, 12, 26, 205));
                g2.fillRoundRect(8, h - 48, w - 16, 40, 10, 10);
                g2.setColor(acento);
                g2.setFont(new Font("Monospaced", Font.BOLD, 11));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(sub, (w - fm.stringWidth(sub)) / 2, h - 24);

                g2.setStroke(new BasicStroke(1.6f));
                g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 165));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 16, 16);
                g2.dispose();
                return img;
            }
        };
        tarjetaArte.setOpaque(false);

        lateral.add(tarjetaArte, BorderLayout.CENTER);

        // Indicador animado de voz / onda sonora
        panelOndas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                g2.setColor(new Color(12, 18, 38, 220));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
                g2.setColor(new Color(56, 189, 248, 95));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);

                boolean hablando = Narrador.estaHablando() && conVoz;
                String textoEstado = !conVoz ? "REGISTRO ESCRITO"
                        : (!Narrador.estaActivada() ? "VOZ SILENCIADA"
                        : (hablando ? "NARRADOR ACTIVO" : "NARRACIÓN LISTA"));

                g2.setFont(new Font("Monospaced", Font.BOLD, 11));
                g2.setColor(hablando ? DORADO : EstilosUI.TEXTO_TENUE);
                g2.drawString(textoEstado, 12, 20);

                // Barras de ecualizador
                int barras = 16;
                int bx0 = 12;
                int bw = 6;
                int gap = 7;
                int baseY = h - 10;
                for (int i = 0; i < barras; i++) {
                    int bh = hablando
                            ? (int) (5 + 14 * (0.5 + 0.5 * Math.sin(faseAnim * 1.9 + i * 0.75)))
                            : 3;
                    g2.setColor(hablando ? (i % 2 == 0 ? DORADO : CIAN_SISTEMA) : new Color(71, 85, 105));
                    g2.fillRoundRect(bx0 + i * (bw + gap), baseY - bh, bw, bh, 3, 3);
                }
                g2.dispose();
            }
        };
        panelOndas.setOpaque(false);
        panelOndas.setPreferredSize(new Dimension(256, 54));
        lateral.add(panelOndas, BorderLayout.SOUTH);

        return lateral;
    }

    private void dibujarFondoEscena(Graphics2D g2, int w, int h, String clave, Color acento) {
        // Anillo runico decorativo
        int cx = w / 2;
        int cy = h / 2 - 14;
        int r = Math.min(w, h) / 2 - 26;
        g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{6, 6}, (float) (faseAnim * 6)));
        g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 105));
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);

        if (clave.contains("hoguera") || clave.contains("descanso")) {
            // Chispas calidas de hoguera
            g2.setColor(new Color(251, 146, 60, 130));
            for (int i = 0; i < 6; i++) {
                int fx = cx - 40 + (i * 17) % 80;
                int fy = cy + 35 - (int) ((faseAnim * 18 + i * 25) % 80);
                g2.fillOval(fx, fy, 4, 4);
            }
        } else if (clave.contains("muelles") || clave.contains("barca") || clave.contains("marea")) {
            // Luna sobre agua oscura
            g2.setColor(new Color(226, 232, 240, 140));
            g2.fillOval(w - 58, 22, 28, 28);
            g2.setColor(new Color(56, 189, 248, 55));
            g2.fillRect(10, h - 92, w - 20, 44);
        }
    }

    private static Color colorPorEscena(String clave) {
        if (clave.contains("derrota") || clave.contains("alerta") || clave.contains("jefe")) {
            return EstilosUI.CARMESI;
        }
        if (clave.contains("hoguera") || clave.contains("campamento") || clave.contains("descanso")) {
            return new Color(251, 146, 60);
        }
        if (clave.contains("nivel 3") || clave.contains("jardin") || clave.contains("escorpion")) {
            return new Color(250, 204, 21);
        }
        if (clave.contains("nivel 4") || clave.contains("muelles") || clave.contains("barca")) {
            return CIAN_SISTEMA;
        }
        if (clave.contains("nivel 5") || clave.contains("tumba") || clave.contains("puerta") || clave.contains("wethermon")) {
            return EstilosUI.VIOLETA;
        }
        if (clave.contains("victoria") || clave.contains("reliquia") || clave.contains("botin")) {
            return EstilosUI.ESMERALDA;
        }
        return DORADO;
    }

    private static String subtituloPorEscena(String clave) {
        if (clave.contains("prologo") || clave.contains("eclipse")) return "ACTO 0 // PRÓLOGO";
        if (clave.contains("final") || clave.contains("ultimo sello")) return "EPÍLOGO // EL SELLO";
        if (clave.contains("victoria")) return "ZONA DESPEJADA";
        if (clave.contains("derrota")) return "SEÑAL PERDIDA";
        if (clave.contains("reliquia")) return "RELIQUIA EQUIPADA";
        if (clave.contains("puerta")) return "SELLO DE RUNAS";
        if (clave.contains("nivel 1") || clave.contains("patios")) return "ACTO I // PATIOS DE VALEN";
        if (clave.contains("interludio i") || clave.contains("hoguera")) return "REFUGIO // HOGUERA";
        if (clave.contains("nivel 2") || clave.contains("talleres") || clave.contains("abeja")) return "ACTO II // TALLERES";
        if (clave.contains("interludio ii") || clave.contains("espejo") || clave.contains("cofre")) return "OBSERVATORIO // COFRE";
        if (clave.contains("nivel 3") || clave.contains("jardin") || clave.contains("escorpion")) return "ACTO III // JARDÍN";
        if (clave.contains("interludio iii") || clave.contains("diario") || clave.contains("tunel")) return "TÚNEL // DIARIO";
        if (clave.contains("nivel 4") || clave.contains("muelles")) return "ACTO IV // MUELLES";
        if (clave.contains("interludio iv") || clave.contains("barca")) return "MUELLE // BARCA";
        if (clave.contains("nivel 5") || clave.contains("wethermon") || clave.contains("tumba")) return "ACTO V // LA TUMBA";
        if (clave.contains("guia")) return "CÓDICE DEL CAZADOR";
        return "CRÓNICA DE VALEN";
    }

    private static BufferedImage spritePorEscena(String clave) {
        if (clave.contains("abeja") || clave.contains("talleres")) {
            return GestorSprites.obtenerSpriteEnemigo(new Enemigo("Abeja Reina Imperial", 1, 1), EstadoSprite.QUIETO);
        }
        if (clave.contains("escorpion") || clave.contains("jardin")) {
            return GestorSprites.obtenerSpriteEnemigo(new Enemigo("Escorpión Gigante Dorado de Cristal", 1, 1), EstadoSprite.QUIETO);
        }
        if (clave.contains("muelles") || clave.contains("marea") || clave.contains("nivel 4")) {
            return GestorSprites.obtenerSpriteEnemigo(new Enemigo("Pescador Podrido", 1, 1), EstadoSprite.QUIETO);
        }
        if (clave.contains("wethermon") || clave.contains("nivel 5") || clave.contains("tumba")) {
            return GestorSprites.obtenerSpriteEnemigo(new Enemigo("Wethermon, el Guardián de la Tumba", 1, 1), EstadoSprite.QUIETO);
        }
        if (clave.contains("patios") || clave.contains("nivel 1")) {
            return GestorSprites.obtenerSpriteEnemigo(new Enemigo("Conejo Vorpal de Élite", 1, 1), EstadoSprite.QUIETO);
        }
        if (clave.contains("victoria")) {
            return GestorSprites.obtenerSpriteJugador(EstadoSprite.ATACANDO);
        }
        if (clave.contains("derrota")) {
            return GestorSprites.obtenerSpriteJugador(EstadoSprite.MUERTO);
        }
        return GestorSprites.obtenerSpriteJugador(EstadoSprite.QUIETO);
    }

    private static String normalizarTexto(String texto) {
        return Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
    }

    private JScrollPane crearAreaLectura(String contenido) {
        JTextPane pane = new JTextPane();
        pane.setEditable(false);
        pane.setBackground(PANEL_LECTURA);
        pane.setForeground(TEXTO_CLARO);
        pane.setFont(new Font("SansSerif", Font.PLAIN, 16));
        pane.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet base = new SimpleAttributeSet();
        StyleConstants.setLineSpacing(base, 0.36f);
        StyleConstants.setForeground(base, TEXTO_CLARO);
        StyleConstants.setFontFamily(base, "SansSerif");
        StyleConstants.setFontSize(base, 16);

        try {
            doc.insertString(0, contenido, base);
            doc.setParagraphAttributes(0, doc.getLength(), base, false);
            resaltarCitas(doc, contenido);
            resaltarTerminos(doc, contenido, PALABRAS_DORADAS, DORADO);
            resaltarTerminos(doc, contenido, PALABRAS_CIAN, CIAN_SISTEMA);
        } catch (BadLocationException ignored) {
            pane.setText(contenido);
        }
        pane.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(pane);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 105), 1),
                BorderFactory.createLineBorder(new Color(10, 14, 30), 2)
        ));
        scroll.getViewport().setBackground(PANEL_LECTURA);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        EstilosUI.estilizarScroll(scroll);
        return scroll;
    }

    private static void resaltarCitas(StyledDocument doc, String texto) {
        SimpleAttributeSet cita = new SimpleAttributeSet();
        StyleConstants.setForeground(cita, new Color(253, 230, 138));
        StyleConstants.setItalic(cita, true);
        StyleConstants.setBold(cita, true);

        int idx = 0;
        while (idx < texto.length()) {
            int ini = texto.indexOf('"', idx);
            if (ini < 0) {
                break;
            }
            int fin = texto.indexOf('"', ini + 1);
            if (fin < 0) {
                break;
            }
            doc.setCharacterAttributes(ini, fin - ini + 1, cita, false);
            idx = fin + 1;
        }
    }

    private static void resaltarTerminos(StyledDocument doc, String texto, String[] terminos, Color color) {
        SimpleAttributeSet estilo = new SimpleAttributeSet();
        StyleConstants.setForeground(estilo, color);
        StyleConstants.setBold(estilo, true);

        for (String t : terminos) {
            int pos = 0;
            while ((pos = texto.indexOf(t, pos)) >= 0) {
                doc.setCharacterAttributes(pos, t.length(), estilo, false);
                pos += t.length();
            }
        }
    }

    private JPanel crearPieBoton(String textoBoton) {
        JPanel pie = new JPanel(new BorderLayout(12, 0));
        pie.setOpaque(false);

        if (conVoz) {
            JPanel controlesVoz = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            controlesVoz.setOpaque(false);

            btnRepetir = EstilosUI.crearBoton("↺ Repetir voz", new Color(28, 42, 78),
                    new Color(42, 62, 112), new Color(56, 189, 248, 160));
            btnRepetir.setPreferredSize(new Dimension(160, 44));
            btnRepetir.addActionListener(e -> {
                if (!Narrador.estaActivada()) {
                    Narrador.setActivada(true);
                }
                Narrador.repetir();
                actualizarEstadoVozUI();
            });

            btnSaltar = EstilosUI.crearBoton("⏭ Detener voz", new Color(45, 58, 82),
                    new Color(65, 80, 110), new Color(148, 163, 184, 150));
            btnSaltar.setPreferredSize(new Dimension(170, 44));
            btnSaltar.addActionListener(e -> {
                Narrador.detener();
                actualizarEstadoVozUI();
            });

            controlesVoz.add(btnRepetir);
            controlesVoz.add(btnSaltar);
            pie.add(controlesVoz, BorderLayout.WEST);
        }

        JButton boton = EstilosUI.crearBoton(textoBoton, new Color(175, 118, 24),
                new Color(214, 148, 36), DORADO);
        boton.setFont(new Font("SansSerif", Font.BOLD, 15));
        boton.setPreferredSize(new Dimension(260, 44));
        boton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(boton);

        pie.add(boton, BorderLayout.EAST);
        return pie;
    }

    private void actualizarEstadoVozUI() {
        if (!conVoz) {
            return;
        }
        boolean activa = Narrador.estaActivada();
        boolean hablando = Narrador.estaHablando();
        if (btnVozToggle != null) {
            btnVozToggle.setText(activa ? "🔊 Voz: ACTIVADA" : "🔇 Voz: SILENCIADA");
            btnVozToggle.setForeground(activa ? Color.WHITE : EstilosUI.TEXTO_TENUE);
        }
        if (btnSaltar != null) {
            btnSaltar.setEnabled(hablando);
        }
        if (btnRepetir != null) {
            btnRepetir.setEnabled(true);
        }
        if (panelOndas != null) {
            panelOndas.repaint();
        }
    }

    public static JButton crearBotonEstilizado(String texto, Color base, Color hover) {
        return EstilosUI.crearBoton(texto, base, hover, DORADO);
    }
}
