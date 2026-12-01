import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pantalla de combate tactico a ancho completo:
 *
 * - Izquierda (Arena de Combate): escenario animado con los sprites del
 *   Cazador de Reliquias y los guardianes del Castillo de Valen en sus 4 estados
 *   (QUIETO, ATACANDO, RECIBIENDO_DANO, MUERTO/lapida), coronado por un banner
 *   de avisos de dano de alta visibilidad.
 * - Derecha (Panel Tactico): boton para abrir la ventana visual de Heap Sort
 *   y lista refrescada de enemigos vivos.
 * - Abajo: registro de combate con tipografia amplia y barra de habilidades.
 */
public class PantallaBatalla extends JDialog {

    public enum Resultado { VICTORIA, DERROTA, ABANDONO }

    private enum TipoAviso {
        INFO,
        JUGADOR_ATAQUE,
        JUGADOR_SOPORTE,
        ENEMIGO_ATAQUE,
        ENEMIGO_HABILIDAD
    }

    private static final Color FONDO = new Color(10, 14, 28);
    private static final Color PANEL = new Color(18, 25, 50);
    private static final Color PANEL_SELECCIONADO = new Color(28, 42, 82);
    private static final Color PANEL_ATACANDO = new Color(88, 24, 36);
    private static final Color TEXTO = new Color(238, 242, 252);
    private static final Color DORADO = new Color(245, 208, 108);
    private static final Color CIAN = new Color(56, 189, 248);
    private static final Color ROJO_IMPACTO = new Color(248, 113, 113);
    private static final Color BOTON_ATAQUE = new Color(67, 56, 202);
    private static final Color BOTON_ORDENAR = new Color(180, 120, 24);
    private static final Color BARRA_VACIA = new Color(36, 44, 76);

    static {
        UIManager.put("ProgressBar.selectionForeground", Color.WHITE);
        UIManager.put("ProgressBar.selectionBackground", Color.WHITE);
    }

    private final Jugador jugador;
    private final Monticulo monticulo = new Monticulo();
    private final String zona;
    private final String textoIntro;
    private final String textoVictoria;
    /** Enemigos invocados en este turno: aparecen, pero atacan desde el siguiente. */
    private final Set<Enemigo> invocadosEsteTurno = new HashSet<>();
    private final List<Enemigo> listaVisualEnemigos = new ArrayList<>();
    private final ArenaCombatePanel arenaCombate;
    private Enemigo enemigoSeleccionado;
    private Enemigo enemigoAtacanteActual;
    private boolean prioridadOrdenada = false;
    private boolean bonoEterOrdenDisponible = true;
    private String ultimaOperacionHeap = "construir(Floyd) O(n)";
    private boolean turnoEnemigosEnCurso = false;

    /** Golpe de apertura antes del combate (fraccion de la vida del jefe). Lo fija el menu antes de jugar(). */
    public static double aperturaFraccion = 0;
    public static String aperturaTexto = "";
    /** Activa la explicacion guiada paso a paso la primera vez que se ordena al enemigo prioritario. */
    public static boolean primerOrdenamientoGuiado = true;
    private double aperturaPropia = 0;
    private String aperturaTextoPropio = "";

    private Resultado resultado = Resultado.ABANDONO;
    private int turno = 1;

    private final JLabel lblTurno = new JLabel("TURNO 1");
    private final JLabel lblEstadoOrden = new JLabel("⚠ Sin ordenar — Pulsa «Ordenar por prioridad»");
    private final JProgressBar barraJugador = new JProgressBar();
    private final JProgressBar barraEter = new JProgressBar();
    private final JLabel lblBuffJugador = new JLabel("");
    private final JLabel lblReliquias = new JLabel("");
    private final JButton btnSfxToggle = new JButton();

    private final JPanel panelArenaReservada = new JPanel(new BorderLayout());
    private final JPanel panelBannerAviso = new JPanel(new BorderLayout(12, 0));
    private final JLabel lblIconoAviso = new JLabel("⚔", SwingConstants.CENTER);
    private final JLabel lblTextoAviso = new JLabel("¡Combate iniciado! Elige tu acción u ordena a los enemigos por prioridad.");

    private final JPanel panelEnemigos = new JPanel();
    private final PanelVisualHeap panelMonticuloVivo = new PanelVisualHeap();
    private final JTextPane areaLog = new JTextPane();

    private final JPanel panelCola = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
    private final JButton botonOrdenar = new JButton("⚡ Ordenar por prioridad (Heap Sort)");
    private final JButton botonAtaqueBasico = new JButton();
    private final List<JButton> botonesHabilidades = new ArrayList<>();

    private javax.swing.Timer timerTurnoEnemigos;
    private List<Enemigo> colaAtacantesEnemigos;
    private int indiceAtacanteEnemigo = 0;

    private PantallaBatalla(Frame dueno, String titulo, Jugador jugador, List<Enemigo> enemigos,
                           String zona, String textoIntro, String textoVictoria) {
        super(dueno, titulo, true);
        this.jugador = jugador;
        this.zona = zona;
        this.textoIntro = textoIntro;
        this.textoVictoria = textoVictoria;
        this.jugador.prepararParaCombate();
        this.aperturaPropia = aperturaFraccion;
        this.aperturaTextoPropio = aperturaTexto;
        aperturaFraccion = 0;
        aperturaTexto = "";
        if (aperturaPropia > 0) {
            this.turnoEnemigosEnCurso = true;       // bloquea los botones durante la secuencia
        }

        this.listaVisualEnemigos.addAll(enemigos);
        this.monticulo.construir(enemigos);
        if (!listaVisualEnemigos.isEmpty()) {
            this.enemigoSeleccionado = listaVisualEnemigos.get(0);
        }

        this.arenaCombate = new ArenaCombatePanel(jugador, enemigos);
        int refuerzosPrevistos = 0;
        for (Enemigo e : enemigos) {
            refuerzosPrevistos += e.cantidadAliadosPorInvocar();
        }
        this.arenaCombate.reservarEspacios(enemigos.size() + refuerzosPrevistos);
        this.arenaCombate.setOnSeleccionarEnemigo(seleccionado -> {
            if (!turnoEnemigosEnCurso && seleccionado != null && seleccionado.estaVivo()) {
                this.enemigoSeleccionado = seleccionado;
                refrescarSeleccion();
            }
        });

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Rectangle limitesPantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setBounds(limitesPantalla);
        setResizable(true);

        JPanel raiz = new JPanel(new BorderLayout(14, 12));
        raiz.setBackground(FONDO);
        raiz.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        raiz.add(crearPanelSuperior(titulo), BorderLayout.NORTH);
        raiz.add(crearPanelCentral(), BorderLayout.CENTER);
        raiz.add(crearPanelInferior(), BorderLayout.SOUTH);
        setContentPane(raiz);

        String msgInicio = primerOrdenamientoGuiado
                ? textoIntro + " Pulsa «Ordenar por prioridad [O]» para ver paso a paso cómo Heap Sort elige al más peligroso."
                : textoIntro + " Pulsa «Ordenar por prioridad» para detectar al más peligroso.";
        actualizarBannerAviso(TipoAviso.INFO, "⚔", msgInicio);
        escribirLog(textoIntro, CIAN, true);
        escribirLog(primerOrdenamientoGuiado
                ? "Consejo: Pulsa «Ordenar por prioridad [O]» para aprender paso a paso cómo Heap Sort encuentra al enemigo más peligroso (★) y ganar +25% de daño."
                : "Usa «Ordenar por prioridad» para detectar al objetivo más peligroso (★).", TEXTO, false);
        registrarAtajosTeclado(raiz);
        refrescar();

        if (aperturaPropia > 0) {
            addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowOpened(java.awt.event.WindowEvent e) {
                    javax.swing.Timer t = new javax.swing.Timer(900, ev -> golpeDeApertura());
                    t.setRepeats(false);
                    t.start();
                }
            });
        }
    }

    /** El Cazador se lanza sobre el jefe y le hace dano antes de que empiece el combate por turnos. */
    private void golpeDeApertura() {
        List<Enemigo> blanco = new ArrayList<>();
        if (!monticulo.estaVacio()) {
            blanco.add(monticulo.verMax());
        }
        if (!aperturaTextoPropio.isEmpty()) {
            escribirLog("⚔ " + aperturaTextoPropio, DORADO, true);
        }
        arenaCombate.animarGolpesSecuenciales("GOLPE DE APERTURA", blanco, obj -> {
            int d = (int) Math.round(obj.getVidaMaxima() * aperturaPropia);
            obj.recibirDano(d);
            monticulo.actualizar(obj);
            escribirLog("⚔ Golpe de apertura a " + obj.getNombre() + ": -" + d + " HP", DORADO, true);
            refrescar();
            return d;
        }, () -> {
            if (!isDisplayable()) {
                return;
            }
            turnoEnemigosEnCurso = false;
            actualizarBannerAviso(TipoAviso.INFO, "⚔", "¡Que empiece la pelea! Es tu turno.");
            refrescar();
        });
    }

    /** Combate con los textos del Nivel 1 (emboscada en los patios). */
    public static Resultado jugar(Frame dueno, String titulo, Jugador jugador, List<Enemigo> enemigos) {
        return jugar(dueno, titulo, jugador, enemigos,
                "Patios del Castillo de Valen",
                "¡Emboscada en el patio! Aparecen " + enemigos.size() + " guardianes.",
                "Has derrotado a todos los guardianes de los patios del castillo.");
    }

    /** Combate con textos propios de la zona (niveles 2 y 3). */
    public static Resultado jugar(Frame dueno, String titulo, Jugador jugador, List<Enemigo> enemigos,
                                  String zona, String textoIntro, String textoVictoria) {
        return jugar(dueno, titulo, jugador, enemigos, zona, textoIntro, textoVictoria,
                ArenaCombatePanel.Ambiente.CASTILLO);
    }

    /** Combate con escenario propio (jardin de cristal, costa, tumba...). */
    public static Resultado jugar(Frame dueno, String titulo, Jugador jugador, List<Enemigo> enemigos,
                                  String zona, String textoIntro, String textoVictoria,
                                  ArenaCombatePanel.Ambiente ambiente) {
        PantallaBatalla pantalla = new PantallaBatalla(dueno, titulo, jugador, enemigos,
                zona, textoIntro, textoVictoria);
        pantalla.arenaCombate.setAmbiente(ambiente);
        pantalla.setVisible(true);
        return pantalla.resultado;
    }

    @Override
    public void dispose() {
        if (timerTurnoEnemigos != null && timerTurnoEnemigos.isRunning()) {
            timerTurnoEnemigos.stop();
        }
        if (arenaCombate != null) {
            arenaCombate.detenerAnimaciones();
        }
        super.dispose();
    }

    // ---------- Construccion de la interfaz ----------

    private JPanel crearPanelSuperior(String titulo) {
        JPanel panel = new JPanel(new BorderLayout(16, 6));
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 100), 1),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));

        JPanel izquierda = new JPanel();
        izquierda.setOpaque(false);
        izquierda.setLayout(new BoxLayout(izquierda, BoxLayout.Y_AXIS));

        JLabel etiqueta = new JLabel(titulo);
        etiqueta.setFont(new Font("Serif", Font.BOLD, 25));
        etiqueta.setForeground(DORADO);

        JPanel subInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        subInfo.setOpaque(false);
        lblTurno.setFont(new Font("Monospaced", Font.BOLD, 15));
        lblTurno.setForeground(CIAN);

        lblEstadoOrden.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblEstadoOrden.setForeground(new Color(251, 191, 36));

        subInfo.add(lblTurno);
        subInfo.add(lblEstadoOrden);

        izquierda.add(etiqueta);
        izquierda.add(Box.createVerticalStrut(4));
        izquierda.add(subInfo);

        // Panel HUD del Jugador
        JPanel hudJugador = new JPanel(new GridBagLayout());
        hudJugador.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 8, 3, 8);
        g.anchor = GridBagConstraints.EAST;

        JLabel nombre = new JLabel(jugador.getNombre() + "  (ATQ: " + jugador.getDano() + ")");
        nombre.setFont(new Font("SansSerif", Font.BOLD, 16));
        nombre.setForeground(TEXTO);

        lblBuffJugador.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblBuffJugador.setForeground(new Color(74, 222, 128));

        lblReliquias.setFont(new Font("Monospaced", Font.BOLD, 12));
        lblReliquias.setForeground(DORADO);

        EstilosUI.estilizarBotonExistente(btnSfxToggle, new Color(26, 38, 76), new Color(38, 56, 108),
                new Color(56, 189, 248, 150));
        btnSfxToggle.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnSfxToggle.setPreferredSize(new Dimension(112, 26));
        btnSfxToggle.addActionListener(e -> {
            GestorSonidos.setActivo(!GestorSonidos.estaActivo());
            refrescarBotonSfx();
        });
        refrescarBotonSfx();

        EstilosUI.estilizarBarra(barraJugador, new Color(22, 163, 74), new Color(74, 222, 128));
        barraJugador.setFont(new Font("SansSerif", Font.BOLD, 13));
        barraJugador.setPreferredSize(new Dimension(290, 26));

        EstilosUI.estilizarBarra(barraEter, new Color(2, 132, 199), new Color(56, 189, 248));
        barraEter.setFont(new Font("SansSerif", Font.BOLD, 12));
        barraEter.setPreferredSize(new Dimension(290, 22));

        JPanel filaExtras = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        filaExtras.setOpaque(false);
        filaExtras.add(lblReliquias);
        filaExtras.add(btnSfxToggle);

        g.gridx = 0;
        g.gridy = 0;
        hudJugador.add(nombre, g);
        g.gridx = 1;
        hudJugador.add(barraJugador, g);

        g.gridx = 0;
        g.gridy = 1;
        hudJugador.add(lblBuffJugador, g);
        g.gridx = 1;
        hudJugador.add(barraEter, g);

        g.gridx = 1;
        g.gridy = 2;
        hudJugador.add(filaExtras, g);

        panel.add(izquierda, BorderLayout.WEST);
        panel.add(hudJugador, BorderLayout.EAST);
        return panel;
    }

    private JPanel crearPanelCentral() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1.0;

        // 1. ZONA IZQUIERDA (62% fijo): Escenario animado con sprites y efectos de combate
        JPanel columnaArena = new JPanel(new BorderLayout(0, 10));
        columnaArena.setOpaque(false);
        columnaArena.setPreferredSize(new Dimension(0, 0));
        columnaArena.setMinimumSize(new Dimension(0, 0));

        JPanel lienzoEscenario = new JPanel(new BorderLayout());
        lienzoEscenario.setBackground(new Color(13, 19, 40));
        lienzoEscenario.setBorder(BorderFactory.createLineBorder(new Color(56, 189, 248, 80), 1));

        JLabel etiquetaArena = new JLabel("  " + zona);
        etiquetaArena.setFont(new Font("Monospaced", Font.PLAIN, 12));
        etiquetaArena.setForeground(new Color(148, 163, 184));
        etiquetaArena.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 0));
        lienzoEscenario.add(etiquetaArena, BorderLayout.NORTH);

        panelArenaReservada.setOpaque(false);
        panelArenaReservada.add(arenaCombate, BorderLayout.CENTER);
        lienzoEscenario.add(panelArenaReservada, BorderLayout.CENTER);

        // Banner grande de avisos de dano y acciones
        panelBannerAviso.setBackground(new Color(22, 32, 66));
        panelBannerAviso.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CIAN, 2),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));
        panelBannerAviso.setPreferredSize(new Dimension(100, 62));

        lblIconoAviso.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblIconoAviso.setForeground(DORADO);
        lblIconoAviso.setPreferredSize(new Dimension(36, 36));

        lblTextoAviso.setFont(new Font("SansSerif", Font.BOLD, 17));
        lblTextoAviso.setForeground(Color.WHITE);
        lblTextoAviso.setPreferredSize(new Dimension(0, 36));
        lblTextoAviso.setMinimumSize(new Dimension(0, 36));

        panelBannerAviso.add(lblIconoAviso, BorderLayout.WEST);
        panelBannerAviso.add(lblTextoAviso, BorderLayout.CENTER);

        columnaArena.add(lienzoEscenario, BorderLayout.CENTER);
        columnaArena.add(panelBannerAviso, BorderLayout.SOUTH);

        c.gridx = 0;
        c.weightx = 0.62;
        panel.add(columnaArena, c);

        // 2. ZONA DERECHA (38% fijo): Boton de ordenamiento visual + Lista de enemigos / Monticulo
        JPanel columnaEnemigos = new JPanel(new BorderLayout(0, 10));
        columnaEnemigos.setOpaque(false);
        columnaEnemigos.setPreferredSize(new Dimension(0, 0));
        columnaEnemigos.setMinimumSize(new Dimension(0, 0));

        estilizarBoton(botonOrdenar, BOTON_ORDENAR);
        botonOrdenar.setText("⚡ [O] Ordenar por prioridad (Heap Sort)");
        botonOrdenar.setFont(new Font("SansSerif", Font.BOLD, 15));
        botonOrdenar.setPreferredSize(new Dimension(100, 46));
        botonOrdenar.addActionListener(e -> abrirVentanaOrdenamiento());

        panelEnemigos.setLayout(new BoxLayout(panelEnemigos, BoxLayout.Y_AXIS));
        panelEnemigos.setBackground(FONDO);
        JScrollPane scrollEnemigos = new JScrollPane(panelEnemigos);
        scrollEnemigos.setBorder(titulado("Enemigos"));
        scrollEnemigos.setBackground(FONDO);
        scrollEnemigos.getViewport().setBackground(FONDO);
        scrollEnemigos.getVerticalScrollBar().setUnitIncrement(18);
        EstilosUI.estilizarScroll(scrollEnemigos);

        panelCola.setBackground(FONDO);
        JScrollPane scrollCola = new JScrollPane(panelCola, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollCola.setBorder(titulado("Cola de amenaza (⚡ = alcance del Torbellino)"));
        scrollCola.getViewport().setBackground(FONDO);
        scrollCola.setPreferredSize(new Dimension(100, 92));
        EstilosUI.estilizarScroll(scrollCola);
        JPanel norte = new JPanel(new BorderLayout(0, 8));
        norte.setOpaque(false);
        norte.add(botonOrdenar, BorderLayout.NORTH);
        norte.add(scrollCola, BorderLayout.CENTER);

        UIManager.put("TabbedPane.contentAreaColor", FONDO);
        JTabbedPane tabsDerecha = new JTabbedPane();
        tabsDerecha.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabsDerecha.setBackground(PANEL);
        tabsDerecha.setForeground(TEXTO);
        tabsDerecha.addTab("⚔ Enemigos", scrollEnemigos);
        tabsDerecha.addTab("🌳 Montículo Vivo", panelMonticuloVivo);

        columnaEnemigos.add(norte, BorderLayout.NORTH);
        columnaEnemigos.add(tabsDerecha, BorderLayout.CENTER);

        c.gridx = 1;
        c.weightx = 0.38;
        c.insets = new Insets(0, 14, 0, 0);
        panel.add(columnaEnemigos, c);

        return panel;
    }

    private JPanel crearPanelInferior() {
        JPanel panel = new JPanel(new BorderLayout(12, 10));
        panel.setOpaque(false);

        areaLog.setEditable(false);
        areaLog.setFont(new Font("SansSerif", Font.PLAIN, 15));
        areaLog.setBackground(PANEL);
        areaLog.setForeground(TEXTO);
        areaLog.setMargin(new Insets(10, 14, 10, 14));

        JScrollPane scrollLog = new JScrollPane(areaLog);
        scrollLog.setBorder(titulado("Registro de combate"));
        scrollLog.setBackground(FONDO);
        scrollLog.getViewport().setBackground(PANEL);
        scrollLog.setPreferredSize(new Dimension(100, 155));
        EstilosUI.estilizarScroll(scrollLog);

        // Barra de acciones y habilidades del jugador
        JPanel panelAcciones = new JPanel(new GridLayout(1, 4, 14, 0));
        panelAcciones.setOpaque(false);
        panelAcciones.setPreferredSize(new Dimension(100, 62));

        estilizarBoton(botonAtaqueBasico, BOTON_ATAQUE);
        botonAtaqueBasico.setFont(new Font("SansSerif", Font.BOLD, 14));
        botonAtaqueBasico.addActionListener(e -> ejecutarAtaqueBasico());
        panelAcciones.add(botonAtaqueBasico);

        botonesHabilidades.clear();
        for (Habilidad h : jugador.getHabilidades()) {
            JButton btnHab = new JButton();
            estilizarBoton(btnHab, new Color(15, 118, 110));
            btnHab.setFont(new Font("SansSerif", Font.BOLD, 14));
            btnHab.setToolTipText("<html><body style='width:320px;font-size:12px'><b>" + h.getNombre()
                    + " (" + h.getCostoEter() + " Éter)</b><br>" + h.getDescripcion() + "</body></html>");
            btnHab.addActionListener(e -> ejecutarHabilidadJugador(h));
            botonesHabilidades.add(btnHab);
            panelAcciones.add(btnHab);
        }

        panel.add(scrollLog, BorderLayout.CENTER);
        panel.add(panelAcciones, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearTarjeta(Enemigo e, boolean esPrioritario, boolean esSeleccionado, boolean estaAtacando) {
        JPanel tarjeta = new JPanel(new BorderLayout(12, 4));
        if (estaAtacando) {
            tarjeta.setBackground(PANEL_ATACANDO);
        } else if (esSeleccionado) {
            tarjeta.setBackground(PANEL_SELECCIONADO);
        } else {
            tarjeta.setBackground(PANEL);
        }
        tarjeta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        tarjeta.setAlignmentX(Component.LEFT_ALIGNMENT);

        Color borde;
        int grosor = 1;
        if (estaAtacando) {
            borde = ROJO_IMPACTO;
            grosor = 3;
        } else if (esPrioritario) {
            borde = DORADO;
            grosor = 2;
        } else if (esSeleccionado) {
            borde = CIAN;
            grosor = 2;
        } else {
            borde = new Color(65, 80, 130);
        }

        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borde, grosor),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        tarjeta.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tarjeta.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent ev) {
                if (turnoEnemigosEnCurso) {
                    return;
                }
                enemigoSeleccionado = e;
                refrescarSeleccion();
            }
        });

        String prefijo = estaAtacando ? "🔥 " : (esPrioritario ? "★ " : (esSeleccionado ? "🎯 " : ""));
        String sufijo = estaAtacando
                ? "  — ¡ATACANDO!"
                : (esPrioritario ? "  — OBJETIVO PRIORITARIO" : (esSeleccionado ? "  — fijado" : ""));

        JLabel nombre = new JLabel(prefijo + e.getNombre() + sufijo);
        nombre.setFont(new Font("SansSerif", Font.BOLD, 15));
        if (estaAtacando) {
            nombre.setForeground(ROJO_IMPACTO);
        } else if (esPrioritario) {
            nombre.setForeground(DORADO);
        } else if (esSeleccionado) {
            nombre.setForeground(CIAN);
        } else {
            nombre.setForeground(TEXTO);
        }

        JProgressBar vida = new JProgressBar(0, e.getVidaMaxima());
        vida.setValue(e.getVida());
        EstilosUI.estilizarBarra(vida, new Color(185, 28, 28), new Color(248, 113, 113));
        vida.setFont(new Font("SansSerif", Font.BOLD, 12));
        String textoVida = "Vida " + e.getVida() + "/" + e.getVidaMaxima();
        if (e.tieneInvocacionPendiente()) {
            textoVida += "   ⚠ invoca " + e.cantidadAliadosPorInvocar()
                    + " aliados al llegar a " + e.getVidaDeInvocacion() + " HP";
        }
        vida.setString(textoVida);

        String infoHab = "";
        if (e.getHabilidad() != null) {
            infoHab = "   |   Hab: " + e.getHabilidad().descripcionBreve()
                    + (e.isExpuesto() ? "   💥 EXPUESTO (+50% daño)" : "");
        }

        JLabel datos = new JLabel("Daño: " + e.getDanoEfectivo()
                + "   |   Prioridad: " + e.getPrioridad() + infoHab);
        datos.setForeground(new Color(195, 208, 238));
        datos.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel centro = new JPanel(new GridLayout(3, 1, 0, 3));
        centro.setOpaque(false);
        centro.add(nombre);
        centro.add(vida);
        centro.add(datos);

        JButton atacar = new JButton("Atacar");
        estilizarBoton(atacar, BOTON_ATAQUE);
        atacar.setFont(new Font("SansSerif", Font.BOLD, 13));
        atacar.setPreferredSize(new Dimension(96, 46));
        atacar.setEnabled(!turnoEnemigosEnCurso);
        atacar.addActionListener(ev -> {
            enemigoSeleccionado = e;
            ejecutarAtaqueBasico();
        });

        tarjeta.add(centro, BorderLayout.CENTER);
        tarjeta.add(atacar, BorderLayout.EAST);
        return tarjeta;
    }

    // ---------- Apertura de ventana independiente de Heap Sort ----------

    private void abrirVentanaOrdenamiento() {
        if (listaVisualEnemigos.isEmpty() || turnoEnemigosEnCurso) {
            return;
        }

        boolean esPrimeraVez = primerOrdenamientoGuiado;
        List<Enemigo> ordenados = VentanaOrdenamientoHeap.ordenarVisualmente(
                this,
                listaVisualEnemigos,
                listaParcial -> {
                    listaVisualEnemigos.clear();
                    listaVisualEnemigos.addAll(listaParcial);
                    refrescarTarjetasSolo();
                },
                esPrimeraVez
        );
        primerOrdenamientoGuiado = false;

        listaVisualEnemigos.clear();
        listaVisualEnemigos.addAll(ordenados);
        prioridadOrdenada = true;
        ultimaOperacionHeap = "heapSort() O(n log n) · Sincronía ★ (+25%)";

        int eterSync = 0;
        if (bonoEterOrdenDisponible) {
            eterSync = jugador.recuperarEter(5);
            bonoEterOrdenDisponible = false;
        }

        if (!listaVisualEnemigos.isEmpty()) {
            enemigoSeleccionado = listaVisualEnemigos.get(0);
            String msg = "Heap Sort completado: el más peligroso en la cima es ★ "
                    + enemigoSeleccionado.getNombre() + " (P=" + enemigoSeleccionado.getPrioridad()
                    + ") — +25% daño contra él"
                    + (eterSync > 0 ? " [+" + eterSync + " Éter]" : "") + ".";
            actualizarBannerAviso(TipoAviso.INFO, "★", msg);
            escribirLog("✔ " + msg, DORADO, true);
        }

        refrescar();
    }

    // ---------- Logica del combate y ataques secuenciales ----------

    private Enemigo obtenerObjetivoValido() {
        if (enemigoSeleccionado != null && enemigoSeleccionado.estaVivo()
                && listaVisualEnemigos.contains(enemigoSeleccionado)) {
            return enemigoSeleccionado;
        }
        if (!monticulo.estaVacio()) {
            enemigoSeleccionado = monticulo.verMax();   // raiz del max-heap
            return enemigoSeleccionado;
        }
        return null;
    }

    private void ejecutarAtaqueBasico() {
        if (turnoEnemigosEnCurso) {
            return;
        }
        Enemigo objetivo = obtenerObjetivoValido();
        if (objetivo == null) {
            return;
        }

        turnoEnemigosEnCurso = true;
        escribirLog("═══════════════ TURNO " + turno + " ═══════════════", CIAN, true);
        boolean sincronizadoSobreRaiz = prioridadOrdenada && objetivo == monticulo.verMax();
        int danoBase = sincronizadoSobreRaiz
                ? (int) Math.round(jugador.getDano() * 1.25)
                : jugador.getDano();
        int danoInfligido = objetivo.recibirDano(danoBase);
        int eterGanado = jugador.recuperarEter(10);

        String msg = "Atacas a " + objetivo.getNombre() + ": -" + danoInfligido
                + " HP" + (sincronizadoSobreRaiz ? " (★ Sincronía Heap +25%)" : "")
                + " (vida restante: " + objetivo.getVida() + "/" + objetivo.getVidaMaxima() + ")  [+" + eterGanado + " Éter]";
        actualizarBannerAviso(TipoAviso.JUGADOR_ATAQUE, "⚔", msg);
        escribirLog("⚔ " + msg, DORADO, true);
        refrescar();

        arenaCombate.animarAtaqueJugador(objetivo, danoInfligido, false,
                sincronizadoSobreRaiz ? "Ataque Sincronizado ★" : "Ataque Básico", false, () -> {
            if (!isDisplayable()) {
                return;
            }
            procesarPostAccionJugador();
        });
    }

    private void ejecutarHabilidadJugador(Habilidad habilidad) {
        if (turnoEnemigosEnCurso || !habilidad.estaDisponible(jugador.getEter())) {
            return;
        }
        Enemigo objetivo = obtenerObjetivoValido();
        if (objetivo == null) {
            return;
        }

        turnoEnemigosEnCurso = true;
        // El bonus depende de la RAIZ REAL del monticulo (verMax), no de un orden visual.
        boolean esPrioritario = monticulo.verMax() == objetivo;

        Map<Enemigo, Integer> vidasAntes = new HashMap<>();
        for (Enemigo en : listaVisualEnemigos) {
            vidasAntes.put(en, en.getVida());
        }

        escribirLog("═══════════════ TURNO " + turno + " ═══════════════", CIAN, true);
        String resumen = habilidad.ejecutar(jugador, objetivo, Monticulo.heapSort(listaVisualEnemigos), esPrioritario);
        if (habilidad.getTipo() == Habilidad.Tipo.TAJO_VORPAL
                && prioridadOrdenada && esPrioritario && objetivo.estaVivo()) {
            int extraSync = objetivo.recibirDano(Math.max(4, (int) Math.round(jugador.getDano() * 0.25)));
            resumen += " [★ Sincronía Heap +" + extraSync + "]";
        }

        TipoAviso tipo = habilidad.getTipo() == Habilidad.Tipo.POSTURA_VIGOR
                ? TipoAviso.JUGADOR_SOPORTE
                : TipoAviso.JUGADOR_ATAQUE;
        String icono = habilidad.getTipo() == Habilidad.Tipo.POSTURA_VIGOR ? "🛡" : "✨";

        actualizarBannerAviso(tipo, icono, resumen);
        escribirLog(icono + " " + resumen,
                tipo == TipoAviso.JUGADOR_SOPORTE ? new Color(74, 222, 128) : DORADO, true);
        refrescar();

        Runnable alTerminar = () -> {
            if (!isDisplayable()) {
                return;
            }
            procesarPostAccionJugador();
        };

        if (habilidad.getTipo() == Habilidad.Tipo.POSTURA_VIGOR) {
            arenaCombate.animarSoporteJugador("🛡 Escudo -60%", habilidad.getNombre(), alTerminar);
        } else if (habilidad.getTipo() == Habilidad.Tipo.TORBELLINO_ETER) {
            int danoMuestra = 0;
            for (Enemigo en : listaVisualEnemigos) {
                int diff = vidasAntes.getOrDefault(en, en.getVida()) - en.getVida();
                if (diff > danoMuestra) {
                    danoMuestra = diff;
                }
            }
            arenaCombate.animarAtaqueJugador(objetivo, Math.max(1, danoMuestra), true,
                    habilidad.getNombre(), true, alTerminar);
        } else {
            int diff = vidasAntes.getOrDefault(objetivo, objetivo.getVida()) - objetivo.getVida();
            arenaCombate.animarAtaqueJugador(objetivo, Math.max(1, diff), false,
                    habilidad.getNombre(), true, alTerminar);
        }
    }

    private void procesarPostAccionJugador() {
        List<Enemigo> sobrevivientes = new ArrayList<>();
        boolean huboCambiosDeVida = false;

        for (Enemigo e : listaVisualEnemigos) {
            if (e.estaVivo()) {
                sobrevivientes.add(e);
                monticulo.actualizar(e);
                huboCambiosDeVida = true;
            } else {
                e.setEstadoSprite(EstadoSprite.MUERTO);
                monticulo.eliminar(e);
                huboCambiosDeVida = true;
                ultimaOperacionHeap = "eliminar() + hundir/subir O(log n)";
                escribirLog("💀 " + e.getNombre() + " ha sido derrotado y eliminado del montículo O(log n).", new Color(167, 139, 250), true);
            }
        }

        listaVisualEnemigos.clear();
        listaVisualEnemigos.addAll(sobrevivientes);
        if (!sobrevivientes.isEmpty()) {
            if (ultimaOperacionHeap == null || !ultimaOperacionHeap.startsWith("eliminar")) {
                ultimaOperacionHeap = "actualizar(sift-up/sift-down) O(log n)";
            }
            // Cada cambio de vida reubica nodos (subir/hundir); la raiz es el nuevo objetivo optimo.
            Enemigo raiz = monticulo.verMax();
            escribirLog("🌳 Pirámide reajustada (subir/hundir): la cima ahora es ★ " + raiz.getNombre()
                    + " (Peligro=" + raiz.getPrioridad() + ", " + monticulo.tamano() + " enemigos).", CIAN, false);
        }

        if (listaVisualEnemigos.isEmpty()) {
            refrescar();
            resultado = Resultado.VICTORIA;
            String resumenVictoria = "HP restante: " + jugador.getVida() + " / " + jugador.getVidaMaxima()
                    + "   ·   Turnos: " + turno;
            arenaCombate.animarVictoria(resumenVictoria, () -> {
                if (!isDisplayable()) {
                    return;
                }
                DialogoNarrativo.mostrar(
                        this,
                        "[ VICTORIA EN COMBATE // ZONA DESPEJADA ]",
                        "¡Nivel superado!",
                        textoVictoria + "\n\n"
                                + "Vitalidad restante: " + jugador.getVida() + " / " + jugador.getVidaMaxima() + " HP.",
                        "Continuar ▸"
                );
                dispose();
            });
            return;
        }

        // Invocaciones: un enemigo que cae al umbral de vida llama refuerzos
        final java.util.Map<Enemigo, Integer> golpesAliados = new java.util.LinkedHashMap<>();
        for (Enemigo invocador : new ArrayList<>(listaVisualEnemigos)) {
            if (!invocador.debeInvocar()) {
                continue;
            }
            List<Enemigo> refuerzos = invocador.invocar();

            // Minijuego: insertar al refuerzo en el montículo (sift-up) bajo presión
            MinijuegosHeap.Resultado mini = MinijuegosHeap.refuerzos(this);
            String efectoMini;
            if (mini == MinijuegosHeap.Resultado.MAL) {
                int cura = invocador.curar((int) Math.round(invocador.getVidaMaxima() * 0.15));
                efectoMini = Historia.RES_REFUERZOS_MAL + " (+" + cura + " HP al jefe)";
            } else {
                double fraccion = mini == MinijuegosHeap.Resultado.PERFECTO ? 0.5 : 0.75;
                for (Enemigo aliado : refuerzos) {
                    int dano = aliado.getVidaMaxima() - (int) Math.round(aliado.getVidaMaxima() * fraccion);
                    golpesAliados.put(aliado, dano);     // se aplica a la vista, con el golpe del Cazador
                }
                efectoMini = mini == MinijuegosHeap.Resultado.PERFECTO
                        ? Historia.RES_REFUERZOS_PERFECTO : Historia.RES_REFUERZOS_BIEN;
            }
            escribirLog("🧩 " + efectoMini, new Color(250, 204, 21), true);
            StringBuilder nombres = new StringBuilder();
            for (Enemigo aliado : refuerzos) {
                listaVisualEnemigos.add(aliado);
                monticulo.insertar(aliado);                 // el heap crece a mitad del combate
                arenaCombate.agregarEnemigo(aliado, invocador);
                invocadosEsteTurno.add(aliado);
                if (nombres.length() > 0) {
                    nombres.append(" y ");
                }
                nombres.append(aliado.getNombre());
            }
            ultimaOperacionHeap = "insertar(sift-up) O(log n)";
            bonoEterOrdenDisponible = true;
            prioridadOrdenada = false;
            GestorSonidos.reproducir(GestorSonidos.Efecto.HABILIDAD_ENEMIGA);
            String aviso = invocador.getNombre() + " llama refuerzos: aparecen " + nombres
                    + ". Atacarán desde el próximo turno.";
            actualizarBannerAviso(TipoAviso.ENEMIGO_HABILIDAD, "⚠", aviso);
            escribirLog("⚠ " + aviso, new Color(192, 132, 252), true);
            escribirLog("El montículo cambió: pulsa «Ordenar por prioridad» para recalcular el objetivo.",
                    TEXTO, false);
        }

        if (huboCambiosDeVida) {
            prioridadOrdenada = false;
            bonoEterOrdenDisponible = true;
        }

        if (golpesAliados.isEmpty()) {
            continuarTrasInvocaciones();
            return;
        }
        // El Cazador se lanza sobre los refuerzos y se ve cuanto daño les hizo tu minijuego
        turnoEnemigosEnCurso = true;
        refrescar();
        if (timerTurnoEnemigos != null && timerTurnoEnemigos.isRunning()) {
            timerTurnoEnemigos.stop();
        }
        timerTurnoEnemigos = new javax.swing.Timer(650, ev ->
                arenaCombate.animarGolpesSecuenciales(new ArrayList<>(golpesAliados.keySet()), aliado -> {
                    int d = golpesAliados.get(aliado);
                    aliado.recibirDano(d);
                    monticulo.actualizar(aliado);
                    escribirLog("⚔ Tu golpe alcanza a " + aliado.getNombre() + ": -" + d + " HP", DORADO, true);
                    refrescar();
                    return d;
                }, this::continuarTrasInvocaciones));
        timerTurnoEnemigos.setRepeats(false);
        timerTurnoEnemigos.start();
    }

    private void continuarTrasInvocaciones() {
        if (!isDisplayable()) {
            return;
        }
        if (enemigoSeleccionado == null || !enemigoSeleccionado.estaVivo()) {
            enemigoSeleccionado = monticulo.verMax();
        }
        // Iniciar fase de contraataques enemigos UNO POR UNO
        iniciarTurnoEnemigosSecuencial();
    }

    private void iniciarTurnoEnemigosSecuencial() {
        turnoEnemigosEnCurso = true;
        // Los enemigos atacan en el orden en que el Heap Sort los extrae (mayor amenaza primero).
        colaAtacantesEnemigos = Monticulo.heapSort(listaVisualEnemigos);
        colaAtacantesEnemigos.removeAll(invocadosEsteTurno);
        if (!colaAtacantesEnemigos.isEmpty()) {
            StringBuilder orden = new StringBuilder();
            for (Enemigo en : colaAtacantesEnemigos) {
                orden.append(orden.length() == 0 ? "" : " > ").append(en.getNombre())
                        .append("(P=").append(en.getPrioridad()).append(")");
            }
            escribirLog("⚡ Orden Heap Sort (atacan del más peligroso al menor): " + orden, CIAN, false);
        }
        indiceAtacanteEnemigo = 0;
        enemigoAtacanteActual = null;
        refrescar();

        programarSiguienteAtaqueEnemigo(360);
    }

    private void programarSiguienteAtaqueEnemigo(int esperaMs) {
        if (timerTurnoEnemigos != null && timerTurnoEnemigos.isRunning()) {
            timerTurnoEnemigos.stop();
        }
        timerTurnoEnemigos = new javax.swing.Timer(esperaMs, e -> ejecutarSiguienteAtaqueEnemigo());
        timerTurnoEnemigos.setRepeats(false);
        timerTurnoEnemigos.start();
    }

    private void ejecutarSiguienteAtaqueEnemigo() {
        if (!isDisplayable()) {
            return;
        }
        if (!jugador.estaVivo()) {
            finalizarTurnoEnemigosSecuencial(true);
            return;
        }

        if (colaAtacantesEnemigos == null || indiceAtacanteEnemigo >= colaAtacantesEnemigos.size()) {
            finalizarTurnoEnemigosSecuencial(false);
            return;
        }

        Enemigo atacante = colaAtacantesEnemigos.get(indiceAtacanteEnemigo);
        indiceAtacanteEnemigo++;

        if (!atacante.estaVivo()) {
            ejecutarSiguienteAtaqueEnemigo();
            return;
        }

        enemigoAtacanteActual = atacante;

        HabilidadEnemiga hab = atacante.getHabilidad();
        int danoBruto;
        boolean usoHabilidad = false;
        String textoAccion;
        HabilidadEnemiga.ResultadoAccionEnemiga res = null;

        if (hab != null) {
            res = hab.actuar(atacante, listaVisualEnemigos);
            danoBruto = res.danoBruto;
            usoHabilidad = res.usoHabilidad;
            textoAccion = res.mensajeAccion;
        } else {
            danoBruto = atacante.getDanoEfectivo();
            textoAccion = atacante.getNombre() + " te ataca";
        }

        // --- Turno de carga: el jefe no hace dano, solo avisa ---
        if (res != null && res.accion == HabilidadEnemiga.Accion.CARGA) {
            actualizarBannerAviso(TipoAviso.ENEMIGO_HABILIDAD, "⚡", textoAccion);
            escribirLog("⚡ " + textoAccion, new Color(251, 191, 36), true);
            arenaCombate.mostrarTextoSobre(atacante, "⚡ ¡CARGANDO!", new Color(251, 191, 36));
            refrescar();
            programarSiguienteAtaqueEnemigo(620);
            return;
        }

        // --- Impacto cargado: minijuego de esquiva ---
        boolean esquivado = false;
        if (res != null && res.accion == HabilidadEnemiga.Accion.IMPACTO_ESQUIVABLE) {
            actualizarBannerAviso(TipoAviso.ENEMIGO_HABILIDAD, "⚠", textoAccion + " — ¡ESQUIVA!");
            esquivado = DialogoEsquiva.mostrar(this, atacante.getNombre(), danoBruto,
                    jugador.getFactorZonaEsquiva());
        }

        if (esquivado) {
            atacante.setExpuesto(true);
            String msg = "¡Esquivas [" + res.nombreHabilidad + "] de " + atacante.getNombre()
                    + "! Queda EXPUESTO: recibirá +50% de daño en tu turno.";
            actualizarBannerAviso(TipoAviso.JUGADOR_SOPORTE, "💨", msg);
            escribirLog("💨 " + msg, new Color(74, 222, 128), true);
            refrescar();
            arenaCombate.animarEsquivaExitosa(atacante, res.nombreHabilidad, () -> {
                if (!isDisplayable()) {
                    return;
                }
                programarSiguienteAtaqueEnemigo(220);
            });
            return;
        }

        int danoReal = jugador.recibirDano(danoBruto);

        String avisoCompleto = textoAccion + " → -" + danoReal + " HP al Cazador"
                + (jugador.getReduccionDanoTurno() > 0 ? " (Escudo -60%)" : "")
                + "  [Tu vida: " + jugador.getVida() + "/" + jugador.getVidaMaxima() + "]";

        if (res != null && res.venenoTurnos > 0 && jugador.estaVivo()) {
            jugador.aplicarVeneno(res.venenoDano, res.venenoTurnos);
            avisoCompleto += "  ☠ ENVENENADO (" + jugador.getVenenoDano() + " HP x " + jugador.getVenenoTurnos() + "t)";
        }

        actualizarBannerAviso(
                usoHabilidad ? TipoAviso.ENEMIGO_HABILIDAD : TipoAviso.ENEMIGO_ATAQUE,
                usoHabilidad ? "⚡" : "💥",
                avisoCompleto
        );
        escribirLog((usoHabilidad ? "⚡ " : "💥 ") + avisoCompleto, ROJO_IMPACTO, true);

        refrescar();

        String nombreAtaque = (usoHabilidad && res != null && res.nombreHabilidad != null)
                ? res.nombreHabilidad
                : "Golpe Feroz";

        arenaCombate.animarAtaqueEnemigo(atacante, danoReal, usoHabilidad, nombreAtaque, () -> {
            if (!isDisplayable()) {
                return;
            }
            if (!jugador.estaVivo()) {
                finalizarTurnoEnemigosSecuencial(true);
            } else {
                programarSiguienteAtaqueEnemigo(160);
            }
        });
    }

    private void finalizarTurnoEnemigosSecuencial(boolean jugadorDerrotado) {
        if (timerTurnoEnemigos != null && timerTurnoEnemigos.isRunning()) {
            timerTurnoEnemigos.stop();
        }

        enemigoAtacanteActual = null;

        if (!jugadorDerrotado && jugador.estaVivo() && jugador.estaEnvenenado()) {
            int dv = jugador.procesarVeneno();
            String mv = "☠ El veneno te consume: -" + dv + " HP"
                    + (jugador.estaEnvenenado() ? " (" + jugador.getVenenoTurnos() + "t restantes)" : " (el veneno se disipa)");
            escribirLog(mv, new Color(132, 204, 22), true);
            actualizarBannerAviso(TipoAviso.ENEMIGO_ATAQUE, "☠", mv);
            arenaCombate.mostrarTextoSobreJugador("☠ -" + dv, new Color(132, 204, 22));
        }

        if (jugadorDerrotado || !jugador.estaVivo()) {
            jugador.setEstadoSprite(EstadoSprite.MUERTO);
            turnoEnemigosEnCurso = true;
            refrescar();
            resultado = Resultado.DERROTA;
            arenaCombate.animarDerrota("El Cazador cayó en el Turno " + turno + "...", () -> {
                if (!isDisplayable()) {
                    return;
                }
                DialogoNarrativo.mostrar(
                        this,
                        "[ SEÑAL DE VIDA PERDIDA // DERROTA ]",
                        "Has caído en combate...",
                        "Los guardianes vacíos superaron tus defensas.\n\n"
                                + "Consejo táctico: usa «Ordenar por prioridad» para identificar "
                                + "al enemigo con mayor amenaza (★) y aprovecha Tajo Vorpal y Guardia de Éter.",
                        "Volver al menú"
                );
                dispose();
            });
            return;
        }

        turnoEnemigosEnCurso = false;
        for (Enemigo e : listaVisualEnemigos) {
            e.limpiarBonosTemporales();
        }
        invocadosEsteTurno.clear();
        jugador.avanzarTurno();
        turno++;

        actualizarBannerAviso(TipoAviso.INFO, "🎯",
                "Tu turno (Turno " + turno + ") — Selecciona objetivo o pulsa «Ordenar por prioridad».");
        refrescar();
    }

    // ---------- Avisos visuales y actualizacion de pantalla ----------

    private void actualizarBannerAviso(TipoAviso tipo, String icono, String mensaje) {
        lblIconoAviso.setText(icono);
        lblTextoAviso.setText(mensaje);

        switch (tipo) {
            case JUGADOR_ATAQUE:
                panelBannerAviso.setBackground(new Color(45, 36, 16));
                panelBannerAviso.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(DORADO, 2),
                        BorderFactory.createEmptyBorder(12, 18, 12, 18)
                ));
                lblIconoAviso.setForeground(DORADO);
                lblTextoAviso.setForeground(new Color(254, 243, 199));
                break;
            case JUGADOR_SOPORTE:
                panelBannerAviso.setBackground(new Color(14, 48, 36));
                panelBannerAviso.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(74, 222, 128), 2),
                        BorderFactory.createEmptyBorder(12, 18, 12, 18)
                ));
                lblIconoAviso.setForeground(new Color(74, 222, 128));
                lblTextoAviso.setForeground(new Color(220, 252, 231));
                break;
            case ENEMIGO_ATAQUE:
                panelBannerAviso.setBackground(new Color(68, 18, 28));
                panelBannerAviso.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ROJO_IMPACTO, 2),
                        BorderFactory.createEmptyBorder(12, 18, 12, 18)
                ));
                lblIconoAviso.setForeground(ROJO_IMPACTO);
                lblTextoAviso.setForeground(new Color(254, 226, 226));
                break;
            case ENEMIGO_HABILIDAD:
                panelBannerAviso.setBackground(new Color(76, 24, 16));
                panelBannerAviso.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(251, 146, 60), 2),
                        BorderFactory.createEmptyBorder(12, 18, 12, 18)
                ));
                lblIconoAviso.setForeground(new Color(251, 146, 60));
                lblTextoAviso.setForeground(new Color(255, 237, 213));
                break;
            case INFO:
            default:
                panelBannerAviso.setBackground(new Color(20, 32, 66));
                panelBannerAviso.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(CIAN, 2),
                        BorderFactory.createEmptyBorder(12, 18, 12, 18)
                ));
                lblIconoAviso.setForeground(CIAN);
                lblTextoAviso.setForeground(Color.WHITE);
                break;
        }
    }

    private void refrescar() {
        lblTurno.setText("TURNO " + turno + (turnoEnemigosEnCurso ? "  [FASE ENEMIGA]" : "  [TU TURNO]"));

        if (prioridadOrdenada) {
            lblEstadoOrden.setText("✔ Sincronía Heap activa (+25% daño a raíz ★)");
            lblEstadoOrden.setForeground(new Color(74, 222, 128));
        } else {
            lblEstadoOrden.setText("⚠ Heap reajustado — Pulsa «Ordenar [O]» (+25% daño ★)");
            lblEstadoOrden.setForeground(new Color(251, 191, 36));
        }

        barraJugador.setMaximum(jugador.getVidaMaxima());
        barraJugador.setValue(jugador.getVida());
        barraJugador.setString("Vida " + jugador.getVida() + "/" + jugador.getVidaMaxima());

        barraEter.setMaximum(jugador.getEterMaxima());
        barraEter.setValue(jugador.getEter());
        barraEter.setString("Éter " + jugador.getEter() + "/" + jugador.getEterMaxima());

        String buff = "";
        if (jugador.getReduccionDanoTurno() > 0) {
            buff = "🛡 Escudo activo (-60% daño)";
        }
        if (jugador.estaEnvenenado()) {
            buff += (buff.isEmpty() ? "" : "   ") + "☠ Envenenado: -" + jugador.getVenenoDano()
                    + " HP/turno (" + jugador.getVenenoTurnos() + "t)";
        }
        lblBuffJugador.setText(buff);

        boolean libre = !turnoEnemigosEnCurso;
        botonOrdenar.setEnabled(libre);

        Enemigo obj = obtenerObjetivoValido();
        String nombreObj = obj != null ? obj.getNombre().split(" ")[0] : "Objetivo";
        boolean syncObj = prioridadOrdenada && obj != null && obj == monticulo.verMax();
        int dmgMostrar = syncObj ? (int) Math.round(jugador.getDano() * 1.25) : jugador.getDano();
        botonAtaqueBasico.setText("<html><center>⚔ [1] Ataque Básico (" + dmgMostrar
                + (syncObj ? " ★" : "") + ")<br>"
                + "<small>A: " + nombreObj + " (+10 Éter)</small></center></html>");
        botonAtaqueBasico.setEnabled(libre);

        List<Habilidad> habs = jugador.getHabilidades();
        for (int i = 0; i < habs.size(); i++) {
            Habilidad h = habs.get(i);
            JButton btn = botonesHabilidades.get(i);
            String estadoCd = h.getEnfriamientoRestante() > 0
                    ? "CD: " + h.getEnfriamientoRestante() + "t"
                    : h.getCostoEter() + " Éter";
            btn.setText("<html><center>[" + (i + 2) + "] " + h.getNombre() + "<br><small>" + estadoCd + "</small></center></html>");
            btn.setEnabled(libre && h.estaDisponible(jugador.getEter()));
        }

        List<Mejora> reliquias = jugador.getMejoras();
        if (reliquias.isEmpty()) {
            lblReliquias.setText("Reliquias: 0");
            lblReliquias.setToolTipText("Aún no has equipado reliquias.");
        } else {
            lblReliquias.setText("✦ Reliquias: " + reliquias.size());
            StringBuilder tip = new StringBuilder("<html><body style='width:280px'><b>Reliquias equipadas:</b><br>");
            for (Mejora m : reliquias) {
                tip.append("• ").append(m.getNombre()).append("<br>");
            }
            tip.append("</body></html>");
            lblReliquias.setToolTipText(tip.toString());
        }
        refrescarBotonSfx();

        Enemigo prio = (prioridadOrdenada && !listaVisualEnemigos.isEmpty()) ? listaVisualEnemigos.get(0) : null;
        arenaCombate.actualizarReferencias(enemigoSeleccionado, prio);

        actualizarColaAmenaza();

        panelMonticuloVivo.mostrarMonticuloVivo(monticulo, ultimaOperacionHeap);

        refrescarTarjetasSolo();
    }

    /** Actualizacion ligera al cambiar unicamente el enemigo seleccionado. */
    private void refrescarSeleccion() {
        Enemigo obj = obtenerObjetivoValido();
        String nombreObj = obj != null ? obj.getNombre().split(" ")[0] : "Objetivo";
        boolean syncObj = prioridadOrdenada && obj != null && obj == monticulo.verMax();
        int dmgMostrar = syncObj ? (int) Math.round(jugador.getDano() * 1.25) : jugador.getDano();
        botonAtaqueBasico.setText("<html><center>⚔ [1] Ataque Básico (" + dmgMostrar
                + (syncObj ? " ★" : "") + ")<br>"
                + "<small>A: " + nombreObj + " (+10 Éter)</small></center></html>");
        Enemigo prio = (prioridadOrdenada && !listaVisualEnemigos.isEmpty()) ? listaVisualEnemigos.get(0) : null;
        arenaCombate.actualizarReferencias(enemigoSeleccionado, prio);
        refrescarTarjetasSolo();
    }

    /** Cola de amenaza: Heap Sort sobre el estado ACTUAL; es el orden real de ataque y de Torbellino. */
    private void actualizarColaAmenaza() {
        panelCola.removeAll();
        List<Enemigo> cola = Monticulo.heapSort(listaVisualEnemigos);
        for (int i = 0; i < cola.size(); i++) {
            Enemigo e = cola.get(i);
            JLabel chip = new JLabel((i == 0 ? "★ " : "") + "#" + (i + 1) + " " + e.getNombre()
                    + " · P" + e.getPrioridad() + (i < 3 ? " ⚡" : ""));
            chip.setOpaque(true);
            chip.setFont(new Font("SansSerif", Font.BOLD, 12));
            chip.setBackground(i == 0 ? new Color(245, 212, 118) : i < 3 ? new Color(14, 116, 144) : new Color(51, 65, 85));
            chip.setForeground(i == 0 ? new Color(30, 20, 0) : Color.WHITE);
            chip.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
            panelCola.add(chip);
        }
        panelCola.revalidate();
        panelCola.repaint();
    }

    private void refrescarTarjetasSolo() {
        panelEnemigos.removeAll();
        for (int i = 0; i < listaVisualEnemigos.size(); i++) {
            Enemigo e = listaVisualEnemigos.get(i);
            boolean esPrioritario = prioridadOrdenada && (i == 0);
            boolean esSeleccionado = (e == enemigoSeleccionado);
            boolean estaAtacando = (e == enemigoAtacanteActual);
            panelEnemigos.add(crearTarjeta(e, esPrioritario, esSeleccionado, estaAtacando));
            panelEnemigos.add(Box.createVerticalStrut(8));
        }
        panelEnemigos.revalidate();
        panelEnemigos.repaint();
    }

    private void escribirLog(String texto, Color color, boolean negrita) {
        StyledDocument doc = areaLog.getStyledDocument();
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setForeground(attrs, color);
        StyleConstants.setBold(attrs, negrita);
        StyleConstants.setFontFamily(attrs, "SansSerif");
        StyleConstants.setFontSize(attrs, 15);
        try {
            doc.insertString(doc.getLength(), texto + "\n", attrs);
            areaLog.setCaretPosition(doc.getLength());
        } catch (BadLocationException ignored) {
        }
    }

    private void refrescarBotonSfx() {
        boolean activo = GestorSonidos.estaActivo();
        btnSfxToggle.setText(activo ? "🔊 SFX: ON" : "🔇 SFX: OFF");
        btnSfxToggle.setForeground(activo ? Color.WHITE : EstilosUI.TEXTO_TENUE);
    }

    private void registrarAtajosTeclado(JPanel raiz) {
        raiz.setFocusTraversalKeysEnabled(false);
        InputMap im = raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = raiz.getActionMap();

        im.put(KeyStroke.getKeyStroke('1'), "ataque1");
        am.put("ataque1", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (botonAtaqueBasico.isEnabled()) {
                    ejecutarAtaqueBasico();
                }
            }
        });

        List<Habilidad> habs = jugador.getHabilidades();
        for (int i = 0; i < habs.size() && i < botonesHabilidades.size(); i++) {
            final int idx = i;
            char tecla = (char) ('2' + i);
            String key = "hab_" + idx;
            im.put(KeyStroke.getKeyStroke(tecla), key);
            am.put(key, new AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (botonesHabilidades.get(idx).isEnabled()) {
                        ejecutarHabilidadJugador(habs.get(idx));
                    }
                }
            });
        }

        im.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_O, 0), "ordenar");
        am.put("ordenar", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (botonOrdenar.isEnabled()) {
                    abrirVentanaOrdenamiento();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_SPACE, 0), "saltarFinal");
        am.put("saltarFinal", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                arenaCombate.intentarSaltarFinal();
            }
        });

        im.put(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_TAB, 0), "siguienteObjetivo");
        am.put("siguienteObjetivo", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (turnoEnemigosEnCurso || listaVisualEnemigos.isEmpty()) {
                    return;
                }
                int idx = listaVisualEnemigos.indexOf(enemigoSeleccionado);
                for (int step = 1; step <= listaVisualEnemigos.size(); step++) {
                    Enemigo cand = listaVisualEnemigos.get((idx + step) % listaVisualEnemigos.size());
                    if (cand.estaVivo()) {
                        enemigoSeleccionado = cand;
                        refrescarSeleccion();
                        break;
                    }
                }
            }
        });
    }

    private static javax.swing.border.Border titulado(String titulo) {
        javax.swing.border.TitledBorder borde = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 100)), titulo);
        borde.setTitleColor(DORADO);
        borde.setTitleFont(new Font("SansSerif", Font.BOLD, 13));
        return borde;
    }

    private static void estilizarBoton(JButton boton, Color fondo) {
        Color hover = new Color(
                Math.min(255, fondo.getRed() + 26),
                Math.min(255, fondo.getGreen() + 26),
                Math.min(255, fondo.getBlue() + 26)
        );
        EstilosUI.estilizarBotonExistente(boton, fondo, hover, new Color(56, 189, 248, 150));
    }
}
