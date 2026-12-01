import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * Minijuegos interactivos para PRACTICAR el Heap Sort. El resultado de cada uno
 * cambia la aventura (para bien o para mal):
 *
 *   - campamento()  : hundir la raiz (heapify / sift-down)          -> curacion o desgaste
 *   - botin()       : Heap Sort completo (extraer el maximo x3)     -> mejoras extra u ocultas
 *   - puertaTumba() : construir el monticulo (Floyd, intercambios)  -> Wethermon debil o furioso
 *   - refuerzos()   : insertar y subir (sift-up) bajo presion       -> aliados del jefe debiles o jefe curado
 *
 * La logica pura (esMaxHeap, hijoMayor, swapsFloyd...) esta separada de la interfaz
 * para poder probarla sin ventanas.
 */
public final class MinijuegosHeap {

    private MinijuegosHeap() {
    }

    public enum Resultado { PERFECTO, BIEN, MAL }

    enum Modo { CAMPAMENTO, BOTIN, PUERTA, REFUERZOS }

    /** Solo para pruebas automaticas: si no es null, no se abre ninguna ventana. */
    public static Resultado forzado = null;

    // ------------------------------------------------------------------
    // API publica
    // ------------------------------------------------------------------

    public static Resultado campamento(Window dueno) {
        return abrir(dueno, Modo.CAMPAMENTO);
    }

    public static Resultado botin(Window dueno) {
        return abrir(dueno, Modo.BOTIN);
    }

    public static Resultado puertaTumba(Window dueno) {
        return abrir(dueno, Modo.PUERTA);
    }

    public static Resultado refuerzos(Window dueno) {
        return abrir(dueno, Modo.REFUERZOS);
    }

    private static Resultado abrir(Window dueno, Modo modo) {
        if (forzado != null) {
            return forzado;
        }
        Dialogo d = new Dialogo(dueno, modo, new Random());
        d.setVisible(true);
        return d.resultado;
    }

    // ------------------------------------------------------------------
    // Logica pura del monticulo maximo
    // ------------------------------------------------------------------

    static boolean esMaxHeap(int[] v, int n) {
        for (int i = 1; i < n; i++) {
            if (v[i] > v[(i - 1) / 2]) {
                return false;
            }
        }
        return true;
    }

    /** Monticulo maximo valido de n valores distintos, construido insertando al azar. */
    static int[] heapAleatorio(int n, Random r) {
        java.util.List<Integer> pool = new java.util.ArrayList<>();
        for (int x = 10; x <= 99; x++) {
            pool.add(x);
        }
        java.util.Collections.shuffle(pool, r);
        int[] v = new int[n];
        for (int k = 0; k < n; k++) {
            int i = k;
            v[i] = pool.get(k);
            while (i > 0 && v[i] > v[(i - 1) / 2]) {
                int p = (i - 1) / 2;
                int t = v[i];
                v[i] = v[p];
                v[p] = t;
                i = p;
            }
        }
        return v;
    }

    /** Indice del hijo mayor de i, o -1 si no tiene hijos dentro de n. */
    static int hijoMayor(int[] v, int i, int n) {
        int izq = 2 * i + 1;
        int der = 2 * i + 2;
        if (izq >= n) {
            return -1;
        }
        if (der >= n) {
            return izq;
        }
        return v[der] > v[izq] ? der : izq;
    }

    static boolean debeHundir(int[] v, int i, int n) {
        int h = hijoMayor(v, i, n);
        return h >= 0 && v[h] > v[i];
    }

    /** Cuantos intercambios hace el algoritmo de Floyd (build-heap) sobre una copia. */
    static int swapsFloyd(int[] original, int n) {
        int[] v = original.clone();
        int swaps = 0;
        for (int i = n / 2 - 1; i >= 0; i--) {
            int j = i;
            while (debeHundir(v, j, n)) {
                int h = hijoMayor(v, j, n);
                int t = v[j];
                v[j] = v[h];
                v[h] = t;
                j = h;
                swaps++;
            }
        }
        return swaps;
    }

    /** Pasos de hundimiento que necesita el nodo de la raiz. */
    static int pasosHundir(int[] original, int n) {
        int[] v = original.clone();
        int j = 0;
        int pasos = 0;
        while (debeHundir(v, j, n)) {
            int h = hijoMayor(v, j, n);
            int t = v[j];
            v[j] = v[h];
            v[h] = t;
            j = h;
            pasos++;
        }
        return pasos;
    }

    // ------------------------------------------------------------------
    // Panel del arbol
    // ------------------------------------------------------------------

    private static final Color FONDO = new Color(10, 14, 30);
    private static final Color PANEL = new Color(16, 22, 46);
    private static final Color DORADO = new Color(245, 212, 118);
    private static final Color CIAN = new Color(56, 189, 248);
    private static final Color VERDE = new Color(74, 222, 128);
    private static final Color ROJO = new Color(248, 113, 113);
    private static final Color TEXTO = new Color(226, 232, 240);

    private static final class ArbolPanel extends JPanel {
        int[] v;
        String[] etiquetas;
        int n;
        int total;
        int actual = -1;
        int seleccionado = -1;
        int destello = -1;
        int hover = -1;
        boolean mostrarOrdenados;

        interface Click {
            void en(int indice);
        }

        Click click;

        ArbolPanel() {
            setBackground(PANEL);
            setPreferredSize(new Dimension(820, 440));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (click == null) {
                        return;
                    }
                    for (int i = 0; i < n; i++) {
                        Point p = posicion(i);
                        if (p.distance(e.getPoint()) <= 26) {
                            click.en(i);
                            return;
                        }
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (hover != -1) {
                        hover = -1;
                        repaint();
                    }
                }
            });
            addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int nuevo = -1;
                    for (int i = 0; i < n; i++) {
                        if (posicion(i).distance(e.getPoint()) <= 26) {
                            nuevo = i;
                            break;
                        }
                    }
                    if (nuevo != hover) {
                        hover = nuevo;
                        repaint();
                    }
                }
            });
        }

        int niveles() {
            int lv = 0;
            int cnt = 1;
            while (cnt < total) {
                cnt = cnt * 2 + 1;
                lv++;
            }
            return lv + 1;
        }

        Point posicion(int i) {
            int nivel = 0;
            while ((1 << (nivel + 1)) - 1 <= i) {
                nivel++;
            }
            int primero = (1 << nivel) - 1;
            int enNivel = 1 << nivel;
            double fx = (i - primero + 0.5) / enNivel;
            int alto = getHeight() - 125;
            int yIni = 38;
            int dy = niveles() > 1 ? (alto - yIni) / (niveles() - 1) : 0;
            return new Point((int) (fx * getWidth()), yIni + nivel * dy);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (v == null) {
                g.dispose();
                return;
            }
            // Aristas (resalta conexiones padre/hijos del nodo en hover o activo)
            int foco = hover >= 0 ? hover : actual;
            for (int i = 1; i < n; i++) {
                int padre = (i - 1) / 2;
                boolean resalta = (foco >= 0) && (i == foco || padre == foco);
                g.setStroke(new BasicStroke(resalta ? 3.2f : 2.2f));
                g.setColor(resalta ? new Color(56, 189, 248, 220) : new Color(100, 116, 139, 160));
                Point a = posicion(i);
                Point b = posicion(padre);
                g.drawLine(a.x, a.y, b.x, b.y);
            }
            if (foco >= 0 && foco < n) {
                int izq = 2 * foco + 1;
                int der = 2 * foco + 2;
                StringBuilder info = new StringBuilder("Índice [" + foco + "]");
                if (foco > 0) {
                    info.append(" · padre=(").append(foco).append("-1)/2=[").append((foco - 1) / 2).append("]");
                } else {
                    info.append(" · RAÍZ");
                }
                if (izq < n) {
                    info.append(" · izq=2·").append(foco).append("+1=[").append(izq).append("]");
                }
                if (der < n) {
                    info.append(" · der=2·").append(foco).append("+2=[").append(der).append("]");
                }
                g.setFont(new Font("Monospaced", Font.BOLD, 12));
                g.setColor(CIAN);
                g.drawString(info.toString(), 14, 22);
            }
            // Nodos
            for (int i = 0; i < n; i++) {
                Point p = posicion(i);
                Color relleno = new Color(30, 41, 90);
                Color borde = new Color(100, 116, 180);
                if (i == actual) {
                    relleno = new Color(120, 86, 14);
                    borde = DORADO;
                }
                if (i == seleccionado) {
                    relleno = new Color(14, 90, 130);
                    borde = CIAN;
                }
                if (i == destello) {
                    relleno = new Color(127, 29, 29);
                    borde = ROJO;
                }
                if (i == actual || i == seleccionado) {
                    g.setColor(new Color(borde.getRed(), borde.getGreen(), borde.getBlue(), 55));
                    g.fillOval(p.x - 33, p.y - 33, 66, 66);
                } else if (i == hover) {
                    g.setColor(new Color(56, 189, 248, 55));
                    g.fillOval(p.x - 31, p.y - 31, 62, 62);
                    borde = CIAN;
                }
                g.setColor(new Color(0, 0, 0, 90));
                g.fillOval(p.x - 24, p.y - 21, 52, 52);
                g.setColor(relleno);
                g.fillOval(p.x - 26, p.y - 26, 52, 52);
                g.setStroke(new BasicStroke(i == actual || i == seleccionado ? 4f : (i == hover ? 3f : 2f)));
                g.setColor(borde);
                g.drawOval(p.x - 26, p.y - 26, 52, 52);
                g.setFont(new Font("SansSerif", Font.BOLD, 19));
                g.setColor(Color.WHITE);
                String s = String.valueOf(v[i]);
                g.drawString(s, p.x - g.getFontMetrics().stringWidth(s) / 2, p.y + 7);

                g.setFont(new Font("Monospaced", Font.BOLD, 10));
                g.setColor(DORADO);
                String idxLbl = "[" + i + "]";
                g.drawString(idxLbl, p.x - g.getFontMetrics().stringWidth(idxLbl) / 2, p.y - 30);

                if (etiquetas != null && i < etiquetas.length && etiquetas[i] != null) {
                    g.setFont(new Font("SansSerif", Font.PLAIN, 11));
                    g.setColor(new Color(148, 163, 184));
                    g.drawString(etiquetas[i], p.x - g.getFontMetrics().stringWidth(etiquetas[i]) / 2, p.y + 42);
                }
            }
            // Tira del arreglo
            int y = getHeight() - 44;
            int ancho = 44;
            int x0 = (getWidth() - total * (ancho + 4)) / 2;
            g.setFont(new Font("Monospaced", Font.BOLD, 15));
            g.setColor(new Color(148, 163, 184));
            g.drawString("arreglo:", Math.max(6, x0 - 76), y + 24);
            for (int i = 0; i < total; i++) {
                if (!mostrarOrdenados && i >= n) {
                    continue;
                }
                boolean ordenado = mostrarOrdenados && i >= n;
                g.setColor(ordenado ? new Color(20, 83, 45) : new Color(30, 41, 90));
                g.fill(new RoundRectangle2D.Double(x0 + i * (ancho + 4), y, ancho, 34, 8, 8));
                g.setColor(ordenado ? VERDE : new Color(100, 116, 180));
                g.draw(new RoundRectangle2D.Double(x0 + i * (ancho + 4), y, ancho, 34, 8, 8));
                g.setFont(new Font("Monospaced", Font.BOLD, 10));
                g.setColor(new Color(148, 163, 184));
                String cIdx = "[" + i + "]";
                g.drawString(cIdx, x0 + i * (ancho + 4) + ancho / 2 - g.getFontMetrics().stringWidth(cIdx) / 2, y - 4);
                g.setFont(new Font("Monospaced", Font.BOLD, 15));
                g.setColor(Color.WHITE);
                String s = String.valueOf(v[i]);
                g.drawString(s, x0 + i * (ancho + 4) + ancho / 2 - g.getFontMetrics().stringWidth(s) / 2, y + 23);
            }
            g.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Dialogo
    // ------------------------------------------------------------------

    private static final String[] RELIQUIAS = {"Anillo", "Cáliz", "Sello", "Daga", "Brújula", "Lámpara", "Corona"};
    private static final String[] RUNAS = {"Fuego", "Agua", "Tierra", "Viento", "Luz", "Sombra", "Éter"};

    private static final class Dialogo extends JDialog {
        final Modo modo;
        final Random azar;
        final ArbolPanel arbol = new ArbolPanel();
        final JLabel lblEstado = new JLabel(" ", SwingConstants.CENTER);
        final JLabel lblContador = new JLabel(" ", SwingConstants.CENTER);
        final JButton btnFinal = new JButton("Continuar ▸");
        final JButton btnRendirse = new JButton("Rendirse");
        Timer reloj;
        Resultado resultado = Resultado.MAL;

        int[] v;
        int n;
        int errores = 0;
        int pasos = 0;
        int ronda = 0;
        int rondasTotales = 1;
        boolean fasExtraer = false;     // solo en BOTIN: toca extraer la raiz
        int limite = 0;                 // PUERTA: intercambios maximos
        int referencia = 0;             // PUERTA: intercambios de Floyd
        long finMs = 0;                 // REFUERZOS: instante limite
        boolean terminado = false;

        Dialogo(Window dueno, Modo modo, Random azar) {
            super(dueno, "Minijuego de Heap Sort", ModalityType.APPLICATION_MODAL);
            this.modo = modo;
            this.azar = azar;
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            setResizable(false);

            JPanel raiz = new JPanel(new BorderLayout(0, 8));
            raiz.setBackground(FONDO);
            raiz.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(DORADO, 2),
                    BorderFactory.createEmptyBorder(14, 18, 14, 18)));

            JLabel etiqueta = new JLabel(etiquetaSistema(), SwingConstants.CENTER);
            etiqueta.setFont(new Font("Monospaced", Font.BOLD, 13));
            etiqueta.setForeground(CIAN);
            JLabel titulo = new JLabel(titulo(), SwingConstants.CENTER);
            titulo.setFont(new Font("Serif", Font.BOLD, 26));
            titulo.setForeground(DORADO);
            JTextPane instr = new JTextPane();
            instr.setContentType("text/html");
            instr.setText("<html><body style='font-family:SansSerif;font-size:11px;color:#e2e8f0;text-align:center'>"
                    + instrucciones() + "</body></html>");
            instr.setEditable(false);
            instr.setOpaque(false);
            instr.setFocusable(false);
            instr.setBorder(BorderFactory.createEmptyBorder(4, 10, 0, 10));

            JPanel norte = new JPanel(new GridLayout(2, 1, 0, 2));
            norte.setOpaque(false);
            norte.add(etiqueta);
            norte.add(titulo);
            JPanel norte2 = new JPanel(new BorderLayout());
            norte2.setOpaque(false);
            norte2.add(norte, BorderLayout.NORTH);
            norte2.add(instr, BorderLayout.CENTER);
            norte2.setPreferredSize(new Dimension(820, 150));
            raiz.add(norte2, BorderLayout.NORTH);

            raiz.add(arbol, BorderLayout.CENTER);

            lblEstado.setFont(new Font("SansSerif", Font.BOLD, 15));
            lblEstado.setForeground(Color.WHITE);
            lblContador.setFont(new Font("Monospaced", Font.BOLD, 14));
            lblContador.setForeground(new Color(148, 163, 184));
            EstilosUI.estilizarBotonExistente(btnFinal, new Color(168, 114, 24),
                    new Color(205, 142, 34), DORADO);
            btnFinal.setFont(new Font("SansSerif", Font.BOLD, 16));
            btnFinal.setPreferredSize(new Dimension(220, 42));
            btnFinal.setEnabled(false);
            btnFinal.setFocusable(false);
            btnFinal.addActionListener(e -> cerrar());
            EstilosUI.estilizarBotonExistente(btnRendirse, new Color(51, 65, 85),
                    new Color(71, 85, 105), new Color(148, 163, 184, 130));
            btnRendirse.setFont(new Font("SansSerif", Font.PLAIN, 14));
            btnRendirse.setPreferredSize(new Dimension(180, 42));
            btnRendirse.setFocusable(false);
            btnRendirse.addActionListener(e -> terminar(Resultado.MAL, "Te rindes: el desorden gana esta vez."));

            JPanel sur = new JPanel(new GridLayout(2, 1, 0, 6));
            sur.setOpaque(false);
            JPanel info = new JPanel(new GridLayout(2, 1));
            info.setOpaque(false);
            info.add(lblEstado);
            info.add(lblContador);
            JPanel botones = new JPanel(new GridLayout(1, 2, 12, 0));
            botones.setOpaque(false);
            botones.add(btnRendirse);
            botones.add(btnFinal);
            sur.add(info);
            sur.add(botones);
            raiz.add(sur, BorderLayout.SOUTH);

            setContentPane(raiz);
            iniciar();
            arbol.click = this::clic;
            pack();
            setLocationRelativeTo(dueno);
        }

        // ---------- textos ----------

        String etiquetaSistema() {
            switch (modo) {
                case CAMPAMENTO: return "[ CAMPAMENTO // BAJAR EN LA PIRÁMIDE (HUNDIR) ]";
                case BOTIN: return "[ BOTÍN // HEAP SORT COMPLETO PASO A PASO ]";
                case PUERTA: return "[ SELLO DE LA TUMBA // ARMAR LA PIRÁMIDE ]";
                default: return "[ ALERTA // SUBIR REFUERZO EN LA PIRÁMIDE ]";
            }
        }

        String titulo() {
            switch (modo) {
                case CAMPAMENTO: return "Hunde la raíz";
                case BOTIN: return "Heap Sort: extrae a los mayores";
                case PUERTA: return "Construye el montículo de runas";
                default: return "Sube al refuerzo en el montículo";
            }
        }

        String instrucciones() {
            switch (modo) {
                case CAMPAMENTO:
                    return "Se retiró la raíz y el <b>último nodo</b> ocupó su lugar (nodo dorado). "
                            + "Hazlo <b>descender</b>: haz clic en su <b>hijo MAYOR</b> para intercambiarlos, y repite "
                            + "hasta que ningún hijo sea mayor que él. Son 2 rondas. "
                            + "<b>Sin errores: descansas a fondo. Con errores: duermes mal.</b>";
                case BOTIN:
                    return "Heap Sort en acción. En cada ronda: (1) haz clic en la <b>raíz</b> (el mayor) para enviarla al "
                            + "final del arreglo, y (2) <b>hunde</b> el nodo que subió a la raíz eligiendo siempre al hijo mayor. "
                            + "Son 4 rondas. <b>Si ordenas bien, el cofre te da más; si lo mezclas, pierdes una opción.</b>";
                case PUERTA:
                    return "Las runas deben formar un <b>montículo máximo</b>: cada padre mayor que sus hijos y la raíz la más "
                            + "poderosa. Haz clic en un nodo y luego en su <b>padre o hijo</b> para intercambiarlos. "
                            + "Tienes pocos movimientos. <b>Éxito: Wethermon empieza debilitado. Fracaso: despierta furioso.</b>";
                default:
                    return "Llegó un refuerzo al <b>final</b> del montículo. Haz clic en el <b>padre</b> del nodo dorado para "
                            + "subirlo, y repite mientras sea mayor que su padre. ¡Tienes poco tiempo! "
                            + "<b>Éxito: los aliados llegan heridos. Fallo: el jefe se cura.</b>";
            }
        }

        // ---------- inicio ----------

        void iniciar() {
            switch (modo) {
                case CAMPAMENTO: {
                    int[] h;
                    do {
                        h = heapAleatorio(15, azar);
                        h[0] = h[14];
                    } while (pasosHundir(h, 14) < 2);
                    v = h;
                    n = 14;
                    rondasTotales = 2;
                    arbol.total = 15;
                    arbol.etiquetas = null;
                    arbol.mostrarOrdenados = false;
                    arbol.actual = 0;
                    mensaje("Hunde el nodo dorado: elige a su hijo MAYOR.", TEXTO);
                    break;
                }
                case BOTIN: {
                    v = heapAleatorio(5, azar);
                    n = 5;
                    rondasTotales = 4;          // 4 extracciones: el arreglo queda ORDENADO
                    fasExtraer = true;
                    arbol.total = 5;
                    arbol.etiquetas = etiquetasAleatorias(RELIQUIAS);
                    arbol.mostrarOrdenados = true;
                    arbol.actual = -1;
                    mensaje("Ronda 1/4: haz clic en la RAÍZ para enviarla al final.", TEXTO);
                    break;
                }
                case PUERTA: {
                    int[] p;
                    do {
                        p = permutacion(7);
                    } while (swapsFloyd(p, 7) < 4);
                    v = p;
                    n = 7;
                    referencia = swapsFloyd(p, 7);
                    limite = referencia + 3;
                    arbol.total = 7;
                    arbol.etiquetas = etiquetasAleatorias(RUNAS);
                    arbol.mostrarOrdenados = false;
                    mensaje("Elige un nodo y luego su padre o hijo para intercambiarlos.", TEXTO);
                    break;
                }
                default: {
                    int[] h = heapAleatorio(7, azar);
                    int[] g = new int[8];
                    System.arraycopy(h, 0, g, 0, 7);
                    // valor nuevo mayor que su padre (idx 3) y su abuelo (idx 1)
                    int piso = Math.max(g[3], g[1]) + 1;
                    int techo = Math.min(99, Math.max(piso, g[0] + 6));
                    g[7] = piso + azar.nextInt(Math.max(1, techo - piso + 1));
                    v = g;
                    n = 8;
                    arbol.total = 8;
                    arbol.etiquetas = new String[8];
                    arbol.etiquetas[7] = "Refuerzo";
                    arbol.mostrarOrdenados = false;
                    arbol.actual = 7;
                    finMs = System.currentTimeMillis() + 14000;
                    mensaje("Sube al refuerzo: haz clic en el PADRE del nodo dorado.", TEXTO);
                    reloj = new Timer(100, e -> tickReloj());
                    reloj.start();
                    break;
                }
            }
            arbol.v = v;
            arbol.n = n;
            actualizarContador();
        }

        String[] etiquetasAleatorias(String[] base) {
            java.util.List<String> l = new java.util.ArrayList<>(java.util.Arrays.asList(base));
            java.util.Collections.shuffle(l, azar);
            return l.toArray(new String[0]);
        }

        int[] permutacion(int k) {
            java.util.List<Integer> pool = new java.util.ArrayList<>();
            for (int x = 10; x <= 99; x++) {
                pool.add(x);
            }
            java.util.Collections.shuffle(pool, azar);
            int[] r = new int[k];
            for (int i = 0; i < k; i++) {
                r[i] = pool.get(i);
            }
            return r;
        }

        // ---------- interaccion ----------

        void clic(int c) {
            if (terminado) {
                return;
            }
            switch (modo) {
                case CAMPAMENTO:
                    clicHundir(c);
                    break;
                case BOTIN:
                    if (fasExtraer) {
                        clicExtraer(c);
                    } else {
                        clicHundir(c);
                    }
                    break;
                case PUERTA:
                    clicPuerta(c);
                    break;
                default:
                    clicSubir(c);
                    break;
            }
            arbol.n = n;
            arbol.repaint();
            actualizarContador();
        }

        void clicHundir(int c) {
            int a = arbol.actual;
            if (c != 2 * a + 1 && c != 2 * a + 2) {
                fallo(c, "Debes elegir uno de los HIJOS del nodo dorado.");
                return;
            }
            int mayor = hijoMayor(v, a, n);
            if (c != mayor || v[c] <= v[a]) {
                fallo(c, "Ese no es el hijo mayor. Compara los dos hijos.");
                return;
            }
            intercambiar(a, c);
            pasos++;
            arbol.actual = c;
            if (debeHundir(v, c, n)) {
                mensaje("¡Bien! Sigue bajando.", VERDE);
            } else {
                finRondaHundir();
            }
        }

        void finRondaHundir() {
            ronda++;
            if (modo == Modo.CAMPAMENTO) {
                if (ronda >= rondasTotales) {
                    terminarSegunErrores(0, 1);
                    return;
                }
                v[0] = v[n - 1];
                n--;
                arbol.actual = 0;
                arbol.total = 15;
                mensaje("Ronda " + (ronda + 1) + "/2: de nuevo, el último nodo sube a la raíz. ¡Hunde!", DORADO);
                if (!debeHundir(v, 0, n)) {
                    finRondaHundir();
                }
            } else {
                if (ronda >= rondasTotales) {
                    arbol.actual = -1;
                    terminarSegunErrores(0, 2);
                    return;
                }
                fasExtraer = true;
                arbol.actual = -1;
                mensaje("Ronda " + (ronda + 1) + "/" + rondasTotales + ": haz clic en la RAÍZ para enviarla al final.", DORADO);
            }
        }

        void clicExtraer(int c) {
            if (c != 0) {
                fallo(c, "El mayor de un montículo máximo siempre está en la RAÍZ (arriba).");
                return;
            }
            intercambiar(0, n - 1);
            n--;
            arbol.actual = 0;
            fasExtraer = false;
            mensaje("El mayor quedó fijo al final. Ahora hunde la nueva raíz.", VERDE);
            if (!debeHundir(v, 0, n)) {
                finRondaHundir();
            }
        }

        void clicPuerta(int c) {
            int s = arbol.seleccionado;
            if (s < 0) {
                arbol.seleccionado = c;
                mensaje("Ahora elige su padre o uno de sus hijos.", TEXTO);
                return;
            }
            if (s == c) {
                arbol.seleccionado = -1;
                mensaje("Selección cancelada.", TEXTO);
                return;
            }
            boolean parentesco = ((c - 1) / 2 == s && c > 0) || ((s - 1) / 2 == c && s > 0);
            if (!parentesco) {
                arbol.seleccionado = c;
                mensaje("Solo se pueden intercambiar un padre y su hijo directo.", ROJO);
                return;
            }
            intercambiar(s, c);
            pasos++;
            arbol.seleccionado = -1;
            if (esMaxHeap(v, n)) {
                Resultado r = pasos <= referencia ? Resultado.PERFECTO : Resultado.BIEN;
                terminar(r, r == Resultado.PERFECTO
                        ? "¡Montículo perfecto en " + pasos + " movimientos! Las runas brillan."
                        : "Montículo logrado en " + pasos + " movimientos. La cerradura cede.");
            } else if (pasos >= limite) {
                terminar(Resultado.MAL, "Te quedaste sin movimientos: las runas se descontrolan.");
            } else {
                mensaje("Intercambio hecho.", TEXTO);
            }
        }

        void clicSubir(int c) {
            int a = arbol.actual;
            if (a <= 0) {
                return;
            }
            int padre = (a - 1) / 2;
            if (c != padre) {
                fallo(c, "Haz clic en el PADRE del nodo dorado.");
                return;
            }
            if (v[a] <= v[padre]) {
                return;
            }
            intercambiar(a, padre);
            pasos++;
            arbol.actual = padre;
            if (padre == 0 || v[padre] < v[(padre - 1) / 2]) {
                terminarSegunErrores(0, 1);
            } else {
                mensaje("¡Sigue subiendo!", VERDE);
            }
        }

        void intercambiar(int i, int j) {
            int t = v[i];
            v[i] = v[j];
            v[j] = t;
            if (arbol.etiquetas != null && i < arbol.etiquetas.length && j < arbol.etiquetas.length) {
                String te = arbol.etiquetas[i];          // el nombre viaja con su valor
                arbol.etiquetas[i] = arbol.etiquetas[j];
                arbol.etiquetas[j] = te;
            }
        }

        void fallo(int c, String texto) {
            errores++;
            mensaje(texto, ROJO);
            arbol.destello = c;
            arbol.repaint();
            Timer t = new Timer(350, e -> {
                arbol.destello = -1;
                arbol.repaint();
            });
            t.setRepeats(false);
            t.start();
        }

        void terminarSegunErrores(int maxPerfecto, int maxBien) {
            Resultado r = errores <= maxPerfecto ? Resultado.PERFECTO
                    : errores <= maxBien ? Resultado.BIEN : Resultado.MAL;
            String txt;
            switch (r) {
                case PERFECTO: txt = "¡Perfecto! Ningún error."; break;
                case BIEN: txt = "Bien hecho, con " + errores + " error(es)."; break;
                default: txt = "Demasiados errores (" + errores + ")."; break;
            }
            terminar(r, txt);
        }

        void tickReloj() {
            long resta = finMs - System.currentTimeMillis();
            if (terminado) {
                return;
            }
            if (resta <= 0) {
                terminar(Resultado.MAL, "¡Se acabó el tiempo!");
                return;
            }
            actualizarContador();
        }

        void actualizarContador() {
            switch (modo) {
                case PUERTA:
                    lblContador.setText("Movimientos: " + pasos + " / " + limite + "     (referencia: " + referencia + ")");
                    break;
                case REFUERZOS: {
                    long resta = Math.max(0, finMs - System.currentTimeMillis());
                    lblContador.setText(String.format("Tiempo: %.1f s     Errores: %d", resta / 1000.0, errores));
                    break;
                }
                case BOTIN:
                    lblContador.setText("Ronda " + Math.min(ronda + 1, rondasTotales) + " / " + rondasTotales + "     Errores: " + errores);
                    break;
                default:
                    lblContador.setText("Ronda " + Math.min(ronda + 1, rondasTotales) + " / " + rondasTotales + "     Errores: " + errores);
                    break;
            }
        }

        void mensaje(String t, Color c) {
            lblEstado.setText(t);
            lblEstado.setForeground(c);
        }

        void terminar(Resultado r, String texto) {
            if (terminado) {
                return;
            }
            terminado = true;
            resultado = r;
            if (reloj != null) {
                reloj.stop();
            }
            arbol.seleccionado = -1;
            if (modo == Modo.BOTIN && n == 1) {
                n = 0;
                arbol.n = 0;                 // los 5 quedan en la tira, ya ordenados
            }
            if (modo != Modo.BOTIN) {
                arbol.actual = -1;
            }
            Color c = r == Resultado.PERFECTO ? VERDE : r == Resultado.BIEN ? DORADO : ROJO;
            mensaje(texto, c);
            btnRendirse.setEnabled(false);
            btnFinal.setEnabled(true);
            arbol.repaint();
        }

        void cerrar() {
            if (reloj != null) {
                reloj.stop();
            }
            dispose();
        }
    }
}
