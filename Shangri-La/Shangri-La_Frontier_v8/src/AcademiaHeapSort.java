import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Academia y Simulador Interactivo de Heap Sort accesible desde el menu principal.
 * Explica el algoritmo con lenguaje claro y natural, permite simularlo paso a paso
 * con datos propios o de niveles del juego, y ofrece practica libre en los minijuegos.
 */
public class AcademiaHeapSort extends JDialog {

    private static final Color FONDO = EstilosUI.FONDO_NOCHE;
    private static final Color PANEL = EstilosUI.FONDO_PANEL;
    private static final Color TARJETA = EstilosUI.FONDO_TARJETA;
    private static final Color DORADO = EstilosUI.DORADO;
    private static final Color CIAN = EstilosUI.CIAN;
    private static final Color ESMERALDA = EstilosUI.ESMERALDA;
    private static final Color TEXTO = EstilosUI.TEXTO_CLARO;

    private final PanelVisualHeap panelSimulador = new PanelVisualHeap();
    private final JList<String> listaCodigo = new JList<>(Monticulo.PSEUDOCODIGO_HEAP_SORT);
    private final JTextArea areaExplicacionSim = new JTextArea();
    private final JLabel lblProgresoSim = new JLabel("Paso 0 / 0");
    private final JTextField txtCustom = new JTextField("45, 92, 18, 76, 60, 33, 84");

    private List<PasoOrdenamiento> pasosSim = new ArrayList<>();
    private int idxSim = 0;
    private boolean reproduciendo = false;
    private boolean rapido = false;
    private javax.swing.Timer timerSim;

    private final JButton btnPlay = new JButton("▶ Reproducir");
    private final JButton btnVel = new JButton("⚡ 1x");
    private final JButton btnAnt = new JButton("◀ Paso");
    private final JButton btnSig = new JButton("Paso ▶");

    private AcademiaHeapSort(Window dueno) {
        super(dueno, "Academia Heap Sort — Aprende y Simula", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Rectangle limites = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setBounds(limites);
        setMinimumSize(new Dimension(1024, 700));
        setResizable(true);

        JPanel raiz = new JPanel(new BorderLayout(10, 8));
        raiz.setBackground(FONDO);
        raiz.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        raiz.add(crearCabecera(), BorderLayout.NORTH);

        JTabbedPane pestanas = crearPestanas();
        raiz.add(pestanas, BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pie.setOpaque(false);
        JButton btnCerrar = EstilosUI.crearBoton("Volver al menú", new Color(45, 58, 92),
                new Color(62, 78, 118), new Color(100, 116, 139));
        btnCerrar.setPreferredSize(new Dimension(170, 36));
        btnCerrar.addActionListener(e -> dispose());
        pie.add(btnCerrar);
        raiz.add(pie, BorderLayout.SOUTH);

        setContentPane(raiz);

        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        cargarPresetPatios();
    }

    public static void mostrar(Window dueno) {
        new AcademiaHeapSort(dueno).setVisible(true);
    }

    @Override
    public void dispose() {
        detenerReproduccion();
        super.dispose();
    }

    private JPanel crearCabecera() {
        JPanel p = new JPanel(new BorderLayout(12, 2));
        p.setBackground(PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 120), 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));

        JLabel badge = new JLabel("[ GUÍA INTERACTIVA // APRENDE HEAP SORT DE FORMA FÁCIL ]");
        badge.setFont(new Font("Monospaced", Font.BOLD, 12));
        badge.setForeground(CIAN);

        JLabel titulo = new JLabel("Academia Heap Sort — Shangri-La Frontier");
        titulo.setFont(new Font("Serif", Font.BOLD, 22));
        titulo.setForeground(DORADO);

        JPanel izq = new JPanel(new GridLayout(2, 1, 0, 2));
        izq.setOpaque(false);
        izq.add(badge);
        izq.add(titulo);

        JLabel resumen = new JLabel("<html><div style='text-align:right'>Siempre rápido: <b>O(n log n)</b><br>"
                + "Sin copias extra: <b>O(1)</b></div></html>");
        resumen.setFont(new Font("Monospaced", Font.PLAIN, 12));
        resumen.setForeground(ESMERALDA);

        p.add(izq, BorderLayout.WEST);
        p.add(resumen, BorderLayout.EAST);
        return p;
    }

    private JTabbedPane crearPestanas() {
        UIManager.put("TabbedPane.contentAreaColor", FONDO);
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 14));
        tabs.setBackground(PANEL);
        tabs.setForeground(TEXTO);

        tabs.addTab("📘 1. Entiende Heap Sort Fácil", crearTabTeoria());
        tabs.addTab("⚙ 2. Simulador Paso a Paso", crearTabSimulador());
        tabs.addTab("🎮 3. Practica con Minijuegos", crearTabDojo());
        return tabs;
    }

    // ================== TAB 1: TEORIA EN LENGUAJE NATURAL ==================

    private JPanel crearTabTeoria() {
        JPanel grid = new JPanel(new GridLayout(2, 2, 14, 14));
        grid.setBackground(FONDO);
        grid.setBorder(BorderFactory.createEmptyBorder(14, 6, 8, 6));

        grid.add(tarjetaTeoria(
                "1. ¿Qué es un Montículo (una pirámide de prioridades)?",
                CIAN,
                "Imagina una pirámide donde el más peligroso (o el número más grande) SIEMPRE va arriba del todo.\n\n"
                        + "• Cada elemento puede tener máximo 2 debajo (hijo izquierdo y derecho).\n"
                        + "• Regla de oro: el de arriba siempre es mayor o igual que los dos de abajo.\n"
                        + "• Ejemplo simple: si llegan con peligro [30, 80, 50], el 80 sube a la cima porque es mayor que 30 y 50.\n\n"
                        + "Dentro de la lista por posición i:\n"
                        + "  Su padre arriba está en (i − 1) / 2   ·   Sus hijos abajo están en 2·i + 1 y 2·i + 2."
        ));

        grid.add(tarjetaTeoria(
                "2. Paso 1: Armar la pirámide desde abajo",
                DORADO,
                "Cuando los enemigos llegan desordenados, primero acomodamos la pirámide empezando desde abajo hacia la cima:\n\n"
                        + "• Los últimos de la fila no tienen hijos debajo, así que empezamos por el último padre.\n"
                        + "• Si alguno de sus dos hijos es mayor que él, cambian de lugar.\n"
                        + "• Al elemento que bajó lo seguimos comparando hasta que quede en su sitio ('hundir').\n\n"
                        + "Al terminar este paso, el enemigo más peligroso ya quedó en la cima [0]."
        ));

        grid.add(tarjetaTeoria(
                "3. Paso 2: Sacar al mayor y ordenar toda la fila",
                ESMERALDA,
                "Ya con el más grande en la cima, ordenar toda la fila es repetir un truco simple:\n\n"
                        + "1) Tomamos al de la cima [0] y lo mandamos al final como 'ya ordenado'.\n"
                        + "2) Subimos a la cima al último elemento que quedaba sin ordenar.\n"
                        + "3) Lo hundimos para que el siguiente mayor suba a la cima.\n"
                        + "4) Repetimos hasta que todos queden ordenados de mayor a menor.\n\n"
                        + "Ventaja: siempre es rápido (O(n log n)) y ordena sobre la misma lista sin gastar memoria extra."
        ));

        grid.add(tarjetaTeoria(
                "4. ¿Cómo se usa en este juego (Shangri-La Frontier)?",
                EstilosUI.VIOLETA,
                "En este juego basado en Shangri-La Frontier, Heap Sort dirige cada decisión táctica:\n\n"
                        + "• Cada enemigo tiene un nivel de Peligro (P) según su daño y su vida restante.\n"
                        + "• Botón «Ordenar por prioridad [O]»: en tu primer combate te guía paso a paso por el algoritmo y te da +25% de daño contra el #1 (★).\n"
                        + "• Turnos y ataques: los enemigos atacan y reciben «Torbellino» en el orden que saca Heap Sort.\n"
                        + "• Pestaña «Montículo Vivo» y minijuegos: ves la pirámide cambiar en vivo al herir enemigos o recibir refuerzos."
        ));

        return grid;
    }

    private JPanel tarjetaTeoria(String titulo, Color acento, String cuerpo) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(TARJETA);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 145), 1),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));

        JLabel lblTit = new JLabel(titulo);
        lblTit.setFont(new Font("Serif", Font.BOLD, 19));
        lblTit.setForeground(acento);

        JTextArea area = new JTextArea(cuerpo);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setFont(new Font("SansSerif", Font.PLAIN, 15));
        area.setForeground(TEXTO);

        card.add(lblTit, BorderLayout.NORTH);
        card.add(area, BorderLayout.CENTER);
        return card;
    }

    // ================== TAB 2: SIMULADOR ==================

    private JPanel crearTabSimulador() {
        JPanel cont = new JPanel(new BorderLayout(8, 8));
        cont.setBackground(FONDO);
        cont.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));

        // Barra superior de datos de prueba
        JPanel barraDatos = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        barraDatos.setBackground(PANEL);
        barraDatos.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 90)),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));

        JButton btnPatios = botonMini("Nivel 1: Patios (6)");
        btnPatios.addActionListener(e -> cargarPresetPatios());
        JButton btnMuelles = botonMini("Nivel 4: Muelles (5)");
        btnMuelles.addActionListener(e -> cargarEnemigos(Niveles.nivel4()));
        JButton btnRand = botonMini("Al azar (7)");
        btnRand.addActionListener(e -> cargarAleatorios(7));
        JButton btnPeor = botonMini("Menor a mayor (7)");
        btnPeor.addActionListener(e -> cargarNumeros(new int[]{12, 24, 38, 51, 67, 79, 95}));

        txtCustom.setPreferredSize(new Dimension(210, 30));
        txtCustom.setFont(new Font("Monospaced", Font.BOLD, 12));
        txtCustom.setBackground(new Color(10, 14, 30));
        txtCustom.setForeground(DORADO);
        txtCustom.setCaretColor(Color.WHITE);
        txtCustom.setBorder(BorderFactory.createLineBorder(new Color(56, 189, 248, 120)));

        JButton btnCustom = botonMini("Probar números");
        btnCustom.addActionListener(e -> cargarDesdeTexto());

        barraDatos.add(new JLabel("Elige un ejemplo:"));
        barraDatos.add(btnPatios);
        barraDatos.add(btnMuelles);
        barraDatos.add(btnRand);
        barraDatos.add(btnPeor);
        barraDatos.add(Box.createHorizontalStrut(8));
        barraDatos.add(new JLabel("O escribe los tuyos:"));
        barraDatos.add(txtCustom);
        barraDatos.add(btnCustom);
        for (Component c : barraDatos.getComponents()) {
            if (c instanceof JLabel) {
                c.setForeground(DORADO);
                c.setFont(new Font("SansSerif", Font.BOLD, 12));
            }
        }

        // Centro: visualizador amplio + panel explicativo de codigo
        JPanel centro = new JPanel(new BorderLayout(10, 0));
        centro.setOpaque(false);
        centro.add(panelSimulador, BorderLayout.CENTER);
        centro.add(crearPanelCodigoSim(), BorderLayout.EAST);

        // Barra inferior de reproduccion
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        controles.setOpaque(false);

        JButton btnIni = botonCtrl("⏮ Inicio", new Color(36, 48, 82), 108);
        btnIni.addActionListener(e -> { detenerReproduccion(); mostrarPasoSim(0); });

        estilizarCtrl(btnAnt, new Color(36, 48, 82), 102);
        btnAnt.addActionListener(e -> { detenerReproduccion(); mostrarPasoSim(idxSim - 1); });

        estilizarCtrl(btnPlay, new Color(21, 128, 61), 146);
        btnPlay.addActionListener(e -> alternarPlaySim());

        estilizarCtrl(btnSig, new Color(36, 48, 82), 102);
        btnSig.addActionListener(e -> { detenerReproduccion(); mostrarPasoSim(idxSim + 1); });

        JButton btnFin = botonCtrl("⏩ Final", new Color(30, 64, 175), 108);
        btnFin.addActionListener(e -> { detenerReproduccion(); mostrarPasoSim(pasosSim.size() - 1); });

        estilizarCtrl(btnVel, new Color(51, 65, 85), 86);
        btnVel.addActionListener(e -> {
            rapido = !rapido;
            btnVel.setText(rapido ? "⚡ 2x" : "⚡ 1x");
            if (timerSim != null) {
                timerSim.setDelay(rapido ? 170 : 380);
            }
        });

        lblProgresoSim.setFont(new Font("Monospaced", Font.BOLD, 13));
        lblProgresoSim.setForeground(CIAN);

        controles.add(btnIni);
        controles.add(btnAnt);
        controles.add(btnPlay);
        controles.add(btnSig);
        controles.add(btnFin);
        controles.add(btnVel);
        controles.add(Box.createHorizontalStrut(10));
        controles.add(lblProgresoSim);

        cont.add(barraDatos, BorderLayout.NORTH);
        cont.add(centro, BorderLayout.CENTER);
        cont.add(controles, BorderLayout.SOUTH);
        return cont;
    }

    private JPanel crearPanelCodigoSim() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(PANEL);
        p.setPreferredSize(new Dimension(320, 100));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 110)),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JLabel tit = new JLabel("Paso actual del algoritmo");
        tit.setFont(new Font("SansSerif", Font.BOLD, 14));
        tit.setForeground(DORADO);

        listaCodigo.setFont(new Font("Monospaced", Font.PLAIN, 11));
        listaCodigo.setBackground(new Color(9, 13, 28));
        listaCodigo.setForeground(new Color(203, 213, 225));
        listaCodigo.setSelectionBackground(new Color(14, 116, 144));
        listaCodigo.setSelectionForeground(DORADO);
        listaCodigo.setFixedCellHeight(24);

        JPanel panelSimple = new JPanel(new BorderLayout(0, 4));
        panelSimple.setBackground(new Color(10, 15, 34));
        panelSimple.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 90)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        JLabel lblTipTit = new JLabel("💡 En palabras simples:");
        lblTipTit.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTipTit.setForeground(CIAN);

        areaExplicacionSim.setEditable(false);
        areaExplicacionSim.setLineWrap(true);
        areaExplicacionSim.setWrapStyleWord(true);
        areaExplicacionSim.setOpaque(false);
        areaExplicacionSim.setRows(4);
        areaExplicacionSim.setFont(new Font("SansSerif", Font.PLAIN, 12));
        areaExplicacionSim.setForeground(new Color(226, 232, 240));
        areaExplicacionSim.setText("Pulsa ▶ Reproducir o Paso ▶ para ver qué hace cada línea del algoritmo.");

        panelSimple.add(lblTipTit, BorderLayout.NORTH);
        panelSimple.add(areaExplicacionSim, BorderLayout.CENTER);

        p.add(tit, BorderLayout.NORTH);
        p.add(new JScrollPane(listaCodigo), BorderLayout.CENTER);
        p.add(panelSimple, BorderLayout.SOUTH);
        return p;
    }

    private void cargarPresetPatios() {
        cargarEnemigos(Niveles.nivel1());
    }

    private void cargarAleatorios(int cantidad) {
        Random rnd = new Random();
        int[] vals = new int[cantidad];
        for (int i = 0; i < cantidad; i++) {
            vals[i] = 15 + rnd.nextInt(85);
        }
        cargarNumeros(vals);
    }

    private void cargarDesdeTexto() {
        String[] partes = txtCustom.getText().split("[,;\\s]+");
        List<Integer> nums = new ArrayList<>();
        for (String s : partes) {
            if (s.trim().isEmpty()) continue;
            try {
                nums.add(Integer.parseInt(s.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        if (nums.isEmpty()) {
            cargarAleatorios(6);
            return;
        }
        if (nums.size() > 11) {
            nums = nums.subList(0, 11);
        }
        int[] arr = new int[nums.size()];
        for (int i = 0; i < nums.size(); i++) arr[i] = nums.get(i);
        cargarNumeros(arr);
    }

    private void cargarNumeros(int[] vals) {
        List<Enemigo> lista = new ArrayList<>();
        for (int i = 0; i < vals.length; i++) {
            final int p = vals[i];
            lista.add(new Enemigo("Nodo " + (char) ('A' + i), 100, Math.max(1, p / 8)) {
                @Override
                public int getPrioridad() {
                    return p;
                }
            });
        }
        cargarEnemigos(lista);
    }

    private void cargarEnemigos(List<Enemigo> lista) {
        detenerReproduccion();
        pasosSim = Monticulo.generarPasosHeapSort(lista);
        mostrarPasoSim(0);
    }

    private void mostrarPasoSim(int idx) {
        if (pasosSim.isEmpty()) {
            return;
        }
        idxSim = Math.max(0, Math.min(pasosSim.size() - 1, idx));
        PasoOrdenamiento paso = pasosSim.get(idxSim);
        panelSimulador.mostrarPaso(paso, idxSim + 1, pasosSim.size());
        lblProgresoSim.setText("Paso " + (idxSim + 1) + " / " + pasosSim.size());

        int linea = paso.getLineaCodigo();
        if (linea >= 0 && linea < listaCodigo.getModel().getSize()) {
            listaCodigo.setSelectedIndex(linea);
            listaCodigo.ensureIndexIsVisible(linea);
            if (linea < Monticulo.EXPLICACION_LINEA_HEAP_SORT.length) {
                areaExplicacionSim.setText(Monticulo.EXPLICACION_LINEA_HEAP_SORT[linea]);
            }
        } else {
            listaCodigo.clearSelection();
        }
        btnAnt.setEnabled(idxSim > 0);
        btnSig.setEnabled(idxSim < pasosSim.size() - 1);
        if (idxSim >= pasosSim.size() - 1) {
            detenerReproduccion();
        }
    }

    private void alternarPlaySim() {
        if (reproduciendo) {
            detenerReproduccion();
            return;
        }
        if (idxSim >= pasosSim.size() - 1) {
            mostrarPasoSim(0);
        }
        reproduciendo = true;
        btnPlay.setText("⏸ Pausar");
        timerSim = new javax.swing.Timer(rapido ? 170 : 380, e -> {
            if (idxSim + 1 < pasosSim.size()) {
                mostrarPasoSim(idxSim + 1);
            } else {
                detenerReproduccion();
            }
        });
        timerSim.start();
    }

    private void detenerReproduccion() {
        reproduciendo = false;
        if (timerSim != null && timerSim.isRunning()) {
            timerSim.stop();
        }
        btnPlay.setText("▶ Reproducir");
    }

    // ================== TAB 3: DOJO DE MINIJUEGOS ==================

    private JPanel crearTabDojo() {
        JPanel p = new JPanel(new GridLayout(2, 2, 14, 14));
        p.setBackground(FONDO);
        p.setBorder(BorderFactory.createEmptyBorder(14, 6, 8, 6));

        p.add(tarjetaDojo(
                "1. Hundir un elemento (Bajar en la pirámide)",
                "Aprenderás qué pasa cuando se quita el elemento de arriba",
                "Al retirar el máximo de la cima, subimos al último de la fila para reemplazarlo. "
                        + "Tu misión es bajarlo eligiendo siempre al hijo MAYOR hasta que todo quede en orden.",
                CIAN,
                () -> MinijuegosHeap.campamento(this)
        ));
        p.add(tarjetaDojo(
                "2. Ordenar todo con Heap Sort",
                "Aprenderás el ordenamiento completo paso a paso",
                "Saca al más grande de la cima hacia el final de la fila y vuelve a acomodar "
                        + "la pirámide hasta que todos los objetos queden ordenados de mayor a menor.",
                DORADO,
                () -> MinijuegosHeap.botin(this)
        ));
        p.add(tarjetaDojo(
                "3. Armar la pirámide desde cero",
                "Aprenderás a convertir datos desordenados en un montículo",
                "Tienes 7 runas desordenadas. Intercambia padres con hijos en pocos movimientos "
                        + "hasta lograr que cada elemento de arriba sea mayor que sus hijos.",
                EstilosUI.VIOLETA,
                () -> MinijuegosHeap.puertaTumba(this)
        ));
        p.add(tarjetaDojo(
                "4. Subir un elemento nuevo (Refuerzos)",
                "Aprenderás qué ocurre cuando entra alguien nuevo",
                "Un refuerzo entra al final de la pirámide. Compáralo contra su padre y hazlo "
                        + "subir rápido hasta que encuentre su posición correcta.",
                ESMERALDA,
                () -> MinijuegosHeap.refuerzos(this)
        ));
        return p;
    }

    private JPanel tarjetaDojo(String titulo, String op, String desc, Color acento,
                               java.util.function.Supplier<MinijuegosHeap.Resultado> lanzador) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(TARJETA);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 150), 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        JLabel lblOp = new JLabel(op);
        lblOp.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblOp.setForeground(acento);

        JLabel lblTit = new JLabel(titulo);
        lblTit.setFont(new Font("Serif", Font.BOLD, 20));
        lblTit.setForeground(Color.WHITE);

        JPanel sup = new JPanel(new GridLayout(2, 1, 0, 2));
        sup.setOpaque(false);
        sup.add(lblOp);
        sup.add(lblTit);

        JTextArea area = new JTextArea(desc);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setFont(new Font("SansSerif", Font.PLAIN, 15));
        area.setForeground(new Color(203, 213, 225));

        JLabel lblUltimo = new JLabel("Sin intentar aún");
        lblUltimo.setFont(new Font("Monospaced", Font.BOLD, 12));
        lblUltimo.setForeground(new Color(148, 163, 184));

        JButton btn = EstilosUI.crearBoton("Practicar ahora ▸", new Color(28, 42, 82),
                new Color(42, 64, 120), acento);
        btn.setPreferredSize(new Dimension(180, 38));
        btn.addActionListener(e -> {
            MinijuegosHeap.Resultado r = lanzador.get();
            lblUltimo.setText("Último resultado: " + r.name());
            lblUltimo.setForeground(r == MinijuegosHeap.Resultado.PERFECTO ? ESMERALDA
                    : (r == MinijuegosHeap.Resultado.BIEN ? DORADO : EstilosUI.CARMESI));
        });

        JPanel inf = new JPanel(new BorderLayout(8, 0));
        inf.setOpaque(false);
        inf.add(lblUltimo, BorderLayout.WEST);
        inf.add(btn, BorderLayout.EAST);

        card.add(sup, BorderLayout.NORTH);
        card.add(area, BorderLayout.CENTER);
        card.add(inf, BorderLayout.SOUTH);
        return card;
    }

    private JButton botonMini(String txt) {
        JButton b = EstilosUI.crearBoton(txt, new Color(28, 42, 82), new Color(44, 66, 124),
                new Color(56, 189, 248, 130));
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setPreferredSize(new Dimension(132, 30));
        return b;
    }

    private JButton botonCtrl(String txt, Color fondo, int ancho) {
        JButton b = new JButton(txt);
        estilizarCtrl(b, fondo, ancho);
        return b;
    }

    private void estilizarCtrl(JButton b, Color fondo, int ancho) {
        Color hover = new Color(Math.min(255, fondo.getRed() + 26),
                Math.min(255, fondo.getGreen() + 26),
                Math.min(255, fondo.getBlue() + 26));
        EstilosUI.estilizarBotonExistente(b, fondo, hover, new Color(56, 189, 248, 140));
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setPreferredSize(new Dimension(ancho, 36));
    }
}
