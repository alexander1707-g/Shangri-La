import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Escenario animado de combate en el Castillo de Valen.
 * Renderiza al Cazador de Reliquias a la izquierda y a los guardianes huecos
 * a la derecha en formacion tactica, gestionando sus 4 estados visuales:
 * QUIETO, ATACANDO, RECIBIENDO_DANO y MUERTO (lapida compartida).
 */
public class ArenaCombatePanel extends JPanel {

    private static class TextoFlotante {
        String texto;
        Color color;
        double x;
        double y;
        int vidaFrames;
        final int maxFrames;

        TextoFlotante(String texto, Color color, double x, double y, int maxFrames) {
            this.texto = texto;
            this.color = color;
            this.x = x;
            this.y = y;
            this.vidaFrames = maxFrames;
            this.maxFrames = maxFrames;
        }
    }

    private final Jugador jugador;
    private final List<Enemigo> todosLosEnemigos;
    private final List<Rectangle> hitboxesEnemigos = new ArrayList<>();
    private final List<TextoFlotante> textosFlotantes = new ArrayList<>();
    /** Frames restantes de la animacion de aparicion de los enemigos invocados. */
    private final Map<Enemigo, Integer> aparicion = new HashMap<>();

    /** Escenario del combate (fondo de la arena). */
    public enum Ambiente { CASTILLO, JARDIN_CRISTAL, COSTA, TUMBA }

    private Ambiente ambiente = Ambiente.CASTILLO;

    private Enemigo enemigoSeleccionado;
    private Enemigo enemigoPrioritario;
    private Consumer<Enemigo> onSeleccionarEnemigo;

    private final Timer timerAnimacion;
    private int tick = 0;

    // Temporizadores visuales de efectos en pantalla
    private int framesEfectoCorteJugador = 0;
    private boolean efectoAreaJugador = false;
    private int framesEfectoEscudoJugador = 0;
    private int framesEfectoAtaqueEnemigo = 0;
    private boolean efectoHabilidadEnemiga = false;
    private Point puntoImpactoActual = null;

    public ArenaCombatePanel(Jugador jugador, List<Enemigo> enemigosIniciales) {
        this.jugador = jugador;
        this.todosLosEnemigos = new ArrayList<>(enemigosIniciales);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                for (int i = 0; i < hitboxesEnemigos.size() && i < todosLosEnemigos.size(); i++) {
                    Enemigo cand = todosLosEnemigos.get(i);
                    if (cand != null && cand.estaVivo() && hitboxesEnemigos.get(i).contains(e.getPoint())) {
                        enemigoSeleccionado = cand;
                        if (onSeleccionarEnemigo != null) {
                            onSeleccionarEnemigo.accept(cand);
                        }
                        repaint();
                        break;
                    }
                }
            }
        });

        this.timerAnimacion = new Timer(33, e -> {
            tick++;
            if (framesEfectoCorteJugador > 0) framesEfectoCorteJugador--;
            if (framesEfectoEscudoJugador > 0) framesEfectoEscudoJugador--;
            if (framesEfectoAtaqueEnemigo > 0) framesEfectoAtaqueEnemigo--;
            aparicion.replaceAll((en, f) -> Math.max(0, f - 1));
            avanzarEmbestidas();

            Iterator<TextoFlotante> it = textosFlotantes.iterator();
            while (it.hasNext()) {
                TextoFlotante tf = it.next();
                tf.y -= 1.15;
                tf.vidaFrames--;
                if (tf.vidaFrames <= 0) {
                    it.remove();
                }
            }
            repaint();
        });
        this.timerAnimacion.start();
    }

    public void setAmbiente(Ambiente ambiente) {
        this.ambiente = ambiente == null ? Ambiente.CASTILLO : ambiente;
        repaint();
    }

    /** Texto flotante sobre un enemigo (ej. "CARGANDO", "EXPUESTO"). */
    public void mostrarTextoSobre(Enemigo e, String texto, Color color) {
        int idx = todosLosEnemigos.indexOf(e);
        if (idx >= 0) {
            Point p = calcularCentroEnemigo(idx);
            agregarTextoFlotante(texto, color, p.x, p.y - (e.esJefe() ? 78 : 56));
        }
    }

    public void mostrarTextoSobreJugador(String texto, Color color) {
        Point pj = calcularCentroJugador();
        agregarTextoFlotante(texto, color, pj.x, pj.y - 58);
    }

    public void detenerAnimaciones() {
        if (timerAnimacion != null && timerAnimacion.isRunning()) {
            timerAnimacion.stop();
        }
    }

    public void actualizarReferencias(Enemigo seleccionado, Enemigo prioritario) {
        this.enemigoSeleccionado = seleccionado;
        this.enemigoPrioritario = prioritario;
        repaint();
    }

    public void setOnSeleccionarEnemigo(Consumer<Enemigo> listener) {
        this.onSeleccionarEnemigo = listener;
    }

    // ---------- Disparadores de animaciones de estado ----------

    public void animarAtaqueJugador(Enemigo objetivo, int danoInfligido, boolean esArea) {
        // Los que caen con este golpe siguen "vivos" en pantalla hasta que llegue el impacto
        for (Enemigo en : todosLosEnemigos) {
            if (en != null && !en.estaVivo() && (esArea || en == objetivo)
                    && !yaCaidos.contains(en)) {
                retenidos.add(en);
            }
        }
        Point pj = calcularCentroJugador();
        double vx, vy;
        int idx = (objetivo == null) ? -1 : todosLosEnemigos.indexOf(objetivo);
        if (esArea || idx < 0) {
            double sx = 0, sy = 0; int c = 0;
            for (int i = 0; i < todosLosEnemigos.size(); i++) {
                if (todosLosEnemigos.get(i) != null) { Point q = calcularCentroEnemigo(i); sx += q.x; sy += q.y; c++; }
            }
            vx = c == 0 ? 0 : (sx / c - pj.x) * 0.55;
            vy = c == 0 ? 0 : (sy / c - pj.y) * 0.55;
        } else {
            Point pe = calcularCentroEnemigo(idx);
            int hueco = objetivo.esJefe() ? 96 : 70;
            vx = pe.x - hueco - pj.x;
            vy = pe.y - pj.y;
        }
        lanzarEmbestida(dashJugador, vx, vy,
                () -> impactoJugador(objetivo, danoInfligido, esArea), null);
    }

    private final java.util.Set<Enemigo> yaCaidos = new java.util.HashSet<>();

    private void impactoJugador(Enemigo objetivo, int danoInfligido, boolean esArea) {
        retenidos.clear();
        for (Enemigo en : todosLosEnemigos) {
            if (en != null && !en.estaVivo()) yaCaidos.add(en);
        }
        jugador.setEstadoSprite(EstadoSprite.ATACANDO);
        this.efectoAreaJugador = esArea;
        this.framesEfectoCorteJugador = 16;

        GestorSonidos.reproducir(esArea ? GestorSonidos.Efecto.TORBELLINO : GestorSonidos.Efecto.GOLPE_JUGADOR);
        boolean hayBajas = false;
        if (esArea) {
            for (Enemigo en : todosLosEnemigos) {
                if (en != null && !en.estaVivo() && en.getEstadoSprite() != EstadoSprite.MUERTO) {
                    hayBajas = true;
                }
            }
        } else if (objetivo != null && !objetivo.estaVivo()) {
            hayBajas = true;
        }
        if (hayBajas) {
            Timer sonidoBaja = new Timer(260, e -> GestorSonidos.reproducir(GestorSonidos.Efecto.ENEMIGO_DERROTADO));
            sonidoBaja.setRepeats(false);
            sonidoBaja.start();
        }

        if (esArea) {
            for (int i = 0; i < todosLosEnemigos.size(); i++) {
                Enemigo e = todosLosEnemigos.get(i);
                if (e == null) {
                    continue;
                }
                if (e.estaVivo()) {
                    e.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
                    Point p = calcularCentroEnemigo(i);
                    agregarTextoFlotante("-" + danoInfligido, new Color(250, 204, 21), p.x, p.y - 38);
                } else {
                    e.setEstadoSprite(EstadoSprite.MUERTO);
                }
            }
        } else if (objetivo != null) {
            if (objetivo.estaVivo()) {
                objetivo.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
            } else {
                objetivo.setEstadoSprite(EstadoSprite.MUERTO);
            }
            int idx = todosLosEnemigos.indexOf(objetivo);
            if (idx >= 0) {
                Point p = calcularCentroEnemigo(idx);
                this.puntoImpactoActual = p;
                agregarTextoFlotante("-" + danoInfligido, new Color(250, 204, 21), p.x, p.y - 38);
            }
        }

        Timer resetTimer = new Timer(560, e -> {
            if (jugador.estaVivo()) {
                jugador.setEstadoSprite(EstadoSprite.QUIETO);
            }
            for (Enemigo en : todosLosEnemigos) {
                if (en == null) {
                    continue;
                }
                if (en.estaVivo()) {
                    en.setEstadoSprite(EstadoSprite.QUIETO);
                } else {
                    en.setEstadoSprite(EstadoSprite.MUERTO);
                }
            }
            repaint();
        });
        resetTimer.setRepeats(false);
        resetTimer.start();
    }

    public void animarSoporteJugador(String etiqueta) {
        jugador.setEstadoSprite(EstadoSprite.ATACANDO);
        this.framesEfectoEscudoJugador = 22;
        GestorSonidos.reproducir(GestorSonidos.Efecto.ESCUDO);
        Point pj = calcularCentroJugador();
        agregarTextoFlotante(etiqueta, new Color(74, 222, 128), pj.x, pj.y - 46);

        Timer resetTimer = new Timer(560, e -> {
            if (jugador.estaVivo()) {
                jugador.setEstadoSprite(EstadoSprite.QUIETO);
            }
            repaint();
        });
        resetTimer.setRepeats(false);
        resetTimer.start();
    }

    public void animarAtaqueEnemigo(Enemigo atacante, int danoRecibido, boolean esHabilidad) {
        int idx = (atacante == null) ? -1 : todosLosEnemigos.indexOf(atacante);
        if (idx < 0) {
            impactoEnemigo(atacante, danoRecibido, esHabilidad);
            return;
        }
        Point pj = calcularCentroJugador();
        Point pe = calcularCentroEnemigo(idx);
        int hueco = atacante.esJefe() ? 96 : 70;
        lanzarEmbestida(dashDe(atacante), pj.x + hueco - pe.x, pj.y - pe.y,
                () -> impactoEnemigo(atacante, danoRecibido, esHabilidad), null);
    }

    private void impactoEnemigo(Enemigo atacante, int danoRecibido, boolean esHabilidad) {
        if (atacante != null && atacante.estaVivo()) {
            atacante.setEstadoSprite(EstadoSprite.ATACANDO);
        }
        if (jugador.estaVivo()) {
            jugador.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
        } else {
            jugador.setEstadoSprite(EstadoSprite.MUERTO);
        }

        this.framesEfectoAtaqueEnemigo = 18;
        this.efectoHabilidadEnemiga = esHabilidad;
        GestorSonidos.reproducir(esHabilidad ? GestorSonidos.Efecto.HABILIDAD_ENEMIGA : GestorSonidos.Efecto.GOLPE_ENEMIGO);

        Point pj = calcularCentroJugador();
        agregarTextoFlotante("-" + danoRecibido + " HP", new Color(248, 113, 113), pj.x, pj.y - 44);

        Timer resetTimer = new Timer(620, e -> {
            if (atacante != null) {
                atacante.setEstadoSprite(atacante.estaVivo() ? EstadoSprite.QUIETO : EstadoSprite.MUERTO);
            }
            if (jugador.estaVivo()) {
                jugador.setEstadoSprite(EstadoSprite.QUIETO);
            } else {
                jugador.setEstadoSprite(EstadoSprite.MUERTO);
            }
            repaint();
        });
        resetTimer.setRepeats(false);
        resetTimer.start();
    }


    // ---------- Motor de embestidas (acercarse, golpear y volver) ----------
    private static final class Embestida {
        final java.awt.geom.Point2D.Double salida;   // desplazamiento que se dibuja
        final double vx, vy;                         // vector completo hasta el objetivo
        final Runnable alImpactar, alTerminar;
        int frame = -1;
        Embestida(java.awt.geom.Point2D.Double salida, double vx, double vy, Runnable i, Runnable t) {
            this.salida = salida; this.vx = vx; this.vy = vy; this.alImpactar = i; this.alTerminar = t;
        }
    }
    private static final int IDA = 6, PAUSA = 4, VUELTA = 7;
    private final List<Embestida> embestidas = new ArrayList<>();
    private final java.awt.geom.Point2D.Double dashJugador = new java.awt.geom.Point2D.Double();
    private final Map<Enemigo, java.awt.geom.Point2D.Double> dashEnemigos = new HashMap<>();
    private final java.util.Set<Enemigo> retenidos = new java.util.HashSet<>();   // muertos que aun se ven vivos

    private java.awt.geom.Point2D.Double dashDe(Enemigo e) {
        return dashEnemigos.computeIfAbsent(e, k -> new java.awt.geom.Point2D.Double());
    }

    private void lanzarEmbestida(java.awt.geom.Point2D.Double salida, double vx, double vy,
                                 Runnable impacto, Runnable fin) {
        embestidas.add(new Embestida(salida, vx, vy, impacto, fin));
    }

    private static double suave(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private void avanzarEmbestidas() {
        for (Embestida em : new ArrayList<>(embestidas)) {
            if (em.frame < 0) {
                boolean ocupado = false;
                for (Embestida o : embestidas) {
                    if (o != em && o.frame >= 0 && o.salida == em.salida) { ocupado = true; break; }
                }
                if (ocupado) continue;
                em.frame = 0;
            } else {
                em.frame++;
            }
            double p;
            if (em.frame <= IDA) p = suave(em.frame / (double) IDA);
            else if (em.frame <= IDA + PAUSA) p = 1;
            else p = 1 - suave((em.frame - IDA - PAUSA) / (double) VUELTA);
            em.salida.x = em.vx * p;
            em.salida.y = em.vy * p;
            if (em.frame == IDA && em.alImpactar != null) em.alImpactar.run();
            if (em.frame >= IDA + PAUSA + VUELTA) {
                em.salida.x = 0; em.salida.y = 0;
                embestidas.remove(em);
                if (em.alTerminar != null) em.alTerminar.run();
            }
        }
    }

    /** El Cazador golpea uno por uno a los objetivos; alImpactar aplica el dano y devuelve cuanto fue. */
    public void animarGolpesSecuenciales(List<Enemigo> objetivos,
                                         java.util.function.ToIntFunction<Enemigo> alImpactar,
                                         Runnable alTerminar) {
        if (objetivos.isEmpty()) {
            if (alTerminar != null) alTerminar.run();
            return;
        }
        Enemigo obj = objetivos.get(0);
        List<Enemigo> resto = objetivos.subList(1, objetivos.size());
        int idx = todosLosEnemigos.indexOf(obj);
        if (idx < 0) {
            animarGolpesSecuenciales(new ArrayList<>(resto), alImpactar, alTerminar);
            return;
        }
        Point pj = calcularCentroJugador();
        Point pe = calcularCentroEnemigo(idx);
        int hueco = obj.esJefe() ? 96 : 70;
        lanzarEmbestida(dashJugador, pe.x - hueco - pj.x, pe.y - pj.y, () -> {
            int dano = alImpactar.applyAsInt(obj);
            if (!obj.estaVivo()) yaCaidos.add(obj);
            jugador.setEstadoSprite(EstadoSprite.ATACANDO);
            if (obj.estaVivo()) obj.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
            efectoAreaJugador = false;
            framesEfectoCorteJugador = 16;
            puntoImpactoActual = calcularCentroEnemigo(idx);
            GestorSonidos.reproducir(GestorSonidos.Efecto.GOLPE_JUGADOR);
            agregarTextoFlotante("-" + dano, new Color(250, 204, 21), pe.x, pe.y - 38);
        }, () -> {
            if (jugador.estaVivo()) jugador.setEstadoSprite(EstadoSprite.QUIETO);
            if (obj.estaVivo()) obj.setEstadoSprite(EstadoSprite.QUIETO);
            animarGolpesSecuenciales(new ArrayList<>(resto), alImpactar, alTerminar);
        });
    }

    private void agregarTextoFlotante(String texto, Color color, double x, double y) {
        textosFlotantes.add(new TextoFlotante(texto, color, x, y, 28));
    }

    // ---------- Posicionamiento y Renderizado ----------

    private Point calcularCentroJugador() {
        int w = Math.max(300, getWidth());
        int h = Math.max(220, getHeight());
        if (ambiente == Ambiente.COSTA) {
            return new Point((int) (w * 0.21), (int) (h * 0.80) - 52);   // sobre el muelle
        }
        return new Point((int) (w * 0.21), (int) (h * 0.62));
    }

    private Point calcularCentroEnemigo(int index) {
        int w = Math.max(300, getWidth());
        int h = Math.max(220, getHeight());
        int n = todosLosEnemigos.size();   // incluye los huecos reservados para invocados

        // Formacion de JEFE (1 a 3 enemigos): el jefe al fondo y sus invocados a los flancos
        if (n <= 3) {
            if (index == 0) {
                double fx = (n == 1) ? 0.68 : 0.76;
                return new Point((int) (w * fx), (int) (h * 0.52));
            }
            double fy = (index == 1) ? 0.26 : 0.78;
            return new Point((int) (w * 0.54), (int) (h * fy));
        }

        // COSTA: los 5 enemigos de pie sobre el muelle, en dos filas (3 atras, 2 adelante)
        if (ambiente == Ambiente.COSTA && n == 5) {
            double[] fx = {0.50, 0.65, 0.80, 0.575, 0.725};
            double[] fp = {0.66, 0.66, 0.66, 0.88, 0.88};      // altura de los pies
            return new Point((int) (w * fx[index]), (int) (h * fp[index]) - 42);
        }

        // Formacion en 2 columnas en la mitad derecha de la arena, centrada en vertical
        int filas = (n + 1) / 2;
        int col = index % 2;
        int row = index / 2;
        int baseX = (int) (w * 0.56) + col * (int) (w * 0.23);
        int baseY = (int) (h * 0.53) + (int) ((row - (filas - 1) / 2.0) * (h * 0.23));
        return new Point(baseX, baseY);
    }

    // ---------- Invocaciones: espacios reservados y entrada de nuevos enemigos ----------

    /** Reserva sitio en la formacion para enemigos que apareceran mas adelante. */
    public void reservarEspacios(int total) {
        while (todosLosEnemigos.size() < total) {
            todosLosEnemigos.add(null);
        }
    }

    /** Hace aparecer a un enemigo invocado en un hueco libre (junto a su invocador si se puede). */
    public void agregarEnemigo(Enemigo nuevo, Enemigo invocador) {
        int destino = -1;
        int preferido = todosLosEnemigos.indexOf(invocador) + 1;
        if (preferido > 0 && preferido < todosLosEnemigos.size() && todosLosEnemigos.get(preferido) == null) {
            destino = preferido;
        }
        for (int i = 0; destino < 0 && i < todosLosEnemigos.size(); i++) {
            if (todosLosEnemigos.get(i) == null) {
                destino = i;
            }
        }
        if (destino < 0) {
            todosLosEnemigos.add(nuevo);
            destino = todosLosEnemigos.size() - 1;
        } else {
            todosLosEnemigos.set(destino, nuevo);
        }

        aparicion.put(nuevo, 26);
        Point p = calcularCentroEnemigo(destino);
        agregarTextoFlotante("¡INVOCADO!", new Color(192, 132, 252), p.x, p.y - 56);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        switch (ambiente) {
            case JARDIN_CRISTAL: dibujarAtmosferaJardin(g2, w, h); break;
            case COSTA: dibujarAtmosferaCosta(g2, w, h); break;
            case TUMBA: dibujarAtmosferaTumba(g2, w, h); break;
            default: dibujarAtmosferaCastillo(g2, w, h); break;
        }
        dibujarJugador(g2);
        dibujarEnemigos(g2);
        dibujarEfectosVisuales(g2);
        dibujarTextosFlotantes(g2);

        g2.dispose();
    }

    private void dibujarAtmosferaJardin(Graphics2D g2, int w, int h) {
        // Cristales dorados creciendo del suelo
        for (int i = 0; i < 9; i++) {
            int cx = (int) (w * (0.06 + i * 0.115));
            int alto = (int) (h * (0.22 + ((i * 37) % 5) * 0.06));
            int base = (int) (h * 0.80);
            Polygon cristal = new Polygon(
                    new int[]{cx - 12, cx, cx + 12}, new int[]{base, base - alto, base}, 3);
            g2.setColor(new Color(250, 204, 21, 40));
            g2.fillPolygon(cristal);
            g2.setColor(new Color(253, 224, 71, 90));
            g2.drawPolygon(cristal);
        }
        // Destellos
        for (int i = 0; i < 14; i++) {
            int sx = (i * 97 + tick) % Math.max(1, w);
            int sy = (int) (h * (0.15 + ((i * 53) % 60) / 100.0));
            int a = 40 + (int) (40 * Math.sin((tick + i * 9) * 0.15));
            g2.setColor(new Color(253, 224, 71, Math.max(0, a)));
            g2.fillOval(sx, sy, 4, 4);
        }
    }

    private void dibujarAtmosferaCostaProcedural(Graphics2D g2, int w, int h) {
        // Cielo gris-verdoso y luna
        g2.setColor(new Color(20, 60, 70, 70));
        g2.fillRect(0, 0, w, (int) (h * 0.45));
        g2.setColor(new Color(203, 213, 225, 50));
        g2.fillOval((int) (w * 0.78), (int) (h * 0.06), 54, 54);
        // Mar con olas
        int horizonte = (int) (h * 0.45);
        g2.setColor(new Color(15, 70, 90, 110));
        g2.fillRect(0, horizonte, w, (int) (h * 0.22));
        g2.setColor(new Color(120, 200, 210, 70));
        g2.setStroke(new BasicStroke(2f));
        for (int fila = 0; fila < 4; fila++) {
            int y = horizonte + 10 + fila * (int) (h * 0.045);
            for (int x = -40; x < w + 40; x += 46) {
                int ox = x + ((tick * (fila + 1)) % 46);
                g2.drawArc(ox, y, 30, 8, 0, 180);
            }
        }
        // Muelle de madera y arena
        g2.setColor(new Color(87, 65, 40, 120));
        g2.fillRect(0, (int) (h * 0.67), w, (int) (h * 0.33));
        g2.setColor(new Color(41, 30, 18, 150));
        for (int x = 0; x < w; x += 38) {
            g2.drawLine(x, (int) (h * 0.67), x - 14, h);
        }
        // Niebla marina
        g2.setColor(new Color(148, 200, 190, 22));
        for (int i = 0; i < 5; i++) {
            int mx = ((tick * 2 + i * 210) % (w + 220)) - 110;
            g2.fillOval(mx, (int) (h * (0.30 + (i % 3) * 0.18)), 190, 30);
        }
    }


    // ---- Alineacion de pies: los PNG tienen margen transparente debajo del cuerpo ----
    private final Map<BufferedImage, Double> margenInferior = new HashMap<>();

    /** Pixeles que hay que bajar el sprite para que los pies toquen la base de su casilla. */
    private int holguraPies(BufferedImage img, int tam) {
        Double f = margenInferior.get(img);
        if (f == null) {
            int ultima = -1;
            int ancho = img.getWidth(), alto = img.getHeight();
            for (int y = alto - 1; y >= 0 && ultima < 0; y--) {
                for (int x = 0; x < ancho; x++) {
                    if (((img.getRGB(x, y) >>> 24) & 0xFF) > 40) { ultima = y; break; }
                }
            }
            f = (ultima < 0) ? 0.0 : (alto - 1 - ultima) / (double) alto;
            margenInferior.put(img, f);
        }
        return (int) Math.round(f * tam);
    }

    private BufferedImage fondoCosta;
    private boolean fondoCostaIntentado;

    private BufferedImage cargarFondoCosta() {
        if (!fondoCostaIntentado) {
            fondoCostaIntentado = true;
            String[] rutas = {"sprites/fondo_costa.png", "src/sprites/fondo_costa.png",
                    "Shangri-La Frontier/sprites/fondo_costa.png"};
            for (String r : rutas) {
                try {
                    java.io.File f = new java.io.File(r);
                    if (f.exists()) { fondoCosta = javax.imageio.ImageIO.read(f); break; }
                } catch (Exception ignorado) { }
            }
        }
        return fondoCosta;
    }

    private void dibujarAtmosferaCosta(Graphics2D g2, int w, int h) {
        BufferedImage bg = cargarFondoCosta();
        if (bg == null) { dibujarAtmosferaCostaProcedural(g2, w, h); return; }
        double esc = Math.max(w / (double) bg.getWidth(), h / (double) bg.getHeight());
        int dw = (int) Math.ceil(bg.getWidth() * esc), dh = (int) Math.ceil(bg.getHeight() * esc);
        int luna = (int) (dw * 0.746);                    // la luna queda visible a la derecha
        int ox = Math.max(0, Math.min(dw - w, luna - (int) (w * 0.80)));
        int oy = dh - h;                                  // anclado abajo: el muelle siempre llena el suelo
        g2.drawImage(bg, -ox, -oy, dw, dh, null);
        g2.setColor(new Color(148, 200, 190, 22));        // niebla marina animada
        for (int i = 0; i < 4; i++) {
            int mx = ((tick * 2 + i * 210) % (w + 220)) - 110;
            g2.fillOval(mx, (int) (h * (0.32 + (i % 3) * 0.12)), 190, 30);
        }
    }

    private void dibujarAtmosferaTumba(Graphics2D g2, int w, int h) {
        // Columnas rotas y arco de piedra
        g2.setColor(new Color(60, 52, 70, 110));
        for (int i = 0; i < 5; i++) {
            int cx = (int) (w * (0.08 + i * 0.21));
            int alto = (int) (h * (0.55 + (i % 2) * 0.12));
            g2.fillRect(cx - 14, (int) (h * 0.80) - alto, 28, alto);
        }
        g2.setColor(new Color(110, 90, 140, 120));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect((int) (w * 0.30), (int) (h * 0.08), (int) (w * 0.62), (int) (h * 0.80), 90, 90);
        // Runas pulsantes
        for (int i = 0; i < 10; i++) {
            int rx = (int) (w * (0.10 + i * 0.085));
            int ry = (int) (h * (0.18 + ((i * 41) % 55) / 100.0));
            int a = 35 + (int) (35 * Math.sin((tick + i * 11) * 0.09));
            g2.setColor(new Color(167, 139, 250, Math.max(0, a)));
            g2.drawRect(rx, ry, 10, 14);
            g2.drawLine(rx + 2, ry + 3, rx + 8, ry + 11);
        }
        // Brasas violetas
        g2.setColor(new Color(192, 132, 252, 40));
        for (int i = 0; i < 8; i++) {
            int mx = (i * 131) % Math.max(1, w);
            int my = h - ((tick * 2 + i * 70) % h);
            g2.fillOval(mx, my, 5, 5);
        }
    }

    private void dibujarAtmosferaCastillo(Graphics2D g2, int w, int h) {
        // Siluetas de arcos goticos del Castillo de Valen al fondo
        g2.setColor(new Color(28, 39, 75, 95));
        int numArcos = 4;
        int anchoArco = w / numArcos;
        for (int i = 0; i < numArcos; i++) {
            int ax = i * anchoArco + 18;
            g2.drawRoundRect(ax, 24, anchoArco - 36, (int) (h * 0.68), 48, 48);
        }

        // Niebla de eter desplazandose suavemente
        g2.setColor(new Color(56, 189, 248, 18));
        for (int i = 0; i < 6; i++) {
            int mx = ((tick * 2 + i * 170) % (w + 180)) - 90;
            int my = (int) (h * (0.25 + (i % 3) * 0.22));
            g2.fillOval(mx, my, 150, 28);
        }
    }

    private void dibujarJugador(Graphics2D g2) {
        Point centro = calcularCentroJugador();
        EstadoSprite estado = jugador.getEstadoSprite();
        BufferedImage sprite = GestorSprites.obtenerSpriteJugador(estado);

        int offsetX = 0;
        int offsetY = 0;
        if (estado == EstadoSprite.QUIETO) {
            offsetY = (int) Math.round(Math.sin(tick * 0.14) * 3.0);
        } else if (estado == EstadoSprite.ATACANDO) {
            offsetX = 28;
            offsetY = -4;
        } else if (estado == EstadoSprite.RECIBIENDO_DANO) {
            offsetX = -10 + ((tick % 2 == 0) ? -4 : 4);
        }

        int tam = 104;
        int drawX = centro.x - tam / 2 + offsetX + (int) Math.round(dashJugador.x);
        int drawY = centro.y - tam / 2 + offsetY + (int) Math.round(dashJugador.y);

        // Aura de eter bajo el Cazador
        if (estado != EstadoSprite.MUERTO) {
            g2.setColor(new Color(56, 189, 248, 45));
            g2.fillOval(drawX + 14, drawY + tam - 18, tam - 28, 18);
        }

        // Veneno
        if (jugador.estaEnvenenado() && estado != EstadoSprite.MUERTO) {
            int a = 55 + (int) (35 * Math.sin(tick * 0.25));
            g2.setColor(new Color(132, 204, 22, a));
            g2.fillOval(drawX - 4, drawY - 2, tam + 8, tam + 4);
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.setColor(new Color(163, 230, 53));
            g2.drawString("☠", drawX + tam - 8, drawY + 6 - (int) (3 * Math.sin(tick * 0.3)));
        }

        // Escudo activo (Postura de Vigor)
        if (jugador.getReduccionDanoTurno() > 0 || framesEfectoEscudoJugador > 0) {
            g2.setColor(new Color(74, 222, 128, 55));
            g2.fillOval(drawX - 6, drawY - 4, tam + 12, tam + 8);
            g2.setColor(new Color(74, 222, 128, 180));
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(drawX - 6, drawY - 4, tam + 12, tam + 8);
        }

        // El sprite del Cazador puede ser mas ancho que alto (p. ej. el tajo del ataque):
        // se dibuja conservando su proporcion, con el centro del cuerpo sobre drawX + tam / 2.
        int spriteAncho = Math.round(tam * (float) sprite.getWidth() / sprite.getHeight());
        int spriteX = drawX + tam / 2 - spriteAncho / 2;
        Graphics2D gPixel = (Graphics2D) g2.create();
        gPixel.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                sprite.getHeight() > 64
                        ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                        : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gPixel.drawImage(sprite, spriteX, drawY + holguraPies(sprite, tam), spriteAncho, tam, null);
        gPixel.dispose();

        // Nombre del Cazador
        dibujarPlacaNombre(g2,
                (estado == EstadoSprite.MUERTO ? "✝ " : "") + jugador.getNombre(),
                drawX + tam / 2, drawY + tam + 14,
                estado == EstadoSprite.MUERTO ? new Color(148, 163, 184) : new Color(56, 189, 248),
                false);
    }

    private void dibujarEnemigos(Graphics2D g2) {
        hitboxesEnemigos.clear();

        for (int i = 0; i < todosLosEnemigos.size(); i++) {
            Enemigo e = todosLosEnemigos.get(i);
            if (e == null) {                       // hueco reservado: aun no hay nadie
                hitboxesEnemigos.add(new Rectangle());
                continue;
            }
            Point centro = calcularCentroEnemigo(i);
            java.awt.geom.Point2D.Double dsh = dashDe(e);
            centro = new Point(centro.x + (int) Math.round(dsh.x), centro.y + (int) Math.round(dsh.y));
            EstadoSprite estado = retenidos.contains(e) ? EstadoSprite.QUIETO : e.getEstadoSprite();
            BufferedImage sprite = GestorSprites.obtenerSpriteEnemigo(e, estado);

            int offsetX = 0;
            int offsetY = 0;
            if (estado == EstadoSprite.QUIETO) {
                offsetY = (int) Math.round(Math.sin((tick + i * 7) * 0.14) * 2.5);
            } else if (estado == EstadoSprite.ATACANDO) {
                offsetX = -26;
                offsetY = -3;
            } else if (estado == EstadoSprite.RECIBIENDO_DANO) {
                offsetX = 10 + ((tick % 2 == 0) ? 4 : -4);
            }

            int tam = e.esJefe() ? 136 : 84;
            int drawX = centro.x - tam / 2 + offsetX;
            int drawY = centro.y - tam / 2 + offsetY;
            Rectangle hitbox = new Rectangle(drawX - 8, drawY - 8, tam + 16, tam + 28);
            hitboxesEnemigos.add(hitbox);

            boolean esSel = e.estaVivo() && (e == enemigoSeleccionado);
            boolean esPrio = e.estaVivo() && (e == enemigoPrioritario);

            // Indicador de objetivo fijado o prioritario
            if (esPrio) {
                g2.setColor(new Color(245, 208, 108, 65));
                g2.fillOval(drawX + 8, drawY + tam - 14, tam - 16, 14);
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                g2.setColor(new Color(245, 208, 108));
                g2.drawString("★ PRIORIDAD", centro.x - 42, drawY - 6);
            } else if (esSel) {
                g2.setColor(new Color(56, 189, 248, 55));
                g2.fillOval(drawX + 8, drawY + tam - 14, tam - 16, 14);
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(new Color(56, 189, 248));
                g2.drawString("▼ OBJETIVO", centro.x - 36, drawY - 6);
            }

            if (e.estaVivo() && e.getHabilidad() != null && e.getHabilidad().estaCargando()) {
                double pulso = 0.5 + 0.5 * Math.sin(tick * 0.45);
                int grow = 8 + (int) (14 * pulso);
                g2.setColor(new Color(251, 191, 36, 55 + (int) (60 * pulso)));
                g2.fillOval(drawX - grow, drawY - grow, tam + 2 * grow, tam + 2 * grow);
                g2.setColor(new Color(253, 224, 71, 200));
                g2.setStroke(new BasicStroke(3f));
                g2.drawOval(drawX - grow, drawY - grow, tam + 2 * grow, tam + 2 * grow);
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                String tc = "⚡ IMPACTO EN " + e.getHabilidad().turnosHastaImpacto();
                g2.drawString(tc, centro.x - g2.getFontMetrics().stringWidth(tc) / 2, drawY - 26);
            }
            if (e.estaVivo() && e.isExpuesto()) {
                g2.setColor(new Color(74, 222, 128, 70));
                g2.fillOval(drawX - 6, drawY - 6, tam + 12, tam + 12);
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(new Color(74, 222, 128));
                g2.drawString("EXPUESTO +50%", centro.x - 42, drawY - 20);
            }

            if (estado == EstadoSprite.ATACANDO) {
                g2.setColor(new Color(248, 113, 113, 75));
                g2.fillOval(drawX - 4, drawY - 4, tam + 8, tam + 8);
            }

            // Los sprites grandes (conejos) pueden ser mas anchos que altos: se dibujan
            // conservando su proporcion y centrados sobre el enemigo.
            int spriteAncho = Math.round(tam * (float) sprite.getWidth() / sprite.getHeight());
            int spriteX = drawX + tam / 2 - spriteAncho / 2;
            Graphics2D gPixel = (Graphics2D) g2.create();
            gPixel.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    sprite.getHeight() > 64
                            ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                            : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int framesAparicion = aparicion.getOrDefault(e, 0);
            if (framesAparicion > 0) {
                // Fundido de entrada de los enemigos invocados
                float alfa = 1f - (framesAparicion / 26f);
                gPixel.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.05f, alfa)));
                gPixel.setColor(new Color(192, 132, 252, (int) (150 * (1f - alfa))));
                gPixel.fillOval(drawX - 10, drawY - 10, tam + 20, tam + 20);
            }
            gPixel.drawImage(sprite, spriteX, drawY + holguraPies(sprite, tam), spriteAncho, tam, null);
            gPixel.dispose();

            // Mini barra de vida sobre el sprite si sigue vivo
            if (e.estaVivo()) {
                int bw = e.esJefe() ? 110 : 64;
                int bh = 6;
                int bx = centro.x - bw / 2;
                int by = drawY + tam + 2;
                g2.setColor(new Color(30, 41, 59));
                g2.fillRect(bx, by, bw, bh);
                int fillW = (int) Math.round((double) e.getVida() / Math.max(1, e.getVidaMaxima()) * bw);
                g2.setColor(esPrio ? new Color(245, 158, 11) : new Color(220, 38, 38));
                g2.fillRect(bx, by, fillW, bh);
                g2.setColor(new Color(15, 23, 42));
                g2.drawRect(bx, by, bw, bh);
            }

            String nombreCorto = e.getNombre();
            Color colorPlaca = estado == EstadoSprite.MUERTO
                    ? new Color(148, 163, 184)
                    : (esPrio ? new Color(245, 208, 108) : (esSel ? new Color(56, 189, 248) : new Color(226, 232, 240)));
            dibujarPlacaNombre(g2,
                    (estado == EstadoSprite.MUERTO ? "✝ " : "") + nombreCorto,
                    centro.x, drawY + tam + 20, colorPlaca, esSel || esPrio);
        }
    }

    private void dibujarEfectosVisuales(Graphics2D g2) {
        if (framesEfectoCorteJugador > 0) {
            int alpha = Math.min(255, framesEfectoCorteJugador * 16);
            g2.setColor(new Color(56, 189, 248, alpha));
            g2.setStroke(new BasicStroke(4f));
            if (efectoAreaJugador) {
                int w = getWidth();
                int h = getHeight();
                g2.drawArc((int) (w * 0.45), (int) (h * 0.18), (int) (w * 0.42), (int) (h * 0.65), -75, 150);
                g2.drawArc((int) (w * 0.48), (int) (h * 0.22), (int) (w * 0.36), (int) (h * 0.56), -65, 130);
            } else if (puntoImpactoActual != null) {
                g2.drawArc(puntoImpactoActual.x - 42, puntoImpactoActual.y - 42, 84, 84, -45, 140);
                g2.drawLine(puntoImpactoActual.x - 32, puntoImpactoActual.y + 26,
                        puntoImpactoActual.x + 32, puntoImpactoActual.y - 26);
            }
        }

        if (framesEfectoAtaqueEnemigo > 0) {
            int alpha = Math.min(255, framesEfectoAtaqueEnemigo * 14);
            Point pj = calcularCentroJugador();
            g2.setColor(efectoHabilidadEnemiga
                    ? new Color(251, 146, 60, alpha)
                    : new Color(248, 113, 113, alpha));
            g2.setStroke(new BasicStroke(4f));
            g2.drawLine(pj.x + 34, pj.y - 30, pj.x - 30, pj.y + 30);
            g2.drawArc(pj.x - 40, pj.y - 40, 80, 80, 110, 140);
        }
    }

    private void dibujarTextosFlotantes(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        FontMetrics fm = g2.getFontMetrics();
        for (TextoFlotante tf : textosFlotantes) {
            int alpha = (int) Math.max(0, Math.min(255, (255.0 * tf.vidaFrames) / tf.maxFrames));
            int tx = (int) tf.x - fm.stringWidth(tf.texto) / 2;
            int ty = (int) tf.y;
            g2.setColor(new Color(10, 14, 28, alpha));
            g2.drawString(tf.texto, tx + 2, ty + 2);
            g2.setColor(new Color(tf.color.getRed(), tf.color.getGreen(), tf.color.getBlue(), alpha));
            g2.drawString(tf.texto, tx, ty);
        }
    }

    private void dibujarPlacaNombre(Graphics2D g2, String texto, int centroX, int y, Color colorTexto, boolean resaltado) {
        g2.setFont(new Font("SansSerif", resaltado ? Font.BOLD : Font.PLAIN, 12));
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(texto);
        int px = centroX - tw / 2 - 6;
        int py = y - fm.getAscent();
        g2.setColor(new Color(10, 14, 28, 185));
        g2.fillRoundRect(px, py, tw + 12, fm.getHeight() + 2, 8, 8);
        g2.setColor(colorTexto);
        g2.drawString(texto, centroX - tw / 2, y);
    }
}
