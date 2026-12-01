import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Componente grafico del algoritmo Heap Sort.
 * Dibuja el arbol binario del monticulo, el arreglo en memoria y el estado
 * de cada comparacion o intercambio.
 */
public class PanelVisualHeap extends JPanel {

    private static final Color FONDO_PANEL = new Color(14, 20, 42);
    private static final Color NODO_NORMAL = new Color(34, 46, 84);
    private static final Color NODO_COMPARAR = new Color(14, 116, 144);
    private static final Color NODO_SWAP = new Color(185, 28, 28);
    private static final Color NODO_FIJADO = new Color(21, 128, 61);
    private static final Color NODO_COMPLETADO = new Color(161, 98, 7);

    private static final Color BORDE_NORMAL = new Color(96, 114, 168);
    private static final Color BORDE_COMPARAR = new Color(56, 189, 248);
    private static final Color BORDE_SWAP = new Color(252, 165, 165);
    private static final Color BORDE_FIJADO = new Color(74, 222, 128);
    private static final Color BORDE_DORADO = new Color(250, 204, 21);

    private PasoOrdenamiento pasoActual;
    private int numeroPaso = 0;
    private int totalPasos = 0;
    private boolean ordenado = false;

    private final JTextArea areaDetalle = new JTextArea();
    private final LienzoHeap lienzo = new LienzoHeap();

    public PanelVisualHeap() {
        setLayout(new BorderLayout(10, 10));
        setBackground(FONDO_PANEL);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 120), 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        areaDetalle.setEditable(false);
        areaDetalle.setLineWrap(true);
        areaDetalle.setWrapStyleWord(true);
        areaDetalle.setRows(2);
        areaDetalle.setFont(new Font("SansSerif", Font.BOLD, 14));
        areaDetalle.setBackground(new Color(10, 14, 30));
        areaDetalle.setForeground(new Color(248, 250, 252));
        areaDetalle.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(71, 85, 105)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JPanel leyenda = crearLeyenda();

        JPanel inferior = new JPanel(new BorderLayout(6, 8));
        inferior.setOpaque(false);
        inferior.add(leyenda, BorderLayout.NORTH);
        inferior.add(areaDetalle, BorderLayout.CENTER);

        add(lienzo, BorderLayout.CENTER);
        add(inferior, BorderLayout.SOUTH);
    }

    private JPanel crearLeyenda() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 0));
        p.setOpaque(false);
        p.add(crearItemLeyenda(BORDE_COMPARAR, "Comparando"));
        p.add(crearItemLeyenda(BORDE_SWAP, "Intercambio"));
        p.add(crearItemLeyenda(BORDE_FIJADO, "Posición ordenada"));
        p.add(crearItemLeyenda(BORDE_DORADO, "Prioridad máxima (★)"));
        return p;
    }

    private JLabel crearItemLeyenda(Color color, String texto) {
        JLabel l = new JLabel("● " + texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(color);
        return l;
    }

    public void mostrarEstadoInicial(List<Enemigo> enemigosSinOrdenar) {
        Enemigo[] arr = enemigosSinOrdenar.toArray(new Enemigo[0]);
        this.pasoActual = new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.INICIO, arr, -1, -1, arr.length,
                "Evaluando la amenaza de cada enemigo..."
        );
        this.numeroPaso = 0;
        this.totalPasos = 0;
        this.ordenado = false;
        areaDetalle.setText(pasoActual.getDescripcion());
        lienzo.repaint();
    }

    public void mostrarPaso(PasoOrdenamiento paso, int actual, int total) {
        this.pasoActual = paso;
        this.numeroPaso = actual;
        this.totalPasos = total;
        this.ordenado = (paso.getTipo() == PasoOrdenamiento.Tipo.COMPLETADO);
        areaDetalle.setText(paso.getDescripcion());
        lienzo.repaint();
    }

    private class LienzoHeap extends JPanel {

        LienzoHeap() {
            setBackground(new Color(10, 15, 32));
            setBorder(BorderFactory.createLineBorder(new Color(45, 58, 95)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (pasoActual == null) {
                g2.dispose();
                return;
            }

            Enemigo[] arr = pasoActual.getEstadoArreglo();
            int n = arr.length;
            if (n == 0) {
                g2.setColor(new Color(148, 163, 184));
                g2.drawString("(Sin enemigos activos)", 20, 30);
                g2.dispose();
                return;
            }

            int w = getWidth();
            int h = getHeight();
            int areaArbolH = (int) (h * 0.72);

            if (ordenado) {
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                g2.setColor(new Color(148, 163, 184));
                g2.drawString("Orden final: de mayor a menor amenaza", 14, 22);
            }

            // Calcular coordenadas de nodos por nivel
            int niveles = (int) (Math.floor(Math.log(n) / Math.log(2))) + 1;
            int[] cx = new int[n];
            int[] cy = new int[n];

            int topMargin = 58;
            int usableH = Math.max(100, areaArbolH - topMargin - 30);
            int stepY = niveles > 1 ? usableH / (niveles - 1) : 0;

            for (int i = 0; i < n; i++) {
                int nivel = (int) (Math.floor(Math.log(i + 1) / Math.log(2)));
                int inicioNivel = (1 << nivel) - 1;
                int posEnNivel = i - inicioNivel;
                int maxEnNivel = 1 << nivel;
                double fraccion = (posEnNivel + 0.5) / maxEnNivel;
                cx[i] = (int) (36 + fraccion * (w - 72));
                cy[i] = topMargin + (niveles == 1 ? usableH / 2 : nivel * stepY);
            }

            // Dibujar aristas padre-hijo
            g2.setStroke(new BasicStroke(2.2f));
            for (int i = 0; i < n; i++) {
                int izq = 2 * i + 1;
                int der = 2 * i + 2;
                if (izq < n) {
                    g2.setColor(colorArista(i, izq));
                    g2.drawLine(cx[i], cy[i], cx[izq], cy[izq]);
                }
                if (der < n) {
                    g2.setColor(colorArista(i, der));
                    g2.drawLine(cx[i], cy[i], cx[der], cy[der]);
                }
            }

            // Dibujar nodos del arbol
            int nodoW = Math.min(168, Math.max(115, (w - 60) / 4));
            int nodoH = 54;

            for (int i = 0; i < n; i++) {
                Color relleno = colorRellenoNodo(i);
                Color borde = colorBordeNodo(i);

                int x = cx[i] - nodoW / 2;
                int y = cy[i] - nodoH / 2;

                g2.setColor(relleno);
                g2.fillRoundRect(x, y, nodoW, nodoH, 14, 14);

                g2.setStroke(new BasicStroke(esResaltado(i) ? 2.8f : 1.5f));
                g2.setColor(borde);
                g2.drawRoundRect(x, y, nodoW, nodoH, 14, 14);

                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                String linea1 = arr[i].getNombre();
                if (fm.stringWidth(linea1) > nodoW - 12) {
                    linea1 = arr[i].getNombre().split(" ")[0];
                }
                g2.drawString(linea1, cx[i] - fm.stringWidth(linea1) / 2, y + 21);

                g2.setFont(new Font("Monospaced", Font.BOLD, 12));
                g2.setColor(new Color(253, 224, 71));
                FontMetrics fm2 = g2.getFontMetrics();
                String linea2 = "Prioridad " + arr[i].getPrioridad() + " · Daño " + arr[i].getDanoEfectivo();
                if (fm2.stringWidth(linea2) > nodoW - 10) {
                    linea2 = "Prioridad " + arr[i].getPrioridad();
                }
                g2.drawString(linea2, cx[i] - fm2.stringWidth(linea2) / 2, y + 41);
            }

            // Dibujar tira de arreglo en la parte inferior del lienzo
            int arrY = areaArbolH + 8;
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.setColor(new Color(148, 163, 184));
            g2.drawString("Orden de amenaza:", 14, arrY + 12);

            int cellW = (w - 28 - (n - 1) * 8) / n;
            int cellH = 48;
            int cellTop = arrY + 22;

            for (int i = 0; i < n; i++) {
                int cellX = 14 + i * (cellW + 8);
                g2.setColor(colorRellenoNodo(i));
                g2.fillRoundRect(cellX, cellTop, cellW, cellH, 10, 10);
                g2.setColor(colorBordeNodo(i));
                g2.setStroke(new BasicStroke(esResaltado(i) ? 2.4f : 1.2f));
                g2.drawRoundRect(cellX, cellTop, cellW, cellH, 10, 10);

                g2.setFont(new Font("Monospaced", Font.BOLD, 12));
                g2.setColor(new Color(226, 232, 240));
                String idxTxt = arr[i].getNombre().split(" ")[0];
                g2.drawString(idxTxt, cellX + (cellW - g2.getFontMetrics().stringWidth(idxTxt)) / 2, cellTop + 19);

                g2.setColor(new Color(253, 224, 71));
                String pTxt = "Prioridad " + arr[i].getPrioridad();
                g2.drawString(pTxt, cellX + (cellW - g2.getFontMetrics().stringWidth(pTxt)) / 2, cellTop + 38);
            }

            g2.dispose();
        }

        private boolean esResaltado(int idx) {
            return idx == pasoActual.getIndiceA() || idx == pasoActual.getIndiceB();
        }

        private Color colorArista(int padre, int hijo) {
            if ((padre == pasoActual.getIndiceA() && hijo == pasoActual.getIndiceB())
                    || (padre == pasoActual.getIndiceB() && hijo == pasoActual.getIndiceA())) {
                return pasoActual.getTipo() == PasoOrdenamiento.Tipo.INTERCAMBIAR ? BORDE_SWAP : BORDE_COMPARAR;
            }
            return new Color(71, 85, 105);
        }

        private Color colorRellenoNodo(int idx) {
            PasoOrdenamiento.Tipo tipo = pasoActual.getTipo();
            if (tipo == PasoOrdenamiento.Tipo.COMPLETADO) {
                return idx == 0 ? NODO_COMPLETADO : NODO_FIJADO;
            }
            if (idx == pasoActual.getIndiceA() || idx == pasoActual.getIndiceB()) {
                if (tipo == PasoOrdenamiento.Tipo.INTERCAMBIAR) {
                    return NODO_SWAP;
                }
                if (tipo == PasoOrdenamiento.Tipo.COMPARAR) {
                    return NODO_COMPARAR;
                }
            }
            if (idx >= pasoActual.getLimiteHeap()) {
                return NODO_FIJADO;
            }
            return NODO_NORMAL;
        }

        private Color colorBordeNodo(int idx) {
            PasoOrdenamiento.Tipo tipo = pasoActual.getTipo();
            if (tipo == PasoOrdenamiento.Tipo.COMPLETADO) {
                return idx == 0 ? BORDE_DORADO : BORDE_FIJADO;
            }
            if (idx == pasoActual.getIndiceA() || idx == pasoActual.getIndiceB()) {
                if (tipo == PasoOrdenamiento.Tipo.INTERCAMBIAR) {
                    return BORDE_SWAP;
                }
                if (tipo == PasoOrdenamiento.Tipo.COMPARAR) {
                    return BORDE_COMPARAR;
                }
            }
            if (idx >= pasoActual.getLimiteHeap()) {
                return BORDE_FIJADO;
            }
            return BORDE_NORMAL;
        }
    }
}
