import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Componente grafico del algoritmo Heap Sort.
 * Dibuja el arbol binario del monticulo con indices [i], la frontera entre
 * heap activo y sufijo ordenado en el arreglo, metricas y pseudocodigo activo.
 */
public class PanelVisualHeap extends JPanel {

    private static final Color FONDO_PANEL = new Color(14, 20, 42);
    private static final Color NODO_NORMAL = new Color(34, 46, 84);
    private static final Color NODO_COMPARAR = new Color(14, 116, 144);
    private static final Color NODO_SWAP = new Color(185, 28, 28);
    private static final Color NODO_OK = new Color(20, 83, 45);
    private static final Color NODO_FIJADO = new Color(21, 128, 61);
    private static final Color NODO_COMPLETADO = new Color(161, 98, 7);

    private static final Color BORDE_NORMAL = new Color(96, 114, 168);
    private static final Color BORDE_COMPARAR = new Color(56, 189, 248);
    private static final Color BORDE_SWAP = new Color(252, 165, 165);
    private static final Color BORDE_FIJADO = new Color(74, 222, 128);
    private static final Color BORDE_DORADO = new Color(250, 204, 21);

    private static final Font FONT_FASE = new Font("Monospaced", Font.BOLD, 12);
    private static final Font FONT_METRICAS = new Font("Monospaced", Font.PLAIN, 12);
    private static final Font FONT_CODIGO = new Font("Monospaced", Font.BOLD, 12);
    private static final BasicStroke STROKE_DASH = new BasicStroke(
            2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{5f, 4f}, 0f);

    private PasoOrdenamiento pasoActual;
    private boolean ordenado = false;
    private boolean modoVivo = false;

    private final JLabel lblFase = new JLabel("Heap Sort");
    private final JLabel lblMetricas = new JLabel(" ");
    private final JLabel lblCodigo = new JLabel(" ");
    private final JTextArea areaDetalle = new JTextArea();
    private final LienzoHeap lienzo = new LienzoHeap();

    public PanelVisualHeap() {
        setLayout(new BorderLayout(8, 8));
        setBackground(FONDO_PANEL);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(56, 189, 248, 120), 1),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        JPanel barraEdu = new JPanel(new BorderLayout(8, 4));
        barraEdu.setOpaque(false);
        barraEdu.setPreferredSize(new Dimension(0, 20));
        lblFase.setFont(FONT_FASE);
        lblFase.setForeground(BORDE_DORADO);
        lblMetricas.setFont(FONT_METRICAS);
        lblMetricas.setForeground(new Color(148, 163, 184));
        lblMetricas.setHorizontalAlignment(SwingConstants.RIGHT);
        barraEdu.add(lblFase, BorderLayout.WEST);
        barraEdu.add(lblMetricas, BorderLayout.EAST);

        lblCodigo.setFont(FONT_CODIGO);
        lblCodigo.setForeground(BORDE_COMPARAR);
        lblCodigo.setOpaque(true);
        lblCodigo.setBackground(new Color(9, 13, 28));
        lblCodigo.setPreferredSize(new Dimension(0, 28));
        lblCodigo.setMinimumSize(new Dimension(0, 28));
        lblCodigo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(45, 58, 95)),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));

        JPanel cabecera = new JPanel(new BorderLayout(0, 6));
        cabecera.setOpaque(false);
        cabecera.add(barraEdu, BorderLayout.NORTH);
        cabecera.add(lblCodigo, BorderLayout.SOUTH);

        areaDetalle.setEditable(false);
        areaDetalle.setLineWrap(true);
        areaDetalle.setWrapStyleWord(true);
        areaDetalle.setColumns(12);
        areaDetalle.setRows(3);
        areaDetalle.setFont(new Font("SansSerif", Font.BOLD, 14));
        areaDetalle.setBackground(new Color(10, 14, 30));
        areaDetalle.setForeground(new Color(248, 250, 252));
        areaDetalle.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JScrollPane scrollDetalle = new JScrollPane(areaDetalle);
        scrollDetalle.setBorder(BorderFactory.createLineBorder(new Color(56, 189, 248, 110)));
        scrollDetalle.setPreferredSize(new Dimension(100, 86));
        scrollDetalle.getViewport().setBackground(new Color(10, 14, 30));
        EstilosUI.estilizarScroll(scrollDetalle);

        JPanel leyenda = crearLeyenda();

        JPanel inferior = new JPanel(new BorderLayout(6, 6));
        inferior.setOpaque(false);
        inferior.add(leyenda, BorderLayout.NORTH);
        inferior.add(scrollDetalle, BorderLayout.CENTER);

        add(cabecera, BorderLayout.NORTH);
        add(lienzo, BorderLayout.CENTER);
        add(inferior, BorderLayout.SOUTH);
    }

    private JPanel crearLeyenda() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        p.setOpaque(false);
        p.add(crearItemLeyenda(BORDE_COMPARAR, "Comparando"));
        p.add(crearItemLeyenda(BORDE_SWAP, "Intercambio"));
        p.add(crearItemLeyenda(BORDE_FIJADO, "Ya ordenado / En regla"));
        p.add(crearItemLeyenda(BORDE_DORADO, "Cima / Más peligroso (★)"));
        return p;
    }

    private JLabel crearItemLeyenda(Color color, String texto) {
        JLabel l = new JLabel("● " + texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(color);
        return l;
    }

    public void mostrarEstadoInicial(List<Enemigo> enemigosSinOrdenar) {
        Enemigo[] arr = enemigosSinOrdenar.toArray(new Enemigo[0]);
        this.pasoActual = new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.INICIO, arr, -1, -1, arr.length,
                "Evaluando la amenaza de cada enemigo...",
                "Inicio · Max-Heap",
                "Fórmula: P = Daño × 8 + max(0, 100 − Vida)",
                0, 0, -1
        );
        this.ordenado = false;
        this.modoVivo = false;
        actualizarEtiquetas(pasoActual);
        lienzo.repaint();
    }

    public void mostrarPaso(PasoOrdenamiento paso, int actual, int total) {
        this.pasoActual = paso;
        this.ordenado = (paso.getTipo() == PasoOrdenamiento.Tipo.COMPLETADO);
        this.modoVivo = false;
        actualizarEtiquetas(paso);
        lienzo.repaint();
    }

    /** Muestra el estado interno en vivo del Max-Heap durante el combate. */
    public void mostrarMonticuloVivo(Monticulo monticulo, String ultimaOperacion) {
        Enemigo[] arr = monticulo.copiaArreglo();
        String op = (ultimaOperacion != null && !ultimaOperacion.isEmpty())
                ? ultimaOperacion
                : "Pirámide sincronizada";
        String desc;
        if (arr.length == 0) {
            desc = "Pirámide vacía — Todos los enemigos han sido derrotados.";
        } else {
            desc = "En la cima [0] está ★ " + arr[0].getNombre() + " (Peligro " + arr[0].getPrioridad() + "). "
                    + "Cada padre arriba es más peligroso que los dos de abajo ("
                    + (monticulo.esMonticuloValido() ? "Pirámide en orden ✔" : "Pendiente reajuste") + ").";
        }
        this.pasoActual = new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.FASE, arr, arr.length > 0 ? 0 : -1, -1, arr.length,
                desc,
                "Pirámide en Vivo · n=" + arr.length,
                "Hijo izq = 2·i + 1 | Hijo der = 2·i + 2 | " + op,
                0, 0, -1
        );
        this.ordenado = false;
        this.modoVivo = true;
        lblFase.setText("Pirámide Max-Heap en Vivo (" + arr.length + " enemigos)");
        lblMetricas.setText("Ver cima: O(1) · Subir/Hundir: O(log n)");
        lblCodigo.setText(pasoActual.getPseudocodigo());
        areaDetalle.setText(desc);
        areaDetalle.setCaretPosition(0);
        lienzo.repaint();
    }

    private void actualizarEtiquetas(PasoOrdenamiento paso) {
        lblFase.setText(paso.getFase());
        lblMetricas.setText("Comp: " + paso.getComparaciones()
                + "  |  Swaps: " + paso.getIntercambios()
                + "  |  O(n log n) · in-place");
        String cod = paso.getPseudocodigo();
        lblCodigo.setText(cod.isEmpty() ? "Peligro (P) = Daño × 8 + max(0, 100 − Vida)" : cod);
        areaDetalle.setText(paso.getDescripcion());
        areaDetalle.setCaretPosition(0);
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
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                g2.drawString("(Sin enemigos activos en el montículo)", 20, 34);
                g2.dispose();
                return;
            }

            int w = getWidth();
            int h = getHeight();
            int areaArbolH = (int) (h * 0.70);

            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.setColor(new Color(148, 163, 184));
            if (ordenado) {
                g2.drawString("Resultado Heap Sort: ordenados de mayor a menor peligro", 14, 20);
            } else if (modoVivo) {
                g2.drawString("Pirámide Max-Heap en tiempo real (el de arriba siempre ≥ sus hijos)", 14, 20);
            } else {
                g2.drawString("Pirámide (árbol binario) · zona activa [0.."
                        + Math.max(0, pasoActual.getLimiteHeap() - 1) + "]", 14, 20);
            }

            // Calcular coordenadas de nodos por nivel
            int niveles = (int) (Math.floor(Math.log(n) / Math.log(2))) + 1;
            int[] cx = new int[n];
            int[] cy = new int[n];

            int topMargin = 54;
            int usableH = Math.max(80, areaArbolH - topMargin - 28);
            int stepY = niveles > 1 ? usableH / (niveles - 1) : 0;

            for (int i = 0; i < n; i++) {
                int nivel = (int) (Math.floor(Math.log(i + 1) / Math.log(2)));
                int inicioNivel = (1 << nivel) - 1;
                int posEnNivel = i - inicioNivel;
                int maxEnNivel = 1 << nivel;
                double fraccion = (posEnNivel + 0.5) / maxEnNivel;
                cx[i] = (int) (32 + fraccion * (w - 64));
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

            // Dibujar nodos del arbol con indice [i]
            int maxPorFila = Math.max(2, 1 << Math.max(1, niveles - 1));
            int nodoW = Math.min(162, Math.max(68, (w - 64) / maxPorFila - 10));
            int nodoH = 52;

            for (int i = 0; i < n; i++) {
                Color relleno = colorRellenoNodo(i);
                Color borde = colorBordeNodo(i);

                int x = cx[i] - nodoW / 2;
                int y = cy[i] - nodoH / 2;

                g2.setColor(relleno);
                g2.fillRoundRect(x, y, nodoW, nodoH, 12, 12);

                g2.setStroke(new BasicStroke(esResaltado(i) || (i == 0 && (modoVivo || ordenado)) ? 2.8f : 1.5f));
                g2.setColor(borde);
                g2.drawRoundRect(x, y, nodoW, nodoH, 12, 12);

                g2.setFont(new Font("SansSerif", Font.BOLD, nodoW < 110 ? 11 : 12));
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                String pref = (i == 0 && (modoVivo || ordenado)) ? "★[" + i + "] " : "[" + i + "] ";
                String linea1 = pref + arr[i].getNombre();
                if (fm.stringWidth(linea1) > nodoW - 8) {
                    linea1 = pref + arr[i].getNombre().split(" ")[0];
                }
                if (fm.stringWidth(linea1) > nodoW - 8) {
                    linea1 = "[" + i + "] P=" + arr[i].getPrioridad();
                }
                g2.drawString(linea1, cx[i] - fm.stringWidth(linea1) / 2, y + 20);

                g2.setFont(new Font("Monospaced", Font.BOLD, nodoW < 110 ? 11 : 12));
                g2.setColor(new Color(253, 224, 71));
                FontMetrics fm2 = g2.getFontMetrics();
                String linea2 = "P=" + arr[i].getPrioridad() + " · ATQ " + arr[i].getDanoEfectivo();
                if (fm2.stringWidth(linea2) > nodoW - 8) {
                    linea2 = "P=" + arr[i].getPrioridad();
                }
                g2.drawString(linea2, cx[i] - fm2.stringWidth(linea2) / 2, y + 40);
            }

            // Dibujar tira de arreglo en memoria con frontera Heap | Ordenado
            int arrY = areaArbolH + 6;
            int lim = pasoActual.getLimiteHeap();
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.setColor(new Color(148, 163, 184));
            String tituloArr = (!ordenado && !modoVivo && lim < n)
                    ? "Fila en memoria:   Pirámide activa [0.." + (lim - 1) + "]   |   Ya ordenados [" + lim + ".." + (n - 1) + "]"
                    : "Fila en memoria [0.." + (n - 1) + "]:";
            g2.drawString(tituloArr, 14, arrY + 12);

            int gap = 8;
            int cellW = Math.max(38, (w - 28 - (n - 1) * gap) / n);
            int cellH = 48;
            int cellTop = arrY + 20;

            for (int i = 0; i < n; i++) {
                int cellX = 14 + i * (cellW + gap);
                if (!ordenado && !modoVivo && i == lim && lim > 0 && lim < n) {
                    Stroke prev = g2.getStroke();
                    g2.setStroke(STROKE_DASH);
                    g2.setColor(BORDE_DORADO);
                    int divX = cellX - gap / 2;
                    g2.drawLine(divX, cellTop - 4, divX, cellTop + cellH + 4);
                    g2.setStroke(prev);
                }

                g2.setColor(colorRellenoNodo(i));
                g2.fillRoundRect(cellX, cellTop, cellW, cellH, 9, 9);
                g2.setColor(colorBordeNodo(i));
                g2.setStroke(new BasicStroke(esResaltado(i) ? 2.4f : 1.2f));
                g2.drawRoundRect(cellX, cellTop, cellW, cellH, 9, 9);

                g2.setFont(new Font("Monospaced", Font.BOLD, 11));
                g2.setColor(new Color(226, 232, 240));
                String idxTxt = "[" + i + "] " + arr[i].getNombre().split(" ")[0];
                FontMetrics fmC = g2.getFontMetrics();
                if (fmC.stringWidth(idxTxt) > cellW - 6) {
                    idxTxt = "[" + i + "]";
                }
                g2.drawString(idxTxt, cellX + (cellW - fmC.stringWidth(idxTxt)) / 2, cellTop + 18);

                g2.setColor(new Color(253, 224, 71));
                String pTxt = "P=" + arr[i].getPrioridad();
                g2.drawString(pTxt, cellX + (cellW - g2.getFontMetrics().stringWidth(pTxt)) / 2, cellTop + 37);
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
            if (modoVivo) {
                return idx == 0 ? NODO_COMPLETADO : NODO_NORMAL;
            }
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
                if (tipo == PasoOrdenamiento.Tipo.OK) {
                    return NODO_OK;
                }
            }
            if (idx >= pasoActual.getLimiteHeap()) {
                return NODO_FIJADO;
            }
            return NODO_NORMAL;
        }

        private Color colorBordeNodo(int idx) {
            if (modoVivo) {
                return idx == 0 ? BORDE_DORADO : BORDE_NORMAL;
            }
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
                if (tipo == PasoOrdenamiento.Tipo.OK) {
                    return BORDE_FIJADO;
                }
            }
            if (idx >= pasoActual.getLimiteHeap()) {
                return BORDE_FIJADO;
            }
            return BORDE_NORMAL;
        }
    }
}
