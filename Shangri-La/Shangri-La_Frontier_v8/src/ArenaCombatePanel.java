import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Escenario animado de combate en el Castillo de Valen.
 * Renderiza al Cazador de Reliquias a la izquierda y a los guardianes huecos
 * a la derecha en formacion tactica, integrando cut-ins estilo KOF/SNK All Star,
 * estelas de embestida, destellos de impacto, particulas, muertes animadas y
 * secuencias cinematicas de Victoria y Derrota.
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
    private final Map<Enemigo, Integer> aparicion = new HashMap<>();
    private final Map<Enemigo, Integer> muerteEnemigoFrames = new HashMap<>();
    private final Map<Enemigo, Integer> flashEnemigoFrames = new HashMap<>();
    private final Map<Enemigo, Integer> resetEnemigoFrames = new HashMap<>();
    private int flashJugadorFrames = 0;
    private int resetJugadorFrames = 0;
    private int sonidoBajaFrames = 0;
    private int esquivaDesplazamientoFrames = 0;

    /** Escenario del combate (fondo de la arena). */
    public enum Ambiente { CASTILLO, JARDIN_CRISTAL, COSTA, TUMBA }

    private Ambiente ambiente = Ambiente.CASTILLO;

    private Enemigo enemigoSeleccionado;
    private Enemigo enemigoPrioritario;
    private Consumer<Enemigo> onSeleccionarEnemigo;

    private final Timer timerAnimacion;
    private int tick = 0;

    private final EfectosCombate efectos = new EfectosCombate();

    private static final Font FONT_NOMBRE = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font FONT_NOMBRE_BOLD = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FONT_ETIQUETA = new Font("SansSerif", Font.BOLD, 13);
    private static final Font FONT_PRIORIDAD = new Font("SansSerif", Font.BOLD, 13);
    private static final Font FONT_OBJETIVO = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FONT_FLOTANTE = new Font("SansSerif", Font.BOLD, 18);
    private static final Font FONT_FLOTANTE_POP = new Font("SansSerif", Font.BOLD, 21);

    private static final BasicStroke STROKE_2 = new BasicStroke(2f);
    private static final BasicStroke STROKE_3 = new BasicStroke(3f);
    private static final BasicStroke STROKE_4 = new BasicStroke(4f);

    private static final Color COLOR_SOMBRA_TXT = new Color(10, 14, 28, 185);
    private static final Color COLOR_AURA_CAZADOR = new Color(56, 189, 248, 45);
    private static final Color COLOR_ESCUDO_RELLENO = new Color(74, 222, 128, 55);
    private static final Color COLOR_ESCUDO_BORDE = new Color(74, 222, 128, 180);
    private static final Color COLOR_CIAN = new Color(56, 189, 248);
    private static final Color COLOR_DORADO = new Color(245, 208, 108);
    private static final Color COLOR_CARMESI = new Color(248, 113, 113);
    private static final Color COLOR_ESMERALDA = new Color(74, 222, 128);
    private static final Color COLOR_VIOLETA = new Color(192, 132, 252);
    private static final Color COLOR_NARANJA = new Color(251, 146, 60);
    private static final Color COLOR_LIMA = new Color(132, 204, 22);
    private static final Color COLOR_MUERTO_TXT = new Color(148, 163, 184);
    private static final Color COLOR_NORMAL_TXT = new Color(226, 232, 240);

    private BufferedImage fondoArenaCache;
    private int fondoArenaW = -1;
    private int fondoArenaH = -1;
    private Ambiente fondoArenaAmbiente;

    // Temporizadores visuales de efectos de corte/escudo en pantalla
    private int framesEfectoCorteJugador = 0;
    private boolean efectoAreaJugador = false;
    private int framesEfectoEscudoJugador = 0;
    private int framesEfectoAtaqueEnemigo = 0;
    private boolean efectoHabilidadEnemiga = false;
    private Point puntoImpactoActual = null;
    private Runnable callbackDiferido = null;
    private int callbackDiferidoFrames = 0;

    public ArenaCombatePanel(Jugador jugador, List<Enemigo> enemigosIniciales) {
        this.jugador = jugador;
        this.todosLosEnemigos = new ArrayList<>(enemigosIniciales);
        setOpaque(true);
        setBackground(new Color(14, 20, 42));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        precalentarSprites(enemigosIniciales);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (efectos.haySecuenciaFinalActiva()) {
                    efectos.intentarSaltarFinal();
                    return;
                }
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

        this.timerAnimacion = new Timer(28, e -> avanzarCiclo());
        this.timerAnimacion.start();
    }

    /** Pre-carga sprites del nivel para evitar micro-pausas en el primer cut-in. */
    private void precalentarSprites(List<Enemigo> enemigos) {
        for (EstadoSprite est : EstadoSprite.values()) {
            GestorSprites.obtenerSpriteJugador(est);
        }
        for (Enemigo en : enemigos) {
            if (en != null) {
                for (EstadoSprite est : EstadoSprite.values()) {
                    GestorSprites.obtenerSpriteEnemigo(en, est);
                }
            }
        }
    }

    private void avanzarCiclo() {
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null && !w.isShowing()) {
            return;
        }
        boolean hayAccionActiva = efectos.hayCutInActivo()
                || efectos.haySecuenciaFinalActiva()
                || !embestidas.isEmpty()
                || !muerteEnemigoFrames.isEmpty()
                || callbackDiferidoFrames > 0
                || framesEfectoCorteJugador > 0
                || framesEfectoEscudoJugador > 0
                || framesEfectoAtaqueEnemigo > 0
                || resetJugadorFrames > 0
                || !resetEnemigoFrames.isEmpty();

        if (w != null && !w.isActive() && !hayAccionActiva) {
            return;
        }

        tick++;
        if (framesEfectoCorteJugador > 0) framesEfectoCorteJugador--;
        if (framesEfectoEscudoJugador > 0) framesEfectoEscudoJugador--;
        if (framesEfectoAtaqueEnemigo > 0) framesEfectoAtaqueEnemigo--;
        if (flashJugadorFrames > 0) flashJugadorFrames--;
        if (esquivaDesplazamientoFrames > 0) esquivaDesplazamientoFrames--;

        if (sonidoBajaFrames > 0) {
            sonidoBajaFrames--;
            if (sonidoBajaFrames == 0) {
                GestorSonidos.reproducir(GestorSonidos.Efecto.ENEMIGO_DERROTADO);
            }
        }

        if (resetJugadorFrames > 0) {
            resetJugadorFrames--;
            if (resetJugadorFrames == 0 && jugador.estaVivo()) {
                jugador.setEstadoSprite(EstadoSprite.QUIETO);
            }
        }

        if (!resetEnemigoFrames.isEmpty()) {
            Iterator<Map.Entry<Enemigo, Integer>> itRes = resetEnemigoFrames.entrySet().iterator();
            while (itRes.hasNext()) {
                Map.Entry<Enemigo, Integer> ent = itRes.next();
                int next = ent.getValue() - 1;
                if (next <= 0) {
                    Enemigo en = ent.getKey();
                    if (en != null) {
                        en.setEstadoSprite(en.estaVivo() ? EstadoSprite.QUIETO : EstadoSprite.MUERTO);
                    }
                    itRes.remove();
                } else {
                    ent.setValue(next);
                }
            }
        }

        if (!flashEnemigoFrames.isEmpty()) {
            Iterator<Map.Entry<Enemigo, Integer>> itF = flashEnemigoFrames.entrySet().iterator();
            while (itF.hasNext()) {
                Map.Entry<Enemigo, Integer> ent = itF.next();
                int next = ent.getValue() - 1;
                if (next <= 0) itF.remove();
                else ent.setValue(next);
            }
        }

        if (!muerteEnemigoFrames.isEmpty()) {
            Iterator<Map.Entry<Enemigo, Integer>> itM = muerteEnemigoFrames.entrySet().iterator();
            while (itM.hasNext()) {
                Map.Entry<Enemigo, Integer> ent = itM.next();
                int next = ent.getValue() - 1;
                if (next <= 0) {
                    if (ent.getKey() != null) {
                        ent.getKey().setEstadoSprite(EstadoSprite.MUERTO);
                    }
                    itM.remove();
                } else {
                    ent.setValue(next);
                }
            }
        }

        if (!aparicion.isEmpty()) {
            Iterator<Map.Entry<Enemigo, Integer>> itA = aparicion.entrySet().iterator();
            while (itA.hasNext()) {
                Map.Entry<Enemigo, Integer> ent = itA.next();
                int next = ent.getValue() - 1;
                if (next <= 0) itA.remove();
                else ent.setValue(next);
            }
        }

        efectos.avanzarFrame(Math.max(300, getWidth()), Math.max(220, getHeight()));
        avanzarEmbestidas();

        if (callbackDiferidoFrames > 0) {
            callbackDiferidoFrames--;
            if (callbackDiferidoFrames == 0 && callbackDiferido != null) {
                Runnable cb = callbackDiferido;
                callbackDiferido = null;
                cb.run();
            }
        }

        Iterator<TextoFlotante> it = textosFlotantes.iterator();
        while (it.hasNext()) {
            TextoFlotante tf = it.next();
            tf.y -= 1.25;
            tf.vidaFrames--;
            if (tf.vidaFrames <= 0) {
                it.remove();
            }
        }
        repaint();
    }

    public boolean intentarSaltarFinal() {
        return efectos.intentarSaltarFinal();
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
        callbackDiferido = null;
        callbackDiferidoFrames = 0;
        embestidas.clear();
    }

    public void actualizarReferencias(Enemigo seleccionado, Enemigo prioritario) {
        this.enemigoSeleccionado = seleccionado;
        this.enemigoPrioritario = prioritario;
        repaint();
    }

    public void setOnSeleccionarEnemigo(Consumer<Enemigo> listener) {
        this.onSeleccionarEnemigo = listener;
    }

    // ---------- Disparadores de animaciones con Cut-In estilo KOF ----------

    public void animarAtaqueJugador(Enemigo objetivo, int danoInfligido, boolean esArea) {
        animarAtaqueJugador(objetivo, danoInfligido, esArea,
                esArea ? "Torbellino de Éter" : "Ataque Básico", esArea, null);
    }

    public void animarAtaqueJugador(Enemigo objetivo, int danoInfligido, boolean esArea,
                                    String nombreAtaque, boolean esEspecial, Runnable alTerminar) {
        // Los que caen con este golpe siguen "vivos" en pantalla hasta que llegue el impacto
        for (Enemigo en : todosLosEnemigos) {
            if (en != null && !en.estaVivo() && (esArea || en == objetivo) && !yaCaidos.contains(en)) {
                retenidos.add(en);
            }
        }

        Color c1 = esArea ? COLOR_VIOLETA : (esEspecial ? COLOR_DORADO : COLOR_CIAN);
        Color c2 = esArea ? COLOR_CIAN : (esEspecial ? COLOR_CIAN : Color.WHITE);
        String tag = esArea ? "[ HABILIDAD DE ÁREA ]" : (esEspecial ? "[ HABILIDAD ESPECIAL ]" : "[ ATAQUE ]");

        GestorSonidos.reproducir(GestorSonidos.Efecto.CUTIN_ESPECIAL);
        BufferedImage spriteCutIn = GestorSprites.obtenerSpriteJugador(EstadoSprite.ATACANDO);

        efectos.lanzarCutIn(spriteCutIn, tag, nombreAtaque, jugador.getNombre().toUpperCase(),
                c1, c2, true, esEspecial, () -> {
                    Point pj = calcularCentroJugador();
                    double vx, vy;
                    int idx = (objetivo == null) ? -1 : todosLosEnemigos.indexOf(objetivo);
                    if (esArea || idx < 0) {
                        double sx = 0, sy = 0;
                        int c = 0;
                        for (int i = 0; i < todosLosEnemigos.size(); i++) {
                            Enemigo e = todosLosEnemigos.get(i);
                            if (e != null && (e.estaVivo() || retenidos.contains(e))) {
                                Point q = calcularCentroEnemigo(i);
                                sx += q.x;
                                sy += q.y;
                                c++;
                            }
                        }
                        vx = c == 0 ? 0 : (sx / c - pj.x) * 0.62;
                        vy = c == 0 ? 0 : (sy / c - pj.y) * 0.62;
                    } else {
                        Point pe = calcularCentroEnemigo(idx);
                        int hueco = objetivo.esJefe() ? 96 : 70;
                        vx = pe.x - hueco - pj.x;
                        vy = pe.y - pj.y;
                    }
                    lanzarEmbestida(dashJugador, vx, vy,
                            () -> impactoJugador(objetivo, danoInfligido, esArea, esEspecial), alTerminar);
                });
    }

    private final Set<Enemigo> yaCaidos = new HashSet<>();

    private void impactoJugador(Enemigo objetivo, int danoInfligido, boolean esArea, boolean esEspecial) {
        retenidos.clear();
        jugador.setEstadoSprite(EstadoSprite.ATACANDO);
        this.resetJugadorFrames = 18;
        this.efectoAreaJugador = esArea;
        this.framesEfectoCorteJugador = esEspecial ? 18 : 14;

        GestorSonidos.reproducir(esArea ? GestorSonidos.Efecto.TORBELLINO : GestorSonidos.Efecto.GOLPE_JUGADOR);
        efectos.lanzarShake(esEspecial ? 7.5 : 4.5, esEspecial ? 10 : 7);

        boolean hayBajas = false;
        if (esArea) {
            for (int i = 0; i < todosLosEnemigos.size(); i++) {
                Enemigo e = todosLosEnemigos.get(i);
                if (e == null) continue;
                Point p = calcularCentroEnemigo(i);
                if (e.estaVivo()) {
                    e.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
                    resetEnemigoFrames.put(e, 18);
                    flashEnemigoFrames.put(e, 7);
                    efectos.lanzarChispas(p.x, p.y, 14, EfectosCombate.COL_CIAN, 5.2, 0.12);
                    efectos.lanzarOnda(p.x, p.y, 64, EfectosCombate.COL_VIOLETA, 12);
                    agregarTextoFlotante("-" + danoInfligido, COLOR_DORADO, p.x, p.y - 38);
                } else if (!yaCaidos.contains(e)) {
                    yaCaidos.add(e);
                    hayBajas = true;
                    iniciarMuerteEnemigo(e, p);
                    agregarTextoFlotante("-" + danoInfligido, COLOR_DORADO, p.x, p.y - 38);
                }
            }
        } else if (objetivo != null) {
            int idx = todosLosEnemigos.indexOf(objetivo);
            Point p = (idx >= 0) ? calcularCentroEnemigo(idx) : null;
            if (p != null) {
                this.puntoImpactoActual = p;
                int colChispa = esEspecial ? EfectosCombate.COL_DORADO : EfectosCombate.COL_CIAN;
                efectos.lanzarChispas(p.x, p.y, esEspecial ? 22 : 14, colChispa, esEspecial ? 6.5 : 5.0, 0.14);
                efectos.lanzarOnda(p.x, p.y, esEspecial ? 82 : 56, colChispa, 13);
                agregarTextoFlotante("-" + danoInfligido, COLOR_DORADO, p.x, p.y - 38);
            }
            if (objetivo.estaVivo()) {
                objetivo.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
                resetEnemigoFrames.put(objetivo, 18);
                flashEnemigoFrames.put(objetivo, 7);
            } else if (!yaCaidos.contains(objetivo)) {
                yaCaidos.add(objetivo);
                hayBajas = true;
                iniciarMuerteEnemigo(objetivo, p);
            }
        }

        if (hayBajas) {
            sonidoBajaFrames = 7;
        }
    }

    private void iniciarMuerteEnemigo(Enemigo e, Point p) {
        muerteEnemigoFrames.put(e, 20);
        flashEnemigoFrames.put(e, 9);
        resetEnemigoFrames.remove(e);
        if (p != null) {
            efectos.lanzarChispas(p.x, p.y, 24, EfectosCombate.COL_VIOLETA, 6.2, 0.11);
            efectos.lanzarChispas(p.x, p.y, 12, EfectosCombate.COL_CARMESI, 4.5, 0.15);
            efectos.lanzarOnda(p.x, p.y, 92, EfectosCombate.COL_DORADO, 16);
        }
    }

    public void animarSoporteJugador(String etiqueta) {
        animarSoporteJugador(etiqueta, "Guardia de Éter", null);
    }

    public void animarSoporteJugador(String etiqueta, String nombreHabilidad, Runnable alTerminar) {
        GestorSonidos.reproducir(GestorSonidos.Efecto.CUTIN_ESPECIAL);
        BufferedImage spriteCutIn = GestorSprites.obtenerSpriteJugador(EstadoSprite.ATACANDO);

        efectos.lanzarCutIn(spriteCutIn, "[ HABILIDAD DE SOPORTE ]", nombreHabilidad,
                jugador.getNombre().toUpperCase(), COLOR_ESMERALDA, COLOR_CIAN, true, true, () -> {
                    jugador.setEstadoSprite(EstadoSprite.ATACANDO);
                    this.resetJugadorFrames = 16;
                    this.framesEfectoEscudoJugador = 22;
                    GestorSonidos.reproducir(GestorSonidos.Efecto.ESCUDO);
                    Point pj = calcularCentroJugador();
                    efectos.lanzarOnda(pj.x, pj.y, 88, EfectosCombate.COL_ESMERALDA, 16);
                    efectos.lanzarChispas(pj.x, pj.y, 18, EfectosCombate.COL_ESMERALDA, 4.5, -0.10);
                    agregarTextoFlotante(etiqueta, COLOR_ESMERALDA, pj.x, pj.y - 46);
                    if (alTerminar != null) {
                        callbackDiferido = alTerminar;
                        callbackDiferidoFrames = 14;
                    }
                });
    }

    public void animarAtaqueEnemigo(Enemigo atacante, int danoRecibido, boolean esHabilidad) {
        animarAtaqueEnemigo(atacante, danoRecibido, esHabilidad,
                esHabilidad && atacante != null && atacante.getHabilidad() != null
                        ? atacante.getHabilidad().getNombre()
                        : "Ataque Feroz",
                null);
    }

    public void animarAtaqueEnemigo(Enemigo atacante, int danoRecibido, boolean esHabilidad,
                                    String nombreAtaque, Runnable alTerminar) {
        int idx = (atacante == null) ? -1 : todosLosEnemigos.indexOf(atacante);
        if (idx < 0) {
            impactoEnemigo(atacante, danoRecibido, esHabilidad);
            if (alTerminar != null) {
                callbackDiferido = alTerminar;
                callbackDiferidoFrames = 16;
            }
            return;
        }

        Color[] colores = coloresParaEnemigo(atacante, esHabilidad);
        boolean especial = esHabilidad || atacante.esJefe();
        String tag = atacante.esJefe()
                ? (esHabilidad ? "[ HABILIDAD DE JEFE ]" : "[ ATAQUE DE JEFE ]")
                : (esHabilidad ? "[ TÉCNICA ENEMIGA ]" : "[ CONTRAATAQUE ]");

        if (especial) {
            GestorSonidos.reproducir(GestorSonidos.Efecto.CUTIN_ESPECIAL);
        }
        BufferedImage spriteCutIn = GestorSprites.obtenerSpriteEnemigo(atacante, EstadoSprite.ATACANDO);

        efectos.lanzarCutIn(spriteCutIn, tag, nombreAtaque, atacante.getNombre().toUpperCase(),
                colores[0], colores[1], false, especial, () -> {
                    Point pj = calcularCentroJugador();
                    Point pe = calcularCentroEnemigo(idx);
                    int hueco = atacante.esJefe() ? 96 : 70;
                    lanzarEmbestida(dashDe(atacante), pj.x + hueco - pe.x, pj.y - pe.y,
                            () -> impactoEnemigo(atacante, danoRecibido, esHabilidad), alTerminar);
                });
    }

    private Color[] coloresParaEnemigo(Enemigo e, boolean esHabilidad) {
        if (e == null) {
            return new Color[]{COLOR_CARMESI, COLOR_NARANJA};
        }
        String n = e.getNombre().toLowerCase();
        if (n.contains("wethermon")) {
            return new Color[]{COLOR_VIOLETA, COLOR_DORADO};
        }
        if (n.contains("escorpión") || n.contains("escorpion") || n.contains("bagre")) {
            return new Color[]{COLOR_LIMA, COLOR_DORADO};
        }
        if (n.contains("abeja")) {
            return new Color[]{COLOR_DORADO, COLOR_NARANJA};
        }
        return esHabilidad ? new Color[]{COLOR_NARANJA, COLOR_CARMESI} : new Color[]{COLOR_CARMESI, COLOR_NARANJA};
    }

    private void impactoEnemigo(Enemigo atacante, int danoRecibido, boolean esHabilidad) {
        if (atacante != null && atacante.estaVivo()) {
            atacante.setEstadoSprite(EstadoSprite.ATACANDO);
            resetEnemigoFrames.put(atacante, 18);
        }
        if (jugador.estaVivo()) {
            jugador.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
            resetJugadorFrames = 18;
            flashJugadorFrames = 7;
        } else {
            jugador.setEstadoSprite(EstadoSprite.MUERTO);
        }

        this.framesEfectoAtaqueEnemigo = 18;
        this.efectoHabilidadEnemiga = esHabilidad;
        GestorSonidos.reproducir(esHabilidad ? GestorSonidos.Efecto.HABILIDAD_ENEMIGA : GestorSonidos.Efecto.GOLPE_ENEMIGO);
        efectos.lanzarShake(esHabilidad ? 8.0 : 5.0, esHabilidad ? 10 : 7);

        Point pj = calcularCentroJugador();
        int col = esHabilidad ? EfectosCombate.COL_NARANJA : EfectosCombate.COL_CARMESI;
        efectos.lanzarChispas(pj.x, pj.y, esHabilidad ? 22 : 14, col, 5.5, 0.14);
        efectos.lanzarOnda(pj.x, pj.y, esHabilidad ? 84 : 58, col, 13);
        agregarTextoFlotante("-" + danoRecibido + " HP", COLOR_CARMESI, pj.x, pj.y - 44);
    }

    /** Animacion de esquiva perfecta ante un golpe cargado: el jefe falla y queda expuesto. */
    public void animarEsquivaExitosa(Enemigo atacante, String nombreHabilidad, Runnable alTerminar) {
        int idx = (atacante == null) ? -1 : todosLosEnemigos.indexOf(atacante);
        if (idx < 0) {
            if (alTerminar != null) alTerminar.run();
            return;
        }
        Point pj = calcularCentroJugador();
        Point pe = calcularCentroEnemigo(idx);
        int hueco = atacante.esJefe() ? 96 : 70;
        lanzarEmbestida(dashDe(atacante), pj.x + hueco - pe.x, pj.y - pe.y, () -> {
            atacante.setEstadoSprite(EstadoSprite.ATACANDO);
            resetEnemigoFrames.put(atacante, 16);
            esquivaDesplazamientoFrames = 14;
            GestorSonidos.reproducir(GestorSonidos.Efecto.ESQUIVA_PERFECTA);
            efectos.lanzarChispas(pj.x, pj.y, 16, EfectosCombate.COL_ESMERALDA, 5.2, -0.05);
            efectos.lanzarOnda(pj.x, pj.y, 76, EfectosCombate.COL_CIAN, 14);
            agregarTextoFlotante("¡ESQUIVA PERFECTA!", COLOR_ESMERALDA, pj.x, pj.y - 54);
            agregarTextoFlotante("EXPUESTO +50%", COLOR_DORADO, pe.x, pe.y - 68);
        }, alTerminar);
    }

    /** Lanza la animacion cinematica de Victoria al caer el ultimo enemigo. */
    public void animarVictoria(String subtitulo, Runnable alTerminar) {
        jugador.setEstadoSprite(EstadoSprite.ATACANDO);
        GestorSonidos.reproducir(GestorSonidos.Efecto.VICTORIA_FANFARRIA);
        BufferedImage heroe = GestorSprites.obtenerSpriteJugador(EstadoSprite.ATACANDO);
        efectos.iniciarVictoria(heroe, subtitulo, alTerminar);
    }

    /** Lanza la animacion cinematica de Derrota cuando el Cazador llega a 0 HP. */
    public void animarDerrota(String subtitulo, Runnable alTerminar) {
        jugador.setEstadoSprite(EstadoSprite.MUERTO);
        GestorSonidos.reproducir(GestorSonidos.Efecto.DERROTA_IMPACTO);
        Point pj = calcularCentroJugador();
        efectos.lanzarChispas(pj.x, pj.y, 28, EfectosCombate.COL_CARMESI, 6.2, 0.16);
        efectos.lanzarOnda(pj.x, pj.y, 110, EfectosCombate.COL_CARMESI, 18);
        BufferedImage caido = GestorSprites.obtenerSpriteJugador(EstadoSprite.MUERTO);
        efectos.iniciarDerrota(caido, subtitulo, alTerminar);
    }

    // ---------- Motor de embestidas (acercarse, golpear y volver) ----------
    private static final class Embestida {
        final Point2D.Double salida;
        final double vx, vy;
        final Runnable alImpactar, alTerminar;
        int frame = -1;

        Embestida(Point2D.Double salida, double vx, double vy, Runnable i, Runnable t) {
            this.salida = salida;
            this.vx = vx;
            this.vy = vy;
            this.alImpactar = i;
            this.alTerminar = t;
        }
    }

    private static final int IDA = 5, PAUSA = 4, VUELTA = 6;
    private final List<Embestida> embestidas = new ArrayList<>();
    private final Point2D.Double dashJugador = new Point2D.Double();
    private final Map<Enemigo, Point2D.Double> dashEnemigos = new HashMap<>();
    private final Set<Enemigo> retenidos = new HashSet<>();

    private Point2D.Double dashDe(Enemigo e) {
        return dashEnemigos.computeIfAbsent(e, k -> new Point2D.Double());
    }

    private void lanzarEmbestida(Point2D.Double salida, double vx, double vy,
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
                    if (o != em && o.frame >= 0 && o.salida == em.salida) {
                        ocupado = true;
                        break;
                    }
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
                em.salida.x = 0;
                em.salida.y = 0;
                embestidas.remove(em);
                if (em.alTerminar != null) em.alTerminar.run();
            }
        }
    }

    /** El Cazador golpea uno por uno a los objetivos; alImpactar aplica el dano y devuelve cuanto fue. */
    public void animarGolpesSecuenciales(List<Enemigo> objetivos,
                                         java.util.function.ToIntFunction<Enemigo> alImpactar,
                                         Runnable alTerminar) {
        animarGolpesSecuenciales(null, objetivos, alImpactar, alTerminar);
    }

    /** Variante con Cut-In KOF inicial (para golpes de apertura de jefe). */
    public void animarGolpesSecuenciales(String tituloCutIn,
                                         List<Enemigo> objetivos,
                                         java.util.function.ToIntFunction<Enemigo> alImpactar,
                                         Runnable alTerminar) {
        if (objetivos.isEmpty()) {
            if (alTerminar != null) alTerminar.run();
            return;
        }
        if (tituloCutIn != null && !tituloCutIn.isEmpty()) {
            GestorSonidos.reproducir(GestorSonidos.Efecto.CUTIN_ESPECIAL);
            BufferedImage spriteCutIn = GestorSprites.obtenerSpriteJugador(EstadoSprite.ATACANDO);
            efectos.lanzarCutIn(spriteCutIn, "[ EMBOSCADA DE APERTURA ]", tituloCutIn,
                    jugador.getNombre().toUpperCase(), COLOR_DORADO, COLOR_CIAN, true, true,
                    () -> ejecutarPasoSecuencial(new ArrayList<>(objetivos), alImpactar, alTerminar));
        } else {
            ejecutarPasoSecuencial(new ArrayList<>(objetivos), alImpactar, alTerminar);
        }
    }

    private void ejecutarPasoSecuencial(List<Enemigo> objetivos,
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
            ejecutarPasoSecuencial(new ArrayList<>(resto), alImpactar, alTerminar);
            return;
        }
        Point pj = calcularCentroJugador();
        Point pe = calcularCentroEnemigo(idx);
        int hueco = obj.esJefe() ? 96 : 70;
        lanzarEmbestida(dashJugador, pe.x - hueco - pj.x, pe.y - pj.y, () -> {
            int dano = alImpactar.applyAsInt(obj);
            if (!obj.estaVivo() && !yaCaidos.contains(obj)) {
                yaCaidos.add(obj);
                iniciarMuerteEnemigo(obj, pe);
            }
            jugador.setEstadoSprite(EstadoSprite.ATACANDO);
            resetJugadorFrames = 14;
            if (obj.estaVivo()) {
                obj.setEstadoSprite(EstadoSprite.RECIBIENDO_DANO);
                resetEnemigoFrames.put(obj, 14);
                flashEnemigoFrames.put(obj, 6);
            }
            efectoAreaJugador = false;
            framesEfectoCorteJugador = 14;
            puntoImpactoActual = calcularCentroEnemigo(idx);
            GestorSonidos.reproducir(GestorSonidos.Efecto.GOLPE_JUGADOR);
            efectos.lanzarShake(6.0, 8);
            efectos.lanzarChispas(pe.x, pe.y, 16, EfectosCombate.COL_DORADO, 5.5, 0.12);
            efectos.lanzarOnda(pe.x, pe.y, 68, EfectosCombate.COL_CIAN, 12);
            agregarTextoFlotante("-" + dano, COLOR_DORADO, pe.x, pe.y - 38);
        }, () -> {
            if (jugador.estaVivo()) jugador.setEstadoSprite(EstadoSprite.QUIETO);
            if (obj.estaVivo()) obj.setEstadoSprite(EstadoSprite.QUIETO);
            ejecutarPasoSecuencial(new ArrayList<>(resto), alImpactar, alTerminar);
        });
    }

    private void agregarTextoFlotante(String texto, Color color, double x, double y) {
        textosFlotantes.add(new TextoFlotante(texto, color, x, y, 30));
    }

    // ---------- Posicionamiento y Renderizado ----------

    private Point calcularCentroJugador() {
        int w = Math.max(300, getWidth());
        int h = Math.max(220, getHeight());
        if (ambiente == Ambiente.COSTA) {
            return new Point((int) (w * 0.21), (int) (h * 0.80) - 52);
        }
        return new Point((int) (w * 0.21), (int) (h * 0.62));
    }

    private Point calcularCentroEnemigo(int index) {
        int w = Math.max(300, getWidth());
        int h = Math.max(220, getHeight());
        int n = todosLosEnemigos.size();

        if (n <= 3) {
            if (index == 0) {
                double fx = (n == 1) ? 0.68 : 0.76;
                return new Point((int) (w * fx), (int) (h * 0.52));
            }
            double fy = (index == 1) ? 0.26 : 0.78;
            return new Point((int) (w * 0.54), (int) (h * fy));
        }

        if (ambiente == Ambiente.COSTA && n == 5) {
            double[] fx = {0.50, 0.65, 0.80, 0.575, 0.725};
            double[] fp = {0.66, 0.66, 0.66, 0.88, 0.88};
            return new Point((int) (w * fx[index]), (int) (h * fp[index]) - 42);
        }

        int filas = (n + 1) / 2;
        int col = index % 2;
        int row = index / 2;
        int baseX = (int) (w * 0.56) + col * (int) (w * 0.23);
        int baseY = (int) (h * 0.53) + (int) ((row - (filas - 1) / 2.0) * (h * 0.23));
        return new Point(baseX, baseY);
    }

    // ---------- Invocaciones: espacios reservados y entrada de nuevos enemigos ----------

    public void reservarEspacios(int total) {
        while (todosLosEnemigos.size() < total) {
            todosLosEnemigos.add(null);
        }
    }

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

        if (nuevo != null) {
            for (EstadoSprite est : EstadoSprite.values()) {
                GestorSprites.obtenerSpriteEnemigo(nuevo, est);
            }
        }
        aparicion.put(nuevo, 26);
        Point p = calcularCentroEnemigo(destino);
        efectos.lanzarOnda(p.x, p.y, 74, EfectosCombate.COL_VIOLETA, 16);
        efectos.lanzarChispas(p.x, p.y, 16, EfectosCombate.COL_VIOLETA, 4.0, -0.08);
        agregarTextoFlotante("¡INVOCADO!", COLOR_VIOLETA, p.x, p.y - 56);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            g2.dispose();
            return;
        }

        int sx = efectos.getShakeOffsetX();
        int sy = efectos.getShakeOffsetY();
        if (sx != 0 || sy != 0) {
            g2.translate(sx, sy);
        }

        if (fondoArenaCache == null || fondoArenaW != w || fondoArenaH != h || fondoArenaAmbiente != ambiente) {
            fondoArenaCache = construirFondoArenaCache(w, h);
            fondoArenaW = w;
            fondoArenaH = h;
            fondoArenaAmbiente = ambiente;
        }
        g2.drawImage(fondoArenaCache, 0, 0, null);

        switch (ambiente) {
            case JARDIN_CRISTAL: dibujarParticulasJardin(g2, w, h); break;
            case COSTA: dibujarParticulasCosta(g2, w, h); break;
            case TUMBA: dibujarParticulasTumba(g2, w, h); break;
            default: dibujarParticulasCastillo(g2, w, h); break;
        }
        dibujarJugador(g2);
        dibujarEnemigos(g2);
        dibujarEfectosVisuales(g2);
        efectos.dibujarParticulasYOndas(g2);
        dibujarTextosFlotantes(g2);

        if (sx != 0 || sy != 0) {
            g2.translate(-sx, -sy);
        }
        efectos.dibujarOverlaysSuperiores(g2, w, h);

        g2.dispose();
    }

    private BufferedImage construirFondoArenaCache(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setPaint(new GradientPaint(0, 0, new Color(13, 19, 40), 0, h, new Color(20, 28, 58)));
        g2.fillRect(0, 0, w, h);

        int sueloY = (int) (h * 0.78);
        g2.setPaint(new GradientPaint(0, sueloY, new Color(56, 189, 248, 45),
                w, sueloY, new Color(245, 208, 108, 45)));
        g2.fillRect(24, sueloY, w - 48, 2);

        switch (ambiente) {
            case JARDIN_CRISTAL:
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
                break;
            case COSTA:
                BufferedImage bg = cargarFondoCosta();
                if (bg == null) {
                    dibujarAtmosferaCostaProcedural(g2, w, h);
                } else {
                    double esc = Math.max(w / (double) bg.getWidth(), h / (double) bg.getHeight());
                    int dw = (int) Math.ceil(bg.getWidth() * esc), dh = (int) Math.ceil(bg.getHeight() * esc);
                    int luna = (int) (dw * 0.746);
                    int ox = Math.max(0, Math.min(dw - w, luna - (int) (w * 0.80)));
                    int oy = dh - h;
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2.drawImage(bg, -ox, -oy, dw, dh, null);
                }
                break;
            case TUMBA:
                g2.setColor(new Color(60, 52, 70, 110));
                for (int i = 0; i < 5; i++) {
                    int cx = (int) (w * (0.08 + i * 0.21));
                    int alto = (int) (h * (0.55 + (i % 2) * 0.12));
                    g2.fillRect(cx - 14, (int) (h * 0.80) - alto, 28, alto);
                }
                g2.setColor(new Color(110, 90, 140, 120));
                g2.setStroke(STROKE_3);
                g2.drawRoundRect((int) (w * 0.30), (int) (h * 0.08), (int) (w * 0.62), (int) (h * 0.80), 90, 90);
                break;
            default:
                g2.setColor(new Color(28, 39, 75, 95));
                int numArcos = 4;
                int anchoArco = w / numArcos;
                for (int i = 0; i < numArcos; i++) {
                    int ax = i * anchoArco + 18;
                    g2.drawRoundRect(ax, 24, anchoArco - 36, (int) (h * 0.68), 48, 48);
                }
                break;
        }
        g2.dispose();
        return img;
    }

    private void dibujarParticulasJardin(Graphics2D g2, int w, int h) {
        Composite compOrig = g2.getComposite();
        g2.setColor(COLOR_DORADO);
        for (int i = 0; i < 14; i++) {
            int sx = (i * 97 + tick) % Math.max(1, w);
            int sy = (int) (h * (0.15 + ((i * 53) % 60) / 100.0));
            double a = 0.16 + 0.16 * Math.sin((tick + i * 9) * 0.15);
            g2.setComposite(EfectosCombate.alfa(a));
            g2.fillOval(sx, sy, 4, 4);
        }
        g2.setComposite(compOrig);
    }

    private void dibujarAtmosferaCostaProcedural(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(20, 60, 70, 70));
        g2.fillRect(0, 0, w, (int) (h * 0.45));
        g2.setColor(new Color(203, 213, 225, 50));
        g2.fillOval((int) (w * 0.78), (int) (h * 0.06), 54, 54);
        int horizonte = (int) (h * 0.45);
        g2.setColor(new Color(15, 70, 90, 110));
        g2.fillRect(0, horizonte, w, (int) (h * 0.22));
        g2.setColor(new Color(120, 200, 210, 70));
        g2.setStroke(STROKE_2);
        for (int fila = 0; fila < 4; fila++) {
            int y = horizonte + 10 + fila * (int) (h * 0.045);
            for (int x = -40; x < w + 40; x += 46) {
                int ox = x + ((tick * (fila + 1)) % 46);
                g2.drawArc(ox, y, 30, 8, 0, 180);
            }
        }
        g2.setColor(new Color(87, 65, 40, 120));
        g2.fillRect(0, (int) (h * 0.67), w, (int) (h * 0.33));
        g2.setColor(new Color(41, 30, 18, 150));
        for (int x = 0; x < w; x += 38) {
            g2.drawLine(x, (int) (h * 0.67), x - 14, h);
        }
    }

    // ---- Alineacion de pies: los PNG tienen margen transparente debajo del cuerpo ----
    private final Map<BufferedImage, Double> margenInferior = new HashMap<>();

    private int holguraPies(BufferedImage img, int tam) {
        Double f = margenInferior.get(img);
        if (f == null) {
            int ultima = -1;
            int ancho = img.getWidth(), alto = img.getHeight();
            for (int y = alto - 1; y >= 0 && ultima < 0; y--) {
                for (int x = 0; x < ancho; x++) {
                    if (((img.getRGB(x, y) >>> 24) & 0xFF) > 40) {
                        ultima = y;
                        break;
                    }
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
                    if (f.exists()) {
                        fondoCosta = EstilosUI.acelerarImagen(javax.imageio.ImageIO.read(f));
                        break;
                    }
                } catch (Exception ignorado) {
                }
            }
        }
        return fondoCosta;
    }

    private void dibujarParticulasCosta(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(148, 200, 190, 22));
        for (int i = 0; i < 4; i++) {
            int mx = ((tick * 2 + i * 210) % (w + 220)) - 110;
            g2.fillOval(mx, (int) (h * (0.32 + (i % 3) * 0.12)), 190, 30);
        }
    }

    private void dibujarParticulasTumba(Graphics2D g2, int w, int h) {
        Composite compOrig = g2.getComposite();
        g2.setColor(COLOR_VIOLETA);
        for (int i = 0; i < 10; i++) {
            int rx = (int) (w * (0.10 + i * 0.085));
            int ry = (int) (h * (0.18 + ((i * 41) % 55) / 100.0));
            double a = 0.14 + 0.14 * Math.sin((tick + i * 11) * 0.09);
            g2.setComposite(EfectosCombate.alfa(a));
            g2.drawRect(rx, ry, 10, 14);
            g2.drawLine(rx + 2, ry + 3, rx + 8, ry + 11);
        }
        g2.setComposite(EfectosCombate.alfa(0.18));
        for (int i = 0; i < 8; i++) {
            int mx = (i * 131) % Math.max(1, w);
            int my = h - ((tick * 2 + i * 70) % h);
            g2.fillOval(mx, my, 5, 5);
        }
        g2.setComposite(compOrig);
    }

    private void dibujarParticulasCastillo(Graphics2D g2, int w, int h) {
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

        if (esquivaDesplazamientoFrames > 0) {
            double eFrac = esquivaDesplazamientoFrames / 14.0;
            offsetX -= (int) Math.round(Math.sin(eFrac * Math.PI) * 44.0);
        }

        int tam = 104;
        int drawX = centro.x - tam / 2 + offsetX + (int) Math.round(dashJugador.x);
        int drawY = centro.y - tam / 2 + offsetY + (int) Math.round(dashJugador.y);

        if (estado != EstadoSprite.MUERTO) {
            g2.setColor(COLOR_AURA_CAZADOR);
            g2.fillOval(drawX + 14, drawY + tam - 18, tam - 28, 18);
        }

        if (jugador.estaEnvenenado() && estado != EstadoSprite.MUERTO) {
            Composite compOrig = g2.getComposite();
            double a = 0.22 + 0.14 * Math.sin(tick * 0.25);
            g2.setComposite(EfectosCombate.alfa(a));
            g2.setColor(COLOR_LIMA);
            g2.fillOval(drawX - 4, drawY - 2, tam + 8, tam + 4);
            g2.setComposite(compOrig);
            g2.setFont(FONT_ETIQUETA);
            g2.setColor(COLOR_LIMA);
            g2.drawString("☠", drawX + tam - 8, drawY + 6 - (int) (3 * Math.sin(tick * 0.3)));
        }

        if (jugador.getReduccionDanoTurno() > 0 || framesEfectoEscudoJugador > 0) {
            g2.setColor(COLOR_ESCUDO_RELLENO);
            g2.fillOval(drawX - 6, drawY - 4, tam + 12, tam + 8);
            g2.setColor(COLOR_ESCUDO_BORDE);
            g2.setStroke(STROKE_2);
            g2.drawOval(drawX - 6, drawY - 4, tam + 12, tam + 8);
        }

        int spriteAncho = Math.round(tam * (float) sprite.getWidth() / sprite.getHeight());
        int spriteX = drawX + tam / 2 - spriteAncho / 2;
        int spriteY = drawY + holguraPies(sprite, tam);
        BufferedImage imgEscalada = efectos.spriteEscalado(sprite, spriteAncho, tam);

        // Estela de velocidad durante embestida o esquiva
        if (Math.hypot(dashJugador.x, dashJugador.y) > 14 || esquivaDesplazamientoFrames > 2) {
            Composite compOrig = g2.getComposite();
            BufferedImage estela = efectos.siluetaTintada(imgEscalada,
                    esquivaDesplazamientoFrames > 0 ? COLOR_ESMERALDA : COLOR_CIAN);
            g2.setComposite(EfectosCombate.alfa(0.32));
            g2.drawImage(estela, spriteX - 16, spriteY + 2, null);
            g2.setComposite(compOrig);
        }

        g2.drawImage(imgEscalada, spriteX, spriteY, null);

        // Destello blanco de impacto al recibir dano
        if (flashJugadorFrames > 0) {
            Composite compOrig = g2.getComposite();
            BufferedImage flash = efectos.siluetaTintada(imgEscalada, Color.WHITE);
            g2.setComposite(EfectosCombate.alfa(flashJugadorFrames / 7.0 * 0.78));
            g2.drawImage(flash, spriteX, spriteY, null);
            g2.setComposite(compOrig);
        }

        dibujarPlacaNombre(g2,
                (estado == EstadoSprite.MUERTO ? "✝ " : "") + jugador.getNombre(),
                drawX + tam / 2, drawY + tam + 14,
                estado == EstadoSprite.MUERTO ? COLOR_MUERTO_TXT : COLOR_CIAN,
                false);
    }

    private void dibujarEnemigos(Graphics2D g2) {
        hitboxesEnemigos.clear();
        Composite compOrig = g2.getComposite();

        for (int i = 0; i < todosLosEnemigos.size(); i++) {
            Enemigo e = todosLosEnemigos.get(i);
            if (e == null) {
                hitboxesEnemigos.add(new Rectangle());
                continue;
            }
            Point centro = calcularCentroEnemigo(i);
            Point2D.Double dsh = dashDe(e);
            centro = new Point(centro.x + (int) Math.round(dsh.x), centro.y + (int) Math.round(dsh.y));

            int muerteF = muerteEnemigoFrames.getOrDefault(e, 0);
            EstadoSprite estado;
            if (retenidos.contains(e)) {
                estado = EstadoSprite.QUIETO;
            } else if (muerteF > 12) {
                estado = EstadoSprite.RECIBIENDO_DANO;
            } else {
                estado = e.getEstadoSprite();
            }

            BufferedImage sprite = GestorSprites.obtenerSpriteEnemigo(e, estado);

            int offsetX = 0;
            int offsetY = 0;
            if (muerteF > 12) {
                offsetX = (muerteF % 2 == 0) ? 7 : -7;
                offsetY = (20 - muerteF) * 2;
            } else if (estado == EstadoSprite.QUIETO) {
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

            if (esPrio) {
                g2.setColor(new Color(245, 208, 108, 65));
                g2.fillOval(drawX + 8, drawY + tam - 14, tam - 16, 14);
                g2.setFont(FONT_PRIORIDAD);
                g2.setColor(COLOR_DORADO);
                g2.drawString("★ PRIORIDAD", centro.x - 42, drawY - 6);
            } else if (esSel) {
                g2.setColor(new Color(56, 189, 248, 55));
                g2.fillOval(drawX + 8, drawY + tam - 14, tam - 16, 14);
                g2.setFont(FONT_OBJETIVO);
                g2.setColor(COLOR_CIAN);
                g2.drawString("▼ OBJETIVO", centro.x - 36, drawY - 6);
            }

            if (e.estaVivo() && e.getHabilidad() != null && e.getHabilidad().estaCargando()) {
                double pulso = 0.5 + 0.5 * Math.sin(tick * 0.45);
                int grow = 8 + (int) (14 * pulso);
                g2.setComposite(EfectosCombate.alfa(0.22 + 0.24 * pulso));
                g2.setColor(COLOR_DORADO);
                g2.fillOval(drawX - grow, drawY - grow, tam + 2 * grow, tam + 2 * grow);
                g2.setComposite(EfectosCombate.alfa(0.78));
                g2.setStroke(STROKE_3);
                g2.drawOval(drawX - grow, drawY - grow, tam + 2 * grow, tam + 2 * grow);
                g2.setComposite(compOrig);
                g2.setFont(FONT_PRIORIDAD);
                String tc = "⚡ IMPACTO EN " + e.getHabilidad().turnosHastaImpacto();
                g2.drawString(tc, centro.x - g2.getFontMetrics().stringWidth(tc) / 2, drawY - 26);
            }
            if (e.estaVivo() && e.isExpuesto()) {
                g2.setColor(new Color(74, 222, 128, 70));
                g2.fillOval(drawX - 6, drawY - 6, tam + 12, tam + 12);
                g2.setFont(FONT_OBJETIVO);
                g2.setColor(COLOR_ESMERALDA);
                g2.drawString("EXPUESTO +50%", centro.x - 42, drawY - 20);
            }

            if (estado == EstadoSprite.ATACANDO) {
                g2.setColor(new Color(248, 113, 113, 75));
                g2.fillOval(drawX - 4, drawY - 4, tam + 8, tam + 8);
            }

            int spriteAncho = Math.round(tam * (float) sprite.getWidth() / sprite.getHeight());
            int spriteX = drawX + tam / 2 - spriteAncho / 2;
            int spriteY = drawY + holguraPies(sprite, tam);
            BufferedImage imgEscalada = efectos.spriteEscalado(sprite, spriteAncho, tam);

            // Estela de velocidad durante embestida enemiga
            if (Math.hypot(dsh.x, dsh.y) > 14) {
                BufferedImage estela = efectos.siluetaTintada(imgEscalada, COLOR_CARMESI);
                g2.setComposite(EfectosCombate.alfa(0.30));
                g2.drawImage(estela, spriteX + 16, spriteY + 2, null);
                g2.setComposite(compOrig);
            }

            int framesAparicion = aparicion.getOrDefault(e, 0);
            if (framesAparicion > 0) {
                float alfa = 1f - (framesAparicion / 26f);
                g2.setComposite(EfectosCombate.alfa(0.58 * (1f - alfa)));
                g2.setColor(COLOR_VIOLETA);
                g2.fillOval(drawX - 10, drawY - 10, tam + 20, tam + 20);
                g2.setComposite(EfectosCombate.alfa(Math.max(0.05f, alfa)));
                g2.drawImage(imgEscalada, spriteX, spriteY, null);
                g2.setComposite(compOrig);
            } else if (muerteF > 0 && muerteF <= 12) {
                // Transicion suave de enemigo derrotado hacia su sprite de muerte
                double alfaMuerto = 1.0 - (muerteF / 12.0);
                g2.setComposite(EfectosCombate.alfa(alfaMuerto));
                g2.drawImage(imgEscalada, spriteX, spriteY, null);
                g2.setComposite(compOrig);
            } else {
                g2.drawImage(imgEscalada, spriteX, spriteY, null);
            }

            int flashF = flashEnemigoFrames.getOrDefault(e, 0);
            if (flashF > 0) {
                BufferedImage flash = efectos.siluetaTintada(imgEscalada, Color.WHITE);
                g2.setComposite(EfectosCombate.alfa(Math.min(1.0, flashF / 7.0) * 0.80));
                g2.drawImage(flash, spriteX, spriteY, null);
                g2.setComposite(compOrig);
            }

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
                    ? COLOR_MUERTO_TXT
                    : (esPrio ? COLOR_DORADO : (esSel ? COLOR_CIAN : COLOR_NORMAL_TXT));
            dibujarPlacaNombre(g2,
                    (estado == EstadoSprite.MUERTO ? "✝ " : "") + nombreCorto,
                    centro.x, drawY + tam + 20, colorPlaca, esSel || esPrio);
        }
    }

    private void dibujarEfectosVisuales(Graphics2D g2) {
        Composite compOrig = g2.getComposite();
        if (framesEfectoCorteJugador > 0) {
            g2.setComposite(EfectosCombate.alfa(Math.min(1.0, framesEfectoCorteJugador / 14.0)));
            g2.setColor(COLOR_CIAN);
            g2.setStroke(STROKE_4);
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
            g2.setComposite(EfectosCombate.alfa(Math.min(1.0, framesEfectoAtaqueEnemigo / 16.0)));
            Point pj = calcularCentroJugador();
            g2.setColor(efectoHabilidadEnemiga ? COLOR_NARANJA : COLOR_CARMESI);
            g2.setStroke(STROKE_4);
            g2.drawLine(pj.x + 34, pj.y - 30, pj.x - 30, pj.y + 30);
            g2.drawArc(pj.x - 40, pj.y - 40, 80, 80, 110, 140);
        }
        g2.setComposite(compOrig);
    }

    private void dibujarTextosFlotantes(Graphics2D g2) {
        if (textosFlotantes.isEmpty()) {
            return;
        }
        Composite compOrig = g2.getComposite();
        for (TextoFlotante tf : textosFlotantes) {
            double ratio = (double) tf.vidaFrames / tf.maxFrames;
            g2.setFont(ratio > 0.78 ? FONT_FLOTANTE_POP : FONT_FLOTANTE);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (int) tf.x - fm.stringWidth(tf.texto) / 2;
            int ty = (int) tf.y;
            g2.setComposite(EfectosCombate.alfa(ratio));
            g2.setColor(COLOR_SOMBRA_TXT);
            g2.drawString(tf.texto, tx + 2, ty + 2);
            g2.setColor(tf.color);
            g2.drawString(tf.texto, tx, ty);
        }
        g2.setComposite(compOrig);
    }

    private void dibujarPlacaNombre(Graphics2D g2, String texto, int centroX, int y, Color colorTexto, boolean resaltado) {
        g2.setFont(resaltado ? FONT_NOMBRE_BOLD : FONT_NOMBRE);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(texto);
        int px = centroX - tw / 2 - 6;
        int py = y - fm.getAscent();
        g2.setColor(COLOR_SOMBRA_TXT);
        g2.fillRoundRect(px, py, tw + 12, fm.getHeight() + 2, 8, 8);
        g2.setColor(colorTexto);
        g2.drawString(texto, centroX - tw / 2, y);
    }
}
