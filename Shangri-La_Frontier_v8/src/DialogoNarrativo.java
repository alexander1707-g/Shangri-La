import javax.swing.*;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Ventanas modales estilizadas con estetica VRMMO / Shangri-La Frontier
 * para reemplazar los dialogos blancos planos de Swing.
 */
public class DialogoNarrativo extends JDialog {

    private static final Color FONDO_OSCURO = new Color(10, 14, 30);
    private static final Color FONDO_MEDIO = new Color(18, 26, 54);
    private static final Color PANEL_LECTURA = new Color(14, 20, 42);
    private static final Color DORADO = new Color(240, 208, 118);
    private static final Color CIAN_SISTEMA = new Color(56, 189, 248);
    private static final Color TEXTO_CLARO = new Color(236, 240, 250);

    private DialogoNarrativo(Window dueno, String etiquetaSistema, String titulo,
                             String contenido, String textoBoton) {
        super(dueno, titulo, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(820, 560);
        setLocationRelativeTo(dueno);
        setResizable(false);

        JPanel raiz = crearContenedorPrincipal();
        raiz.add(crearCabecera(etiquetaSistema, titulo), BorderLayout.NORTH);
        raiz.add(crearAreaLectura(contenido), BorderLayout.CENTER);
        raiz.add(crearPieBoton(textoBoton), BorderLayout.SOUTH);

        setContentPane(raiz);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }

    public static void mostrar(Window dueno, String etiquetaSistema, String titulo,
                               String contenido, String textoBoton) {
        DialogoNarrativo dlg = new DialogoNarrativo(dueno, etiquetaSistema, titulo, contenido, textoBoton);
        dlg.setVisible(true);
    }

    /**
     * Dialogo estilizado para elegir una recompensa/mejora tras completar un nivel.
     */
    public static Mejora elegirMejora(Window dueno, List<Mejora> opciones) {
        return elegirMejora(dueno, opciones, "Suministros del Capitán");
    }

    public static Mejora elegirMejora(Window dueno, List<Mejora> opciones, String subtitulo) {
        JDialog dlg = new JDialog(dueno, "Selección de Reliquia", ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        dlg.setSize(880, 540);
        dlg.setLocationRelativeTo(dueno);
        dlg.setResizable(false);

        final Mejora[] seleccionada = new Mejora[]{opciones.get(0)};

        JPanel raiz = crearContenedorPrincipal();
        raiz.add(crearCabecera("[ RECOMPENSA DE EXPEDICIÓN // ELIGE UNA RELIQUIA ]",
                subtitulo), BorderLayout.NORTH);

        JPanel tarjetas = new JPanel(new GridLayout(1, opciones.size(), 16, 0));
        tarjetas.setOpaque(false);
        tarjetas.setBorder(BorderFactory.createEmptyBorder(14, 4, 14, 4));

        for (Mejora m : opciones) {
            JPanel card = new JPanel(new BorderLayout(8, 12));
            card.setBackground(PANEL_LECTURA);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(240, 208, 118, 140), 1),
                    BorderFactory.createEmptyBorder(16, 16, 16, 16)
            ));

            JLabel lblNom = new JLabel("<html><center>" + m.getNombre() + "</center></html>", SwingConstants.CENTER);
            lblNom.setFont(new Font("Serif", Font.BOLD, 18));
            lblNom.setForeground(DORADO);

            JTextArea desc = new JTextArea(m.getDescripcion());
            desc.setEditable(false);
            desc.setLineWrap(true);
            desc.setWrapStyleWord(true);
            desc.setOpaque(false);
            desc.setForeground(TEXTO_CLARO);
            desc.setFont(new Font("SansSerif", Font.PLAIN, 14));

            JButton btn = crearBotonEstilizado("Seleccionar", new Color(29, 78, 216), new Color(37, 99, 235));
            btn.addActionListener(e -> {
                seleccionada[0] = m;
                dlg.dispose();
            });

            card.add(lblNom, BorderLayout.NORTH);
            card.add(desc, BorderLayout.CENTER);
            card.add(btn, BorderLayout.SOUTH);
            tarjetas.add(card);
        }

        raiz.add(tarjetas, BorderLayout.CENTER);
        dlg.setContentPane(raiz);
        dlg.setVisible(true);
        return seleccionada[0];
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
        panel.setBorder(BorderFactory.createEmptyBorder(26, 30, 24, 30));
        return panel;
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
        lblTitulo.setFont(new Font("Serif", Font.BOLD, 25));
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

    private JScrollPane crearAreaLectura(String contenido) {
        JTextPane pane = new JTextPane();
        pane.setEditable(false);
        pane.setBackground(PANEL_LECTURA);
        pane.setForeground(TEXTO_CLARO);
        pane.setFont(new Font("SansSerif", Font.PLAIN, 16));
        pane.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        pane.setText(contenido);

        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setLineSpacing(attrs, 0.34f);
        StyleConstants.setForeground(attrs, TEXTO_CLARO);
        StyleConstants.setFontFamily(attrs, "SansSerif");
        StyleConstants.setFontSize(attrs, 16);
        doc.setParagraphAttributes(0, doc.getLength(), attrs, false);
        pane.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(pane);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(56, 189, 248, 90), 1));
        scroll.getViewport().setBackground(PANEL_LECTURA);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel crearPieBoton(String textoBoton) {
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pie.setOpaque(false);

        JButton boton = crearBotonEstilizado(textoBoton, new Color(180, 125, 28), new Color(217, 155, 38));
        boton.setPreferredSize(new Dimension(240, 44));
        boton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(boton);

        pie.add(boton);
        return pie;
    }

    public static JButton crearBotonEstilizado(String texto, Color base, Color hover) {
        JButton boton = new JButton(texto);
        boton.setFont(new Font("SansSerif", Font.BOLD, 15));
        boton.setForeground(Color.WHITE);
        boton.setBackground(base);
        boton.setOpaque(true);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (boton.isEnabled()) {
                    boton.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (boton.isEnabled()) {
                    boton.setBackground(base);
                }
            }
        });
        return boton;
    }
}
