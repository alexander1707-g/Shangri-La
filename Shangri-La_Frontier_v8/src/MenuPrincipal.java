import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.List;

/**
 * EL ÚLTIMO SELLO DE VALEN (precuela)
 * Menu principal a pantalla completa con estetica inspirada en Shangri-La Frontier.
 */
public class MenuPrincipal extends JFrame {

    private static final String TITULO = "EL ÚLTIMO SELLO DE VALEN";

    private static final Color FONDO_NOCHE = new Color(8, 12, 26);
    private static final Color FONDO_INDIGO = new Color(22, 30, 64);
    private static final Color COLOR_TITULO = new Color(245, 212, 118);
    private static final Color COLOR_CIAN = new Color(56, 189, 248);
    private static final Color COLOR_BOTON = new Color(24, 35, 72, 230);
    private static final Color COLOR_BOTON_HOVER = new Color(37, 56, 112, 248);

    private final BufferedImage imagenPortada;

    public MenuPrincipal() {
        setTitle(TITULO + " — Precuela · Shangri-La Frontier Edition");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        Rectangle limitesPantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setBounds(limitesPantalla);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setResizable(true);

        this.imagenPortada = cargarPortada();

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                salir();
            }
        });

        setContentPane(crearPanelFondo());
    }

    private BufferedImage cargarPortada() {
        try {
            InputStream is = MenuPrincipal.class.getResourceAsStream("/portada.png");
            if (is != null) {
                return ImageIO.read(is);
            }
            String[] rutas = {"portada.png", "src/portada.png", "Shangri-La Frontier/src/portada.png"};
            for (String ruta : rutas) {
                File f = new File(ruta);
                if (f.exists()) {
                    return ImageIO.read(f);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // ---------- Construccion de la interfaz ----------

    private JPanel crearPanelFondo() {
        JPanel espaciadorPortada = new JPanel();
        espaciadorPortada.setOpaque(false);

        JPanel fondo = new JPanel(new BorderLayout(36, 16)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

                int w = getWidth();
                int h = getHeight();

                // Degradado base profundo
                g2.setPaint(new GradientPaint(0, 0, FONDO_NOCHE, w, h, FONDO_INDIGO));
                g2.fillRect(0, 0, w, h);

                if (imagenPortada != null) {
                    // 1. Fondo ambiental expandido y oscurecido con la portada
                    double scaleCover = Math.max((double) w / imagenPortada.getWidth(),
                            (double) h / imagenPortada.getHeight());
                    int bgW = (int) (imagenPortada.getWidth() * scaleCover);
                    int bgH = (int) (imagenPortada.getHeight() * scaleCover);
                    int bgX = (w - bgW) / 2;
                    int bgY = (h - bgH) / 2;

                    Composite originalComp = g2.getComposite();
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.24f));
                    g2.drawImage(imagenPortada, bgX, bgY, bgW, bgH, null);
                    g2.setComposite(originalComp);

                    // Degradado lateral oscuro para legibilidad total de botones
                    g2.setPaint(new GradientPaint(0, 0, new Color(8, 12, 26, 110),
                            w * 0.65f, 0, new Color(8, 12, 26, 238)));
                    g2.fillRect(0, 0, w, h);

                    // 2. Tarjeta principal con la portada completa nitida a la izquierda
                    int cardH = Math.max(360, h - 96);
                    int cardW = (int) (cardH * ((double) imagenPortada.getWidth() / imagenPortada.getHeight()));
                    int cardX = 48;
                    int cardY = (h - cardH) / 2;

                    g2.setColor(new Color(56, 189, 248, 50));
                    g2.fillRoundRect(cardX - 7, cardY - 7, cardW + 14, cardH + 14, 24, 24);

                    g2.drawImage(imagenPortada, cardX, cardY, cardW, cardH, null);

                    g2.setStroke(new BasicStroke(2.4f));
                    g2.setColor(new Color(245, 212, 118, 200));
                    g2.drawRoundRect(cardX, cardY, cardW, cardH, 18, 18);
                }

                // Marco exterior sutil estilo sistema VRMMO
                g2.setStroke(new BasicStroke(1.4f));
                g2.setColor(new Color(56, 189, 248, 85));
                g2.drawRect(14, 14, w - 29, h - 29);

                g2.dispose();
            }
        };
        fondo.setBorder(BorderFactory.createEmptyBorder(44, 48, 38, 64));

        // Ajustar dinamicamente el ancho reservado a la portada segun la altura de pantalla
        fondo.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int h = Math.max(500, fondo.getHeight());
                int cardH = Math.max(360, h - 96);
                double ratio = imagenPortada != null
                        ? ((double) imagenPortada.getWidth() / imagenPortada.getHeight())
                        : 0.667;
                int cardW = (int) (cardH * ratio);
                espaciadorPortada.setPreferredSize(new Dimension(cardW + 24, 100));
                fondo.revalidate();
            }
        });
        espaciadorPortada.setPreferredSize(new Dimension(480, 100));
        fondo.add(espaciadorPortada, BorderLayout.WEST);

        // Columna derecha con titulo, 4 botones principales y pie
        JPanel columnaDerecha = new JPanel(new BorderLayout(0, 24));
        columnaDerecha.setOpaque(false);
        columnaDerecha.add(crearPanelTitulo(), BorderLayout.NORTH);
        columnaDerecha.add(crearPanelBotones(), BorderLayout.CENTER);


        fondo.add(columnaDerecha, BorderLayout.CENTER);
        return fondo;
    }

    private JPanel crearPanelTitulo() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel badge = new JLabel("[ SHANGRI-LA FRONTIER // PRECUELA ]");
        badge.setFont(new Font("Monospaced", Font.BOLD, 14));
        badge.setForeground(COLOR_CIAN);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titulo = new JLabel(TITULO, SwingConstants.CENTER);
        titulo.setFont(new Font("Serif", Font.BOLD, 38));
        titulo.setForeground(COLOR_TITULO);
        titulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitulo = new JLabel("Siete noches antes del Eclipse Carmesí", SwingConstants.CENTER);
        subtitulo.setFont(new Font("SansSerif", Font.PLAIN, 18));
        subtitulo.setForeground(new Color(203, 213, 225));
        subtitulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(Box.createVerticalStrut(18));
        panel.add(badge);
        panel.add(Box.createVerticalStrut(12));
        panel.add(titulo);
        panel.add(Box.createVerticalStrut(10));
        panel.add(subtitulo);
        panel.add(Box.createVerticalStrut(20));
        return panel;
    }

    private JPanel crearPanelBotones() {
        JPanel contenedor = new JPanel(new GridBagLayout());
        contenedor.setOpaque(false);

        JPanel panel = new JPanel(new GridLayout(4, 1, 0, 20));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(460, 310));

        panel.add(crearBoton("⚔  Nueva partida", true, e -> nuevaPartida()));
        panel.add(crearBoton("🧭  Cómo jugar", false, e -> mostrarComoJugar()));
        panel.add(crearBoton("✦  Créditos", false, e -> mostrarCreditos()));
        panel.add(crearBoton("✕  Salir", false, e -> salir()));

        contenedor.add(panel);
        return contenedor;
    }

    private JButton crearBoton(String texto, boolean destacado, ActionListener accion) {
        Color base = destacado ? new Color(168, 114, 24) : COLOR_BOTON;
        Color hover = destacado ? new Color(205, 142, 34) : COLOR_BOTON_HOVER;
        Color bordeColor = destacado ? COLOR_TITULO : new Color(56, 189, 248, 135);

        JButton boton = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setStroke(new BasicStroke(destacado ? 2.2f : 1.4f));
                g2.setColor(bordeColor);
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        boton.setFont(new Font("SansSerif", Font.BOLD, 20));
        boton.setForeground(Color.WHITE);
        boton.setBackground(base);
        boton.setContentAreaFilled(false);
        boton.setOpaque(false);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.addActionListener(accion);

        boton.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                boton.setBackground(hover);
                boton.repaint();
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                boton.setBackground(base);
                boton.repaint();
            }
        });
        return boton;
    }

    // ---------- Acciones del menu ----------

    private void nuevaPartida() {
        // ---------- Prólogo ----------
        DialogoNarrativo.mostrar(this, "[ CRÓNICA DE INICIO // PRECUELA ]",
                Historia.TITULO_PROLOGO, Historia.PROLOGO, "Entrar al Castillo ▸");

        // ---------- Nivel 1: patios (conejos vorpal) ----------
        DialogoNarrativo.mostrar(this, "[ NUEVA ZONA // NIVEL 1 ]",
                Historia.TITULO_PRE_NIVEL1, Historia.PRE_NIVEL1, "Cruzar los patios ▸");
        Jugador jugador = new Jugador("Cazador de Reliquias", 320, 24);
        PantallaBatalla.Resultado resultado = PantallaBatalla.jugar(
                this, "Nivel 1: Los patios de Valen", jugador, Niveles.nivel1());
        if (resultado != PantallaBatalla.Resultado.VICTORIA) {
            return;
        }

        // Entre 1 y 2: Capitán + CAMPAMENTO (hundir la raíz) + mejora
        DialogoNarrativo.mostrar(this, "[ REGISTRO DESBLOQUEADO // INTERLUDIO I ]",
                Historia.TITULO_INTERLUDIO_1, Historia.INTERLUDIO_1, "Sentarse junto al fuego ▸");
        campamento(jugador, Historia.TITULO_CAMPAMENTO_1, Historia.CAMPAMENTO_1);
        elegirMejora(jugador, 1, Historia.TITULO_SUMINISTROS_1, MinijuegosHeap.Resultado.BIEN);

        // ---------- Nivel 2: talleres + Abeja Reina Imperial ----------
        DialogoNarrativo.mostrar(this, "[ NUEVA ZONA // NIVEL 2 ]",
                Historia.TITULO_PRE_NIVEL2, Historia.PRE_NIVEL2, "Entrar a los talleres ▸");
        DialogoNarrativo.mostrar(this, "[ ALERTA // JEFE DETECTADO ]",
                Historia.TITULO_JEFE2, Historia.JEFE2, "Enfrentar a la Reina ▸");
        PantallaBatalla.aperturaFraccion = 0.08;
        PantallaBatalla.aperturaTexto = "Antes de que la Reina reaccione, te lanzas sobre ella con un tajo.";
        resultado = PantallaBatalla.jugar(
                this, "Nivel 2: Los talleres del tiempo", jugador, Niveles.nivel2(),
                "Talleres del Tiempo — Castillo de Valen",
                "La Abeja Reina Imperial bloquea el paso. Cuando llegue a la mitad de su vida, llamará a su enjambre.",
                "Has derrotado a la Abeja Reina Imperial y a todo su enjambre.");
        if (resultado != PantallaBatalla.Resultado.VICTORIA) {
            return;
        }

        // Entre 2 y 3: espejo + BOTÍN (Heap Sort) + mejora(s)
        DialogoNarrativo.mostrar(this, "[ REGISTRO DESBLOQUEADO // INTERLUDIO II ]",
                Historia.TITULO_INTERLUDIO_2, Historia.INTERLUDIO_2, "Abrir el cofre ▸");
        botin(jugador, 2, Historia.TITULO_BOTIN_2, Historia.BOTIN_2, Historia.TITULO_SUMINISTROS_2);

        // ---------- Nivel 3: Escorpión Gigante Dorado de Cristal (veneno) ----------
        DialogoNarrativo.mostrar(this, "[ NUEVA ZONA // NIVEL 3 ]",
                Historia.TITULO_PRE_NIVEL3, Historia.PRE_NIVEL3, "Entrar al jardín ▸");
        DialogoNarrativo.mostrar(this, "[ ALERTA // ENEMIGO VENENOSO ]",
                Historia.TITULO_JEFE3, Historia.JEFE3, "Enfrentar al Escorpión ▸");
        resultado = PantallaBatalla.jugar(
                this, "Nivel 3: El Jardín de Cristal", jugador, Niveles.nivel3(),
                "Jardín de Cristal — Bajo el Castillo",
                "El Escorpión Gigante Dorado de Cristal te cierra el paso. Cada picadura puede envenenarte.",
                "El Escorpión Gigante se hace añicos entre los tallos de cristal.",
                ArenaCombatePanel.Ambiente.JARDIN_CRISTAL);
        if (resultado != PantallaBatalla.Resultado.VICTORIA) {
            return;
        }

        // Entre 3 y 4: diario + CAMPAMENTO + mejora
        DialogoNarrativo.mostrar(this, "[ REGISTRO DESBLOQUEADO // INTERLUDIO III ]",
                Historia.TITULO_INTERLUDIO_3, Historia.INTERLUDIO_3, "Descansar ▸");
        campamento(jugador, Historia.TITULO_CAMPAMENTO_3, Historia.CAMPAMENTO_3);
        elegirMejora(jugador, 3, Historia.TITULO_SUMINISTROS_3, MinijuegosHeap.Resultado.BIEN);

        // ---------- Nivel 4: Muelles hundidos (5 pescados podridos) ----------
        DialogoNarrativo.mostrar(this, "[ NUEVA ZONA // NIVEL 4 ]",
                Historia.TITULO_PRE_NIVEL4, Historia.PRE_NIVEL4, "Pisar el muelle ▸");
        resultado = PantallaBatalla.jugar(
                this, "Nivel 4: Los muelles hundidos", jugador, Niveles.nivel4(),
                "Muelles Hundidos — Costa del Castillo",
                "Cinco pescados humanoides podridos emergen de la marea. ¡Volvieron con más!",
                "Los muertos de la marea vuelven a hundirse en el agua negra.",
                ArenaCombatePanel.Ambiente.COSTA);
        if (resultado != PantallaBatalla.Resultado.VICTORIA) {
            return;
        }

        // Entre 4 y 5: barca + BOTÍN + mejora(s), luego la PUERTA DE LA TUMBA
        DialogoNarrativo.mostrar(this, "[ REGISTRO DESBLOQUEADO // INTERLUDIO IV ]",
                Historia.TITULO_INTERLUDIO_4, Historia.INTERLUDIO_4, "Revisar la barca ▸");
        botin(jugador, 4, Historia.TITULO_BOTIN_4, Historia.BOTIN_4, Historia.TITULO_SUMINISTROS_4);

        DialogoNarrativo.mostrar(this, "[ SELLO DE LA TUMBA // CERRADURA DE RUNAS ]",
                Historia.TITULO_PUERTA, Historia.PUERTA, "Tocar las runas ▸");
        MinijuegosHeap.Resultado puerta = MinijuegosHeap.puertaTumba(this);
        String txtPuerta = puerta == MinijuegosHeap.Resultado.PERFECTO ? Historia.RES_PUERTA_PERFECTO
                : puerta == MinijuegosHeap.Resultado.BIEN ? Historia.RES_PUERTA_BIEN : Historia.RES_PUERTA_MAL;
        DialogoNarrativo.mostrar(this, "[ RESULTADO // LA PUERTA ]", "La puerta de la tumba", txtPuerta, "Entrar ▸");

        // ---------- Nivel 5: Wethermon ----------
        DialogoNarrativo.mostrar(this, "[ NUEVA ZONA // NIVEL 5 ]",
                Historia.TITULO_PRE_NIVEL5, Historia.PRE_NIVEL5, "Entrar a la tumba ▸");
        DialogoNarrativo.mostrar(this, "[ ALERTA // JEFE FINAL ]",
                Historia.TITULO_JEFE5, Historia.JEFE5, "Enfrentar a Wethermon ▸");
        if (puerta == MinijuegosHeap.Resultado.PERFECTO) {
            PantallaBatalla.aperturaFraccion = 0.15;
            PantallaBatalla.aperturaTexto = "Las runas te mostraron su punto débil: tu primer golpe es devastador.";
        } else if (puerta == MinijuegosHeap.Resultado.BIEN) {
            PantallaBatalla.aperturaFraccion = 0.07;
            PantallaBatalla.aperturaTexto = "Aprovechas el instante en que despierta para golpearlo primero.";
        }
        resultado = PantallaBatalla.jugar(
                this, "Nivel 5: La tumba del Corazón", jugador, Niveles.nivel5(puerta),
                "Tumba del Corazón de Éter",
                "Wethermon, el Guardián de la Tumba, despierta. Esquiva su golpe cargado con ESPACIO.",
                "Wethermon cae de rodillas y se aparta del sarcófago.",
                ArenaCombatePanel.Ambiente.TUMBA);
        if (resultado != PantallaBatalla.Resultado.VICTORIA) {
            return;
        }

        DialogoNarrativo.mostrar(this, "[ FINAL ]",
                Historia.TITULO_FINAL, Historia.FINAL, "Volver al menú principal");
    }

    // ---------- Minijuegos de Heap Sort y su efecto en la aventura ----------

    /** Campamento (hundir la raíz): cura si sale bien, desgasta si sale mal. */
    private void campamento(Jugador jugador, String titulo, String texto) {
        DialogoNarrativo.mostrar(this, "[ MINIJUEGO // HEAP SORT ]", titulo, texto, "Empezar ▸");
        MinijuegosHeap.Resultado r = MinijuegosHeap.campamento(this);
        int max = jugador.getVidaMaxima();
        String efecto;
        String intro;
        switch (r) {
            case PERFECTO: {
                int c = jugador.curar((int) Math.round(max * 0.35));
                intro = Historia.RES_CAMPAMENTO_PERFECTO;
                efecto = "Recuperas " + c + " HP.";
                break;
            }
            case BIEN: {
                int c = jugador.curar((int) Math.round(max * 0.15));
                intro = Historia.RES_CAMPAMENTO_BIEN;
                efecto = "Recuperas " + c + " HP.";
                break;
            }
            default: {
                int perdida = Math.min(jugador.getVida() - 1, (int) Math.round(max * 0.08));
                if (perdida > 0) {
                    jugador.recibirDanoDirecto(perdida);
                }
                intro = Historia.RES_CAMPAMENTO_MAL;
                efecto = "Pierdes " + Math.max(0, perdida) + " HP.";
                break;
            }
        }
        DialogoNarrativo.mostrar(this, "[ RESULTADO // DESCANSO ]", "Tu descanso",
                intro + efecto + "\n\nVida actual: " + jugador.getVida() + " / " + max + " HP.", "Continuar ▸");
    }

    /** Botín (Heap Sort completo): bien = 1 mejora, perfecto = 2 mejoras, mal = una opción menos. */
    private void botin(Jugador jugador, int nivel, String titulo, String texto, String subtitulo) {
        DialogoNarrativo.mostrar(this, "[ MINIJUEGO // HEAP SORT ]", titulo, texto, "Empezar ▸");
        MinijuegosHeap.Resultado r = MinijuegosHeap.botin(this);
        String txt = r == MinijuegosHeap.Resultado.PERFECTO ? Historia.RES_BOTIN_PERFECTO
                : r == MinijuegosHeap.Resultado.BIEN ? Historia.RES_BOTIN_BIEN : Historia.RES_BOTIN_MAL;
        DialogoNarrativo.mostrar(this, "[ RESULTADO // BOTÍN ]", "El cofre", txt, "Elegir ▸");
        elegirMejora(jugador, nivel, subtitulo, r);
    }

    private void elegirMejora(Jugador jugador, int nivelCompletado, String subtitulo,
                              MinijuegosHeap.Resultado resultado) {
        List<Mejora> opciones = new java.util.ArrayList<>(Mejora.disponiblesTras(nivelCompletado));
        if (resultado == MinijuegosHeap.Resultado.MAL && opciones.size() > 2) {
            opciones.remove(new java.util.Random().nextInt(opciones.size()));
        }
        int cantidad = resultado == MinijuegosHeap.Resultado.PERFECTO ? 2 : 1;
        for (int k = 0; k < cantidad && !opciones.isEmpty(); k++) {
            Mejora elegida = DialogoNarrativo.elegirMejora(this, opciones, subtitulo);
            opciones.remove(elegida);
            jugador.agregarMejora(elegida);
            DialogoNarrativo.mostrar(
                    this,
                    "[ RELIQUIA EQUIPADA // ESTADÍSTICAS ACTUALIZADAS ]",
                    "Mejora obtenida: " + elegida.getNombre(),
                    elegida.getDescripcion() + "\n\n"
                            + "Estado actual del Cazador:\n"
                            + "• Vida máxima: " + jugador.getVidaMaxima() + " HP\n"
                            + "• Daño base: " + jugador.getDano() + "\n"
                            + "• Éter máximo: " + jugador.getEterMaxima(),
                    "Continuar ▸"
            );
        }
    }

    private void mostrarComoJugar() {
        DialogoNarrativo.mostrar(
                this,
                "[ GUÍA DEL CAZADOR ]",
                "Cómo jugar",
                "1. ORDENAR POR PRIORIDAD:\n"
                        + "Pulsa «Ordenar por prioridad» y observa cómo se comparan los enemigos entre sí "
                        + "(Heap Sort). Al finalizar, el más peligroso queda marcado con una estrella (★).\n\n"
                        + "2. COMBATE POR TURNOS Y HABILIDADES:\n"
                        + "• Ataque Básico: golpea al enemigo seleccionado y recupera +10 de Éter.\n"
                        + "• Tajo Vorpal (30 Éter): golpe crítico, más fuerte contra la raíz (★) o enemigos heridos.\n"
                        + "• Torbellino de Éter (45 Éter): daña hasta a 3 enemigos.\n"
                        + "• Guardia de Éter (35 Éter): cura 55 HP, reduce el daño 60% y purga el veneno.\n\n"
                        + "3. JEFES, VENENO Y ESQUIVA:\n"
                        + "La Abeja Reina (Nivel 2) llama refuerzos a la mitad de su vida. El Escorpión (Nivel 3) y el Bagre "
                        + "Cadavérico (Nivel 4) pueden envenenarte. Wethermon (Nivel 5) carga un golpe 2 turnos: pulsa ESPACIO cuando el marcador "
                        + "esté en la zona verde para esquivarlo y dejarlo expuesto (+50% de daño).\n\n"
                        + "4. MINIJUEGOS DE HEAP SORT (cambian la aventura):\n"
                        + "• Hoguera (tras los niveles 1 y 3): hunde la raíz del montículo. Bien: te curas. Mal: duermes mal.\n"
                        + "• Cofre / barca (tras los niveles 2 y 4): ordena con Heap Sort. Perfecto: 2 mejoras. Mal: una opción menos.\n"
                        + "• Refuerzos de la Abeja Reina: sube al nuevo nodo antes de que se acabe el tiempo. "
                        + "Bien: llegan heridas. Mal: la reina se cura.\n"
                        + "• Puerta de la tumba (Nivel 5): construye el montículo de runas. Bien: Wethermon más débil. "
                        + "Mal: más fuerte.",
                "Entendido"
        );
    }

    private void mostrarCreditos() {
        DialogoNarrativo.mostrar(
                this,
                "[ INFORMACIÓN DEL PROYECTO ]",
                "Créditos",
                "Proyecto: El Último Sello de Valen (Precuela · Edición Shangri-La Frontier)\n"
                        + "Tema central: Ordenamiento por Montículos (Heap Sort)\n\n"
                        + "Integrantes:\n"
                        + "  • Integrante 1\n"
                        + "  • Integrante 2",
                "Cerrar"
        );
    }

    private void salir() {
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Seguro que quieres salir del juego?", "Salir",
                JOptionPane.YES_NO_OPTION);
        if (respuesta == JOptionPane.YES_OPTION) {
            dispose();
            System.exit(0);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MenuPrincipal().setVisible(true));
    }
}
