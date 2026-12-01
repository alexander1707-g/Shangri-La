import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * Paleta y componentes estilizados compartidos con estetica VRMMO / Shangri-La Frontier.
 * Evita botones y barras planas de Swing en todas las pantallas del juego.
 */
public final class EstilosUI {

    public static final Color FONDO_NOCHE = new Color(8, 12, 26);
    public static final Color FONDO_INDIGO = new Color(18, 26, 56);
    public static final Color FONDO_PANEL = new Color(14, 20, 42);
    public static final Color FONDO_TARJETA = new Color(20, 29, 60);

    public static final Color DORADO = new Color(245, 212, 118);
    public static final Color DORADO_OSCURO = new Color(168, 114, 24);
    public static final Color CIAN = new Color(56, 189, 248);
    public static final Color ESMERALDA = new Color(74, 222, 128);
    public static final Color CARMESI = new Color(248, 113, 113);
    public static final Color VIOLETA = new Color(192, 132, 252);

    public static final Color TEXTO_CLARO = new Color(236, 242, 252);
    public static final Color TEXTO_TENUE = new Color(148, 163, 184);
    public static final Color BARRA_FONDO = new Color(26, 34, 62);

    private static BufferedImage cachePortada;
    private static boolean portadaIntentada = false;

    private static final BasicStroke STROKE_BOTON_ACTIVO = new BasicStroke(1.6f);
    private static final BasicStroke STROKE_BOTON_INACTIVO = new BasicStroke(1.0f);
    private static final BasicStroke STROKE_ESQUINAS = new BasicStroke(2f);
    private static final Color COLOR_BRILLO_BOTON = new Color(255, 255, 255, 24);
    private static final Color COLOR_BORDE_DESHABILITADO = new Color(71, 85, 105, 110);
    private static final Color COLOR_DESHABILITADO_1 = new Color(32, 40, 64);
    private static final Color COLOR_DESHABILITADO_2 = new Color(24, 30, 50);

    private EstilosUI() {
    }

    /** Convierte una imagen a formato compatible/premultiplicado para blitting rapido en Java2D. */
    public static BufferedImage acelerarImagen(BufferedImage src) {
        if (src == null) {
            return null;
        }
        if (src.getType() == BufferedImage.TYPE_INT_ARGB_PRE) {
            return src;
        }
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }

    public static BufferedImage cargarPortada() {
        if (portadaIntentada) {
            return cachePortada;
        }
        portadaIntentada = true;
        try (InputStream is = EstilosUI.class.getResourceAsStream("/portada.png")) {
            if (is != null) {
                cachePortada = acelerarImagen(ImageIO.read(is));
                return cachePortada;
            }
        } catch (Exception ignored) {
        }
        String[] rutas = {"portada.png", "src/portada.png", "Shangri-La Frontier/src/portada.png"};
        for (String ruta : rutas) {
            File f = new File(ruta);
            if (f.exists()) {
                try {
                    cachePortada = acelerarImagen(ImageIO.read(f));
                    return cachePortada;
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    public static JButton crearBoton(String texto, Color base, Color hover, Color borde) {
        JButton boton = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                boolean activo = isEnabled();
                Color c1 = activo ? getBackground() : COLOR_DESHABILITADO_1;
                Color c2 = activo ? c1.darker() : COLOR_DESHABILITADO_2;

                g2.setPaint(new GradientPaint(0, 0, c1, 0, h, c2));
                g2.fillRoundRect(1, 1, w - 2, h - 2, 14, 14);

                if (activo) {
                    g2.setColor(COLOR_BRILLO_BOTON);
                    g2.fillRoundRect(2, 2, w - 4, Math.max(4, h / 2 - 2), 12, 12);
                }

                g2.setStroke(activo ? STROKE_BOTON_ACTIVO : STROKE_BOTON_INACTIVO);
                g2.setColor(activo ? borde : COLOR_BORDE_DESHABILITADO);
                g2.drawRoundRect(1, 1, w - 3, h - 3, 14, 14);
                g2.dispose();

                super.paintComponent(g);
            }
        };
        aplicarEstiloBoton(boton, base, hover);
        return boton;
    }

    /** Aplica pintura redondeada con gradiente a un JButton ya creado (ej. campos de clase). */
    public static void estilizarBotonExistente(JButton boton, Color base, Color hover, Color borde) {
        boton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = c.getWidth();
                int h = c.getHeight();
                boolean activo = c.isEnabled();
                Color c1 = activo ? c.getBackground() : new Color(32, 40, 64);
                Color c2 = activo ? c1.darker() : new Color(22, 28, 46);

                g2.setPaint(new GradientPaint(0, 0, c1, 0, h, c2));
                g2.fillRoundRect(1, 1, w - 2, h - 2, 12, 12);

                if (activo) {
                    g2.setColor(new Color(255, 255, 255, 22));
                    g2.fillRoundRect(2, 2, w - 4, Math.max(4, h / 2 - 2), 10, 10);
                }

                g2.setStroke(new BasicStroke(activo ? 1.6f : 1.0f));
                g2.setColor(activo ? borde : new Color(71, 85, 105, 100));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 12, 12);
                g2.dispose();
                super.paint(g, c);
            }
        });
        aplicarEstiloBoton(boton, base, hover);
    }

    private static void aplicarEstiloBoton(JButton boton, Color base, Color hover) {
        boton.setFont(new Font("SansSerif", Font.BOLD, 14));
        boton.setForeground(Color.WHITE);
        boton.setBackground(base);
        boton.setContentAreaFilled(false);
        boton.setOpaque(false);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        for (java.awt.event.MouseListener ml : boton.getMouseListeners()) {
            if (ml instanceof HoverListener) {
                boton.removeMouseListener(ml);
            }
        }
        boton.addMouseListener(new HoverListener(boton, base, hover));
    }

    private static final class HoverListener extends MouseAdapter {
        private final JButton boton;
        private final Color base;
        private final Color hover;

        HoverListener(JButton boton, Color base, Color hover) {
            this.boton = boton;
            this.base = base;
            this.hover = hover;
        }

        @Override
        public void mouseEntered(MouseEvent e) {
            if (boton.isEnabled()) {
                boton.setBackground(hover);
                boton.repaint();
            }
        }

        @Override
        public void mouseExited(MouseEvent e) {
            boton.setBackground(base);
            boton.repaint();
        }
    }

    public static void estilizarBarra(JProgressBar bar, Color fillStart, Color fillEnd) {
        bar.setBorderPainted(false);
        bar.setOpaque(false);
        bar.setStringPainted(true);
        bar.setUI(new BasicProgressBarUI() {
            @Override
            protected void paintDeterminate(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = c.getWidth();
                int h = c.getHeight();
                int arc = Math.min(14, h);

                g2.setColor(BARRA_FONDO);
                g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, arc, arc));

                double pct = bar.getPercentComplete();
                int fillW = (int) Math.round((w - 2) * pct);
                if (fillW > 2) {
                    Shape clipAnt = g2.getClip();
                    g2.clip(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, arc - 2, arc - 2));
                    g2.setPaint(new GradientPaint(0, 0, fillStart, fillW, 0, fillEnd));
                    g2.fillRect(1, 1, fillW, h - 2);
                    g2.setColor(new Color(255, 255, 255, 38));
                    g2.fillRect(1, 1, fillW, Math.max(2, (h - 2) / 2));
                    g2.setClip(clipAnt);
                }

                g2.setColor(new Color(96, 120, 175, 130));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1.5f, h - 1.5f, arc, arc));

                if (bar.isStringPainted() && bar.getString() != null) {
                    String txt = bar.getString();
                    g2.setFont(bar.getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = (w - fm.stringWidth(txt)) / 2;
                    int ty = (h + fm.getAscent() - fm.getDescent()) / 2;
                    g2.setColor(new Color(0, 0, 0, 170));
                    g2.drawString(txt, tx + 1, ty + 1);
                    g2.setColor(Color.WHITE);
                    g2.drawString(txt, tx, ty);
                }
                g2.dispose();
            }
        });
    }

    public static void estilizarScroll(JScrollPane scroll) {
        if (scroll.getVerticalScrollBar() != null) {
            scroll.getVerticalScrollBar().setUI(crearScrollUI());
            scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
            scroll.getVerticalScrollBar().setOpaque(false);
        }
        if (scroll.getHorizontalScrollBar() != null) {
            scroll.getHorizontalScrollBar().setUI(crearScrollUI());
            scroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
            scroll.getHorizontalScrollBar().setOpaque(false);
        }
    }

    private static BasicScrollBarUI crearScrollUI() {
        return new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = new Color(56, 189, 248, 120);
                this.trackColor = new Color(12, 18, 36);
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return botonVacio();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return botonVacio();
            }

            private JButton botonVacio() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                return b;
            }

            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(12, 18, 36));
                g2.fillRect(r.x, r.y, r.width, r.height);
                g2.dispose();
            }

            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !scrollbar.isEnabled()) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isThumbRollover() ? new Color(245, 212, 118, 185) : new Color(56, 189, 248, 120));
                g2.fillRoundRect(r.x + 2, r.y + 2, Math.max(4, r.width - 4), Math.max(4, r.height - 4), 8, 8);
                g2.dispose();
            }
        };
    }

    public static void dibujarEsquinasTacticas(Graphics2D g2, int w, int h, Color color, int m, int l) {
        g2.setColor(color);
        g2.setStroke(STROKE_ESQUINAS);
        g2.drawLine(m, m, m + l, m);
        g2.drawLine(m, m, m, m + l);
        g2.drawLine(w - m, m, w - m - l, m);
        g2.drawLine(w - m, m, w - m, m + l);
        g2.drawLine(m, h - m, m + l, h - m);
        g2.drawLine(m, h - m, m, h - m - l);
        g2.drawLine(w - m, h - m, w - m - l, h - m);
        g2.drawLine(w - m, h - m, w - m, h - m - l);
    }
}
