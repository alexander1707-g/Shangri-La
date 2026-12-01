import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Motor optimizado de efectos visuales y animaciones arcade (estilo KOF All Star):
 * - Cut-ins diagonales con sprite del atacante, estelas fantasma y lineas de velocidad.
 * - Secuencias animadas de Victoria (K.O. + pose heroica) y Derrota (fractura + caida).
 * - Pool de particulas y ondas de choque sin asignaciones por frame.
 * - Cache de siluetas tintadas y tabla precalculada de AlphaComposite.
 */
public final class EfectosCombate {

    // ---------- Paleta preasignada (indices para el pool de particulas) ----------
    public static final int COL_CIAN = 0;
    public static final int COL_DORADO = 1;
    public static final int COL_CARMESI = 2;
    public static final int COL_ESMERALDA = 3;
    public static final int COL_VIOLETA = 4;
    public static final int COL_BLANCO = 5;
    public static final int COL_NARANJA = 6;
    public static final int COL_CENIZA = 7;

    private static final Color[] PALETA = {
            new Color(56, 189, 248),
            new Color(250, 204, 21),
            new Color(248, 113, 113),
            new Color(74, 222, 128),
            new Color(192, 132, 252),
            new Color(255, 255, 255),
            new Color(251, 146, 60),
            new Color(148, 163, 184)
    };

    private static final AlphaComposite[] ALFAS = new AlphaComposite[33];
    static {
        for (int i = 0; i < ALFAS.length; i++) {
            ALFAS[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / 32f);
        }
    }

    private static final BasicStroke STROKE_1_5 = new BasicStroke(1.5f);
    private static final BasicStroke STROKE_2 = new BasicStroke(2f);
    private static final BasicStroke STROKE_3 = new BasicStroke(3f);
    private static final BasicStroke STROKE_4 = new BasicStroke(4f);
    private static final BasicStroke STROKE_5 = new BasicStroke(5f);

    private static final Font FONT_CUTIN_TAG = new Font("Monospaced", Font.BOLD, 13);
    private static final Font FONT_CUTIN_TITULO = new Font("Serif", Font.BOLD, 34);
    private static final Font FONT_CUTIN_TITULO_MINI = new Font("Serif", Font.BOLD, 28);
    private static final Font FONT_CUTIN_SUB = new Font("SansSerif", Font.BOLD, 15);
    private static final Font FONT_FIN_KO = new Font("Serif", Font.BOLD, 56);
    private static final Font FONT_FIN_TITULO = new Font("Serif", Font.BOLD, 42);
    private static final Font FONT_FIN_SUB = new Font("SansSerif", Font.BOLD, 16);
    private static final Font FONT_HINT = new Font("Monospaced", Font.PLAIN, 12);

    private static final Color COLOR_TELON = new Color(6, 10, 22);
    private static final Color COLOR_TELON_DERROTA = new Color(18, 4, 10);
    private static final Color COLOR_SOMBRA_TXT = new Color(6, 9, 18);

    // ---------- Cache de sprites escalados y siluetas ----------
    private final Map<String, BufferedImage> cacheEscalados = new HashMap<>(64);
    private final Map<String, BufferedImage> cacheSiluetas = new HashMap<>(64);

    // ---------- Pool fijo de particulas (cero GC por frame) ----------
    private static final int MAX_PARTICULAS = 112;
    private final double[] pX = new double[MAX_PARTICULAS];
    private final double[] pY = new double[MAX_PARTICULAS];
    private final double[] pVx = new double[MAX_PARTICULAS];
    private final double[] pVy = new double[MAX_PARTICULAS];
    private final double[] pGrav = new double[MAX_PARTICULAS];
    private final float[] pTam = new float[MAX_PARTICULAS];
    private final int[] pVida = new int[MAX_PARTICULAS];
    private final int[] pMaxVida = new int[MAX_PARTICULAS];
    private final int[] pCol = new int[MAX_PARTICULAS];
    private int cursorParticula = 0;

    // ---------- Pool fijo de ondas expansivas ----------
    private static final int MAX_ONDAS = 10;
    private final double[] oX = new double[MAX_ONDAS];
    private final double[] oY = new double[MAX_ONDAS];
    private final double[] oMaxR = new double[MAX_ONDAS];
    private final int[] oVida = new int[MAX_ONDAS];
    private final int[] oMaxVida = new int[MAX_ONDAS];
    private final int[] oCol = new int[MAX_ONDAS];
    private int cursorOnda = 0;

    private final Random rnd = new Random(1337);

    // ---------- Temblor de pantalla (Screen Shake) ----------
    private int shakeFrames = 0;
    private int shakeMaxFrames = 1;
    private double shakeAmplitud = 0;
    private int shakeOffsetX = 0;
    private int shakeOffsetY = 0;

    // ---------- Cut-In estilo KOF / SNK All Star ----------
    private boolean cutInActivo = false;
    private BufferedImage cutInSprite;
    private String cutInEtiqueta = "";
    private String cutInTitulo = "";
    private String cutInSubtitulo = "";
    private Color cutInColor1 = PALETA[COL_CIAN];
    private Color cutInColor2 = PALETA[COL_DORADO];
    private boolean cutInDesdeIzquierda = true;
    private boolean cutInEspecial = true;
    private int cutInFrame = 0;
    private int cutInTotalFrames = 20;
    private Runnable cutInAlTerminar;

    // Geometria reusable para la banda diagonal (evita crear Polygon cada frame)
    private final Polygon bandaPoly = new Polygon(new int[4], new int[4], 4);
    private final int[] bandaXs = bandaPoly.xpoints;
    private final int[] bandaYs = bandaPoly.ypoints;

    // ---------- Secuencia de Victoria / Derrota ----------
    public enum TipoFinal { NINGUNO, VICTORIA, DERROTA }

    private TipoFinal finalTipo = TipoFinal.NINGUNO;
    private int finalFrame = 0;
    private int finalTotalFrames = 62;
    private BufferedImage finalSprite;
    private String finalTitulo = "";
    private String finalSubtitulo = "";
    private Runnable finalAlTerminar;

    public static AlphaComposite alfa(double a) {
        int idx = (int) Math.round(Math.max(0.0, Math.min(1.0, a)) * 32.0);
        return ALFAS[idx];
    }

    public static Color colorPaleta(int idx) {
        return PALETA[(idx >= 0 && idx < PALETA.length) ? idx : 0];
    }

    // ---------- Cache optimizada de sprites y siluetas ----------

    public BufferedImage spriteEscalado(BufferedImage orig, int w, int h) {
        if (orig == null || w <= 0 || h <= 0) {
            return orig;
        }
        if (orig.getWidth() == w && orig.getHeight() == h) {
            return orig;
        }
        String key = System.identityHashCode(orig) + "_" + w + "x" + h;
        BufferedImage cached = cacheEscalados.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D gp = dst.createGraphics();
        gp.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                orig.getHeight() > 64
                        ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                        : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gp.drawImage(orig, 0, 0, w, h, null);
        gp.dispose();
        cacheEscalados.put(key, dst);
        return dst;
    }

    /**
     * Genera (una sola vez por sprite+tamano+color) una silueta solida tintada
     * usando AlphaComposite.SrcIn (ultra rapido, sin bucles pixel a pixel).
     */
    public BufferedImage siluetaTintada(BufferedImage escalado, Color color) {
        if (escalado == null || color == null) {
            return escalado;
        }
        String key = System.identityHashCode(escalado) + "_" + color.getRGB();
        BufferedImage cached = cacheSiluetas.get(key);
        if (cached != null) {
            return cached;
        }
        int w = escalado.getWidth();
        int h = escalado.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = out.createGraphics();
        g.drawImage(escalado, 0, 0, null);
        g.setComposite(AlphaComposite.SrcIn);
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        cacheSiluetas.put(key, out);
        return out;
    }

    // ---------- Disparadores de efectos ----------

    public void lanzarShake(double amplitud, int frames) {
        this.shakeAmplitud = Math.max(this.shakeAmplitud, amplitud);
        this.shakeFrames = Math.max(this.shakeFrames, frames);
        this.shakeMaxFrames = Math.max(1, frames);
    }

    public int getShakeOffsetX() {
        return shakeOffsetX;
    }

    public int getShakeOffsetY() {
        return shakeOffsetY;
    }

    public void lanzarChispas(double x, double y, int cantidad, int colorIdx, double velocidadBase, double gravedad) {
        for (int i = 0; i < cantidad; i++) {
            int idx = cursorParticula;
            cursorParticula = (cursorParticula + 1) % MAX_PARTICULAS;
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double vel = velocidadBase * (0.45 + rnd.nextDouble() * 0.95);
            pX[idx] = x + (rnd.nextDouble() - 0.5) * 14.0;
            pY[idx] = y + (rnd.nextDouble() - 0.5) * 14.0;
            pVx[idx] = Math.cos(ang) * vel;
            pVy[idx] = Math.sin(ang) * vel;
            pGrav[idx] = gravedad;
            pTam[idx] = 3.0f + rnd.nextFloat() * 4.5f;
            int vida = 12 + rnd.nextInt(14);
            pVida[idx] = vida;
            pMaxVida[idx] = vida;
            pCol[idx] = colorIdx;
        }
    }

    public void lanzarOnda(double x, double y, double maxRadio, int colorIdx, int duracionFrames) {
        int idx = cursorOnda;
        cursorOnda = (cursorOnda + 1) % MAX_ONDAS;
        oX[idx] = x;
        oY[idx] = y;
        oMaxR[idx] = maxRadio;
        oVida[idx] = duracionFrames;
        oMaxVida[idx] = Math.max(1, duracionFrames);
        oCol[idx] = colorIdx;
    }

    private void lanzarParticulaAmbienteFinal(int w, int h, boolean haciaArriba, int colorIdx) {
        int idx = cursorParticula;
        cursorParticula = (cursorParticula + 1) % MAX_PARTICULAS;
        pX[idx] = rnd.nextDouble() * Math.max(1, w);
        pY[idx] = haciaArriba ? (h + 6) : -6;
        pVx[idx] = (rnd.nextDouble() - 0.5) * 1.4;
        pVy[idx] = haciaArriba ? -(2.4 + rnd.nextDouble() * 3.6) : (1.5 + rnd.nextDouble() * 2.4);
        pGrav[idx] = 0.0;
        pTam[idx] = 3.5f + rnd.nextFloat() * 4.5f;
        int vida = 34 + rnd.nextInt(26);
        pVida[idx] = vida;
        pMaxVida[idx] = vida;
        pCol[idx] = colorIdx;
    }

    public void lanzarCutIn(BufferedImage sprite, String etiqueta, String titulo, String subtitulo,
                            Color c1, Color c2, boolean desdeIzquierda, boolean esEspecial,
                            Runnable alTerminar) {
        this.cutInActivo = true;
        this.cutInSprite = sprite;
        this.cutInEtiqueta = etiqueta != null ? etiqueta : "[ ATAQUE ]";
        this.cutInTitulo = titulo != null ? titulo.toUpperCase() : "ATAQUE";
        this.cutInSubtitulo = subtitulo != null ? subtitulo : "";
        this.cutInColor1 = c1 != null ? c1 : PALETA[COL_CIAN];
        this.cutInColor2 = c2 != null ? c2 : PALETA[COL_DORADO];
        this.cutInDesdeIzquierda = desdeIzquierda;
        this.cutInEspecial = esEspecial;
        this.cutInFrame = 0;
        this.cutInTotalFrames = esEspecial ? 21 : 13;
        this.cutInAlTerminar = alTerminar;
    }

    public boolean hayCutInActivo() {
        return cutInActivo;
    }

    public void iniciarVictoria(BufferedImage spriteHeroe, String subtitulo, Runnable alTerminar) {
        this.cutInActivo = false;
        this.cutInAlTerminar = null;
        this.finalTipo = TipoFinal.VICTORIA;
        this.finalFrame = 0;
        this.finalTotalFrames = 62;
        this.finalSprite = spriteHeroe;
        this.finalTitulo = "¡VICTORIA!";
        this.finalSubtitulo = subtitulo != null ? subtitulo : "Zona despejada";
        this.finalAlTerminar = alTerminar;
        lanzarShake(7.0, 12);
    }

    public void iniciarDerrota(BufferedImage spriteCaido, String subtitulo, Runnable alTerminar) {
        this.cutInActivo = false;
        this.cutInAlTerminar = null;
        this.finalTipo = TipoFinal.DERROTA;
        this.finalFrame = 0;
        this.finalTotalFrames = 64;
        this.finalSprite = spriteCaido;
        this.finalTitulo = "DERROTA";
        this.finalSubtitulo = subtitulo != null ? subtitulo : "Señal de vida perdida";
        this.finalAlTerminar = alTerminar;
        lanzarShake(9.5, 16);
    }

    public boolean haySecuenciaFinalActiva() {
        return finalTipo != TipoFinal.NINGUNO;
    }

    /** Permite al jugador saltar la secuencia final tras ver el golpe inicial. */
    public boolean intentarSaltarFinal() {
        if (finalTipo == TipoFinal.NINGUNO || finalFrame < 18) {
            return false;
        }
        Runnable cb = finalAlTerminar;
        finalTipo = TipoFinal.NINGUNO;
        finalAlTerminar = null;
        if (cb != null) {
            cb.run();
        }
        return true;
    }

    // ---------- Actualizacion por frame ----------

    public void avanzarFrame(int w, int h) {
        // Shake
        if (shakeFrames > 0) {
            double decay = (double) shakeFrames / shakeMaxFrames;
            double mag = shakeAmplitud * decay;
            shakeOffsetX = (int) Math.round((rnd.nextDouble() * 2.0 - 1.0) * mag);
            shakeOffsetY = (int) Math.round((rnd.nextDouble() * 2.0 - 1.0) * mag * 0.7);
            shakeFrames--;
            if (shakeFrames == 0) {
                shakeAmplitud = 0;
                shakeOffsetX = 0;
                shakeOffsetY = 0;
            }
        }

        // Particulas
        for (int i = 0; i < MAX_PARTICULAS; i++) {
            if (pVida[i] > 0) {
                pX[i] += pVx[i];
                pY[i] += pVy[i];
                pVy[i] += pGrav[i];
                pVx[i] *= 0.96;
                pVida[i]--;
            }
        }

        // Ondas
        for (int i = 0; i < MAX_ONDAS; i++) {
            if (oVida[i] > 0) {
                oVida[i]--;
            }
        }

        // Cut-in
        if (cutInActivo) {
            cutInFrame++;
            if (cutInFrame >= cutInTotalFrames) {
                cutInActivo = false;
                Runnable cb = cutInAlTerminar;
                cutInAlTerminar = null;
                if (cb != null) {
                    cb.run();
                }
            }
        }

        // Secuencia final (Victoria / Derrota)
        if (finalTipo != TipoFinal.NINGUNO) {
            if (finalTipo == TipoFinal.VICTORIA && (finalFrame % 2 == 0)) {
                lanzarParticulaAmbienteFinal(w, h, true, (finalFrame % 4 == 0) ? COL_DORADO : COL_CIAN);
            } else if (finalTipo == TipoFinal.DERROTA && (finalFrame % 2 == 0)) {
                lanzarParticulaAmbienteFinal(w, h, false, (finalFrame % 4 == 0) ? COL_CARMESI : COL_CENIZA);
            }
            finalFrame++;
            if (finalFrame >= finalTotalFrames) {
                finalTipo = TipoFinal.NINGUNO;
                Runnable cb = finalAlTerminar;
                finalAlTerminar = null;
                if (cb != null) {
                    cb.run();
                }
            }
        }
    }

    // ---------- Renderizado ----------

    public void dibujarParticulasYOndas(Graphics2D g2) {
        Composite compOrig = g2.getComposite();
        // Ondas
        for (int i = 0; i < MAX_ONDAS; i++) {
            if (oVida[i] <= 0) {
                continue;
            }
            double t = 1.0 - (double) oVida[i] / oMaxVida[i];
            double ease = 1.0 - Math.pow(1.0 - t, 2.0);
            int r = (int) Math.max(4, oMaxR[i] * ease);
            g2.setComposite(alfa(1.0 - t));
            g2.setColor(PALETA[oCol[i]]);
            g2.setStroke(t < 0.35 ? STROKE_4 : STROKE_2);
            g2.drawOval((int) oX[i] - r, (int) oY[i] - r, r * 2, r * 2);
        }

        // Particulas
        for (int i = 0; i < MAX_PARTICULAS; i++) {
            if (pVida[i] <= 0) {
                continue;
            }
            double ratio = (double) pVida[i] / pMaxVida[i];
            g2.setComposite(alfa(ratio));
            g2.setColor(PALETA[pCol[i]]);
            int sz = Math.max(2, Math.round(pTam[i] * (float) (0.45 + 0.55 * ratio)));
            g2.fillOval((int) pX[i] - sz / 2, (int) pY[i] - sz / 2, sz, sz);
        }
        g2.setComposite(compOrig);
    }

    public void dibujarOverlaysSuperiores(Graphics2D g2, int w, int h) {
        if (cutInActivo) {
            dibujarCutIn(g2, w, h);
        }
        if (finalTipo == TipoFinal.VICTORIA) {
            dibujarVictoria(g2, w, h);
        } else if (finalTipo == TipoFinal.DERROTA) {
            dibujarDerrota(g2, w, h);
        }
    }

    private void dibujarCutIn(Graphics2D g2, int w, int h) {
        double t = Math.min(1.0, (double) cutInFrame / Math.max(1, cutInTotalFrames));
        double openT = Math.min(1.0, t / 0.20);
        double closeT = t > 0.78 ? (t - 0.78) / 0.22 : 0.0;
        double vis = easeOutCubic(openT) * (1.0 - easeInQuad(closeT));
        if (vis <= 0.02) {
            return;
        }

        Composite compOrig = g2.getComposite();
        Shape clipOrig = g2.getClip();

        // 1. Telon dramatico oscuro
        float dimAlpha = (float) ((cutInEspecial ? 0.58 : 0.38) * vis);
        g2.setComposite(alfa(dimAlpha));
        g2.setColor(COLOR_TELON);
        g2.fillRect(0, 0, w, h);

        // 2. Geometria de la banda diagonal estilo KOF All Star
        int centerY = (int) (h * 0.48);
        int halfH = Math.max(16, (int) (h * (cutInEspecial ? 0.21 : 0.165) * vis));
        int inclinacion = cutInDesdeIzquierda ? -38 : 38;

        bandaXs[0] = -20;
        bandaYs[0] = centerY - halfH + inclinacion;
        bandaXs[1] = w + 20;
        bandaYs[1] = centerY - halfH - inclinacion;
        bandaXs[2] = w + 20;
        bandaYs[2] = centerY + halfH - inclinacion;
        bandaXs[3] = -20;
        bandaYs[3] = centerY + halfH + inclinacion;
        bandaPoly.invalidate();

        // Resplandor exterior de la banda
        g2.setComposite(alfa(0.32 * vis));
        g2.setColor(cutInColor1);
        g2.setStroke(STROKE_5);
        g2.drawLine(bandaXs[0], bandaYs[0] - 4, bandaXs[1], bandaYs[1] - 4);
        g2.drawLine(bandaXs[3], bandaYs[3] + 4, bandaXs[2], bandaYs[2] + 4);

        // Relleno degradado de la banda (recortado al paralelogramo)
        g2.setClip(bandaPoly);
        g2.setComposite(alfa(0.94));
        if (cutInDesdeIzquierda) {
            g2.setPaint(new GradientPaint(0, centerY, cutInColor1.darker().darker(),
                    w * 0.85f, centerY, new Color(10, 14, 30)));
        } else {
            g2.setPaint(new GradientPaint(w * 0.15f, centerY, new Color(10, 14, 30),
                    w, centerY, cutInColor1.darker().darker()));
        }
        g2.fillRect(0, centerY - halfH - 50, w, halfH * 2 + 100);

        // Franja de energia central brillante
        g2.setComposite(alfa(0.24 * vis));
        g2.setColor(cutInColor2);
        g2.fillRect(0, centerY - halfH / 3, w, Math.max(8, halfH * 2 / 3));

        // 3. Lineas de velocidad (speed lines) en direccion del ataque
        int dir = cutInDesdeIzquierda ? 1 : -1;
        g2.setStroke(STROKE_2);
        for (int i = 0; i < 14; i++) {
            double laneFrac = ((i * 37) % 100) / 100.0;
            int ly = centerY - halfH + (int) (laneFrac * halfH * 2) + (cutInDesdeIzquierda ? 10 : -10);
            int len = 90 + ((i * 53) % 160);
            int travel = (int) ((cutInFrame * (46 + (i % 4) * 14)) % (w + 320));
            int lx = cutInDesdeIzquierda ? (travel - 180) : (w + 180 - travel);
            g2.setComposite(alfa((0.25 + (i % 3) * 0.18) * vis));
            g2.setColor((i % 3 == 0) ? Color.WHITE : ((i % 2 == 0) ? cutInColor2 : cutInColor1));
            g2.drawLine(lx, ly, lx + dir * len, ly - dir * 6);
        }

        // 4. Sprite del atacante entrando con golpe de velocidad + estelas fantasma
        if (cutInSprite != null) {
            double slideT = Math.min(1.0, t / 0.34);
            double slideEase = easeOutCubic(slideT);
            double exitShift = t > 0.78 ? easeInQuad((t - 0.78) / 0.22) * (w * 0.24) : 0.0;
            double zoom = 1.0 + 0.06 * Math.sin(Math.min(1.0, t * 1.4) * Math.PI * 0.5);

            int targetH = Math.max(140, Math.min(260, (int) (h * (cutInEspecial ? 0.39 : 0.34) * zoom)));
            int targetW = Math.max(80, Math.round(targetH * (float) cutInSprite.getWidth() / Math.max(1, cutInSprite.getHeight())));
            BufferedImage esc = spriteEscalado(cutInSprite, targetW, targetH);

            int destX = cutInDesdeIzquierda
                    ? (int) (w * 0.27 - targetW / 2.0)
                    : (int) (w * 0.73 - targetW / 2.0);
            int startX = cutInDesdeIzquierda ? -targetW - 40 : w + 40;
            int spriteX = (int) Math.round(startX + (destX - startX) * slideEase + dir * exitShift);
            int spriteY = centerY - targetH / 2 - 4;

            // Dos estelas fantasma tintadas detras del atacante
            BufferedImage sil1 = siluetaTintada(esc, cutInColor1);
            BufferedImage sil2 = siluetaTintada(esc, cutInColor2);
            double trailSpread = (1.0 - slideEase * 0.68) * 58.0 + 12.0;

            g2.setComposite(alfa(0.26 * vis));
            g2.drawImage(sil2, spriteX - (int) (dir * trailSpread * 1.7), spriteY + 4, null);
            g2.setComposite(alfa(0.46 * vis));
            g2.drawImage(sil1, spriteX - (int) (dir * trailSpread), spriteY + 2, null);

            // Destello de borde alrededor del sprite
            g2.setComposite(alfa(0.35 * vis));
            g2.drawImage(sil1, spriteX + dir * 4, spriteY - 2, null);

            // Sprite principal nitido
            g2.setComposite(alfa(Math.min(1.0, vis * 1.15)));
            g2.drawImage(esc, spriteX, spriteY, null);
        }

        // 5. Tipografia arcade: etiqueta + nombre del ataque + atacante
        double textT = Math.min(1.0, Math.max(0.0, (t - 0.08) / 0.25));
        double textEase = easeOutCubic(textT);
        int textMargin = (int) ((1.0 - textEase) * 80.0);

        int textZoneX = cutInDesdeIzquierda
                ? (int) (w * 0.45) + textMargin
                : (int) (w * 0.06) - textMargin;
        int textZoneW = (int) (w * 0.48);

        g2.setComposite(alfa(Math.min(1.0, textEase * vis * 1.2)));

        // Etiqueta superior
        g2.setFont(FONT_CUTIN_TAG);
        int tagY = centerY - (int) (halfH * 0.34);
        int tagX = cutInDesdeIzquierda ? textZoneX : (textZoneX + textZoneW - g2.getFontMetrics().stringWidth(cutInEtiqueta));
        g2.setColor(COLOR_SOMBRA_TXT);
        g2.drawString(cutInEtiqueta, tagX + 2, tagY + 2);
        g2.setColor(cutInColor2);
        g2.drawString(cutInEtiqueta, tagX, tagY);

        // Titulo del ataque (auto-escalado si es muy largo)
        Font fTitulo = cutInEspecial ? FONT_CUTIN_TITULO : FONT_CUTIN_TITULO_MINI;
        g2.setFont(fTitulo);
        FontMetrics fmTit = g2.getFontMetrics();
        if (fmTit.stringWidth(cutInTitulo) > textZoneW) {
            fTitulo = FONT_CUTIN_TITULO_MINI;
            g2.setFont(fTitulo);
            fmTit = g2.getFontMetrics();
        }
        int titX = cutInDesdeIzquierda ? textZoneX : (textZoneX + textZoneW - fmTit.stringWidth(cutInTitulo));
        int titY = centerY + 12;
        g2.setColor(COLOR_SOMBRA_TXT);
        g2.drawString(cutInTitulo, titX + 3, titY + 3);
        g2.setColor(Color.WHITE);
        g2.drawString(cutInTitulo, titX, titY);

        // Subtitulo (nombre del personaje)
        g2.setFont(FONT_CUTIN_SUB);
        FontMetrics fmSub = g2.getFontMetrics();
        int subX = cutInDesdeIzquierda ? textZoneX : (textZoneX + textZoneW - fmSub.stringWidth(cutInSubtitulo));
        int subY = titY + 28;
        g2.setColor(COLOR_SOMBRA_TXT);
        g2.drawString(cutInSubtitulo, subX + 2, subY + 2);
        g2.setColor(cutInColor1.brighter());
        g2.drawString(cutInSubtitulo, subX, subY);

        // Destello blanco inicial en los primeros 3 frames
        if (cutInFrame < 3) {
            g2.setComposite(alfa((3 - cutInFrame) * 0.22));
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, w, h);
        }

        // Bordes nitidos superior e inferior del paralelogramo
        g2.setClip(clipOrig);
        g2.setComposite(alfa(0.95 * vis));
        g2.setColor(Color.WHITE);
        g2.setStroke(STROKE_3);
        g2.drawLine(bandaXs[0], bandaYs[0], bandaXs[1], bandaYs[1]);
        g2.drawLine(bandaXs[3], bandaYs[3], bandaXs[2], bandaYs[2]);
        g2.setColor(cutInColor2);
        g2.setStroke(STROKE_1_5);
        g2.drawLine(bandaXs[0], bandaYs[0] + 4, bandaXs[1], bandaYs[1] + 4);
        g2.drawLine(bandaXs[3], bandaYs[3] - 4, bandaXs[2], bandaYs[2] - 4);

        g2.setComposite(compOrig);
    }

    private void dibujarVictoria(Graphics2D g2, int w, int h) {
        Composite compOrig = g2.getComposite();
        Shape clipOrig = g2.getClip();
        double t = Math.min(1.0, (double) finalFrame / finalTotalFrames);
        double fadeIn = easeOutCubic(Math.min(1.0, finalFrame / 10.0));

        // Telon nocturno dorado
        g2.setComposite(alfa(0.55 * fadeIn));
        g2.setColor(COLOR_TELON);
        g2.fillRect(0, 0, w, h);

        // Flash inicial K.O.
        if (finalFrame < 6) {
            g2.setComposite(alfa((6 - finalFrame) / 6.0 * 0.65));
            g2.setColor(PALETA[COL_DORADO]);
            g2.fillRect(0, 0, w, h);
        }

        // Emblema K.O. rapido en los primeros 18 frames
        if (finalFrame < 22) {
            double koT = finalFrame / 22.0;
            double koAlfa = koT < 0.65 ? 1.0 : 1.0 - (koT - 0.65) / 0.35;
            g2.setComposite(alfa(koAlfa));
            g2.setFont(FONT_FIN_KO);
            String ko = "¡K.O.!";
            FontMetrics fm = g2.getFontMetrics();
            int kx = (w - fm.stringWidth(ko)) / 2;
            int ky = (int) (h * 0.24) - (int) (koT * 12);
            g2.setColor(COLOR_SOMBRA_TXT);
            g2.drawString(ko, kx + 4, ky + 4);
            g2.setColor(PALETA[COL_DORADO]);
            g2.drawString(ko, kx, ky);
        }

        // Banda triunfal de victoria
        double bannerT = easeOutCubic(Math.min(1.0, Math.max(0.0, (finalFrame - 5) / 14.0)));
        if (bannerT > 0.02) {
            int cy = (int) (h * 0.54);
            int halfH = Math.max(20, (int) (h * 0.21 * bannerT));
            bandaXs[0] = -20; bandaYs[0] = cy - halfH - 22;
            bandaXs[1] = w + 20; bandaYs[1] = cy - halfH + 22;
            bandaXs[2] = w + 20; bandaYs[2] = cy + halfH + 22;
            bandaXs[3] = -20; bandaYs[3] = cy + halfH - 22;
            bandaPoly.invalidate();

            g2.setClip(bandaPoly);
            g2.setComposite(alfa(0.92 * bannerT));
            g2.setPaint(new GradientPaint(0, cy, new Color(14, 34, 72),
                    w, cy, new Color(48, 36, 14)));
            g2.fillRect(0, cy - halfH - 40, w, halfH * 2 + 80);

            // Rayos de luz giratorios detras del heroe
            int hx = (int) (w * 0.30);
            int hy = cy;
            g2.setComposite(alfa(0.22 * bannerT));
            g2.setColor(PALETA[COL_DORADO]);
            for (int i = 0; i < 8; i++) {
                double ang = (finalFrame * 0.04) + i * (Math.PI / 4.0);
                int rx = hx + (int) (Math.cos(ang) * 280);
                int ry = hy + (int) (Math.sin(ang) * 280);
                g2.setStroke(STROKE_4);
                g2.drawLine(hx, hy, rx, ry);
            }

            // Sprite heroico del Cazador
            if (finalSprite != null) {
                int targetH = Math.max(150, Math.min(250, (int) (h * 0.42)));
                int targetW = Math.max(90, Math.round(targetH * (float) finalSprite.getWidth() / Math.max(1, finalSprite.getHeight())));
                BufferedImage esc = spriteEscalado(finalSprite, targetW, targetH);
                BufferedImage aura = siluetaTintada(esc, PALETA[COL_DORADO]);

                int sx = hx - targetW / 2 - (int) ((1.0 - bannerT) * 140);
                int sy = cy - targetH / 2;
                int pulso = (int) Math.round(Math.sin(t * Math.PI * 4.0) * 3.0);

                g2.setComposite(alfa(0.45 * bannerT));
                g2.drawImage(aura, sx - 6, sy - 3 + pulso, null);
                g2.setComposite(alfa(bannerT));
                g2.drawImage(esc, sx, sy + pulso, null);
            }

            // Texto de victoria
            int tx = (int) (w * 0.48);
            g2.setComposite(alfa(bannerT));
            g2.setFont(FONT_CUTIN_TAG);
            g2.setColor(PALETA[COL_CIAN]);
            g2.drawString("[ COMBATE COMPLETADO // ZONA DESPEJADA ]", tx, cy - 34);

            g2.setFont(FONT_FIN_TITULO);
            g2.setColor(COLOR_SOMBRA_TXT);
            g2.drawString(finalTitulo, tx + 3, cy + 12);
            g2.setColor(PALETA[COL_DORADO]);
            g2.drawString(finalTitulo, tx, cy + 9);

            g2.setFont(FONT_FIN_SUB);
            g2.setColor(Color.WHITE);
            g2.drawString(finalSubtitulo, tx, cy + 40);

            g2.setClip(clipOrig);
            g2.setComposite(alfa(bannerT));
            g2.setColor(PALETA[COL_DORADO]);
            g2.setStroke(STROKE_3);
            g2.drawLine(bandaXs[0], bandaYs[0], bandaXs[1], bandaYs[1]);
            g2.drawLine(bandaXs[3], bandaYs[3], bandaXs[2], bandaYs[2]);
        }

        if (finalFrame >= 20) {
            dibujarHintContinuar(g2, w, h);
        }
        g2.setComposite(compOrig);
    }

    private void dibujarDerrota(Graphics2D g2, int w, int h) {
        Composite compOrig = g2.getComposite();
        Shape clipOrig = g2.getClip();
        double fadeIn = easeOutCubic(Math.min(1.0, finalFrame / 12.0));

        // Telon carmesi oscuro
        g2.setComposite(alfa(0.72 * fadeIn));
        g2.setColor(COLOR_TELON_DERROTA);
        g2.fillRect(0, 0, w, h);

        // Flash rojo inicial + grietas dramaticas
        if (finalFrame < 7) {
            g2.setComposite(alfa((7 - finalFrame) / 7.0 * 0.55));
            g2.setColor(PALETA[COL_CARMESI]);
            g2.fillRect(0, 0, w, h);
        }

        // Lineas de fractura emanando de la zona izquierda (Cazador)
        int ox = (int) (w * 0.24);
        int oy = (int) (h * 0.58);
        g2.setComposite(alfa(0.42 * fadeIn));
        g2.setColor(PALETA[COL_CARMESI]);
        g2.setStroke(STROKE_2);
        for (int i = 0; i < 7; i++) {
            double ang = -0.9 + i * 0.34;
            int gx = ox + (int) (Math.cos(ang) * (140 + (i % 3) * 70));
            int gy = oy + (int) (Math.sin(ang) * (120 + (i % 2) * 60));
            g2.drawLine(ox, oy, (ox + gx) / 2 + ((i % 2 == 0) ? 12 : -12), (oy + gy) / 2);
            g2.drawLine((ox + gx) / 2 + ((i % 2 == 0) ? 12 : -12), (oy + gy) / 2, gx, gy);
        }

        double bannerT = easeOutCubic(Math.min(1.0, Math.max(0.0, (finalFrame - 6) / 16.0)));
        if (bannerT > 0.02) {
            int cy = (int) (h * 0.52);
            int halfH = Math.max(18, (int) (h * 0.19 * bannerT));
            bandaXs[0] = -20; bandaYs[0] = cy - halfH + 24;
            bandaXs[1] = w + 20; bandaYs[1] = cy - halfH - 24;
            bandaXs[2] = w + 20; bandaYs[2] = cy + halfH - 24;
            bandaXs[3] = -20; bandaYs[3] = cy + halfH + 24;
            bandaPoly.invalidate();

            g2.setClip(bandaPoly);
            g2.setComposite(alfa(0.92 * bannerT));
            g2.setPaint(new GradientPaint(0, cy, new Color(56, 12, 22),
                    w, cy, new Color(16, 8, 16)));
            g2.fillRect(0, cy - halfH - 40, w, halfH * 2 + 80);

            if (finalSprite != null) {
                int targetH = Math.max(130, Math.min(210, (int) (h * 0.34)));
                int targetW = Math.max(80, Math.round(targetH * (float) finalSprite.getWidth() / Math.max(1, finalSprite.getHeight())));
                BufferedImage esc = spriteEscalado(finalSprite, targetW, targetH);
                BufferedImage sombra = siluetaTintada(esc, PALETA[COL_CARMESI]);
                int sx = (int) (w * 0.25) - targetW / 2;
                int sy = cy - targetH / 2 + (int) ((1.0 - bannerT) * -28);
                g2.setComposite(alfa(0.32 * bannerT));
                g2.drawImage(sombra, sx - 5, sy + 3, null);
                g2.setComposite(alfa(bannerT));
                g2.drawImage(esc, sx, sy, null);
            }

            int tx = (int) (w * 0.44);
            g2.setComposite(alfa(bannerT));
            g2.setFont(FONT_CUTIN_TAG);
            g2.setColor(PALETA[COL_CARMESI]);
            g2.drawString("[ SEÑAL DE VIDA PERDIDA // K.O. ]", tx, cy - 30);

            g2.setFont(FONT_FIN_TITULO);
            g2.setColor(COLOR_SOMBRA_TXT);
            g2.drawString(finalTitulo, tx + 3, cy + 14);
            g2.setColor(PALETA[COL_CARMESI]);
            g2.drawString(finalTitulo, tx, cy + 11);

            g2.setFont(FONT_FIN_SUB);
            g2.setColor(new Color(226, 232, 240));
            g2.drawString(finalSubtitulo, tx, cy + 40);

            g2.setClip(clipOrig);
            g2.setComposite(alfa(bannerT));
            g2.setColor(PALETA[COL_CARMESI]);
            g2.setStroke(STROKE_3);
            g2.drawLine(bandaXs[0], bandaYs[0], bandaXs[1], bandaYs[1]);
            g2.drawLine(bandaXs[3], bandaYs[3], bandaXs[2], bandaYs[2]);
        }

        if (finalFrame >= 20) {
            dibujarHintContinuar(g2, w, h);
        }
        g2.setComposite(compOrig);
    }

    private void dibujarHintContinuar(Graphics2D g2, int w, int h) {
        String hint = "Clic o ESPACIO para continuar ▸";
        g2.setFont(FONT_HINT);
        FontMetrics fm = g2.getFontMetrics();
        int hx = (w - fm.stringWidth(hint)) / 2;
        int hy = h - 22;
        g2.setComposite(alfa(0.75));
        g2.setColor(Color.WHITE);
        g2.drawString(hint, hx, hy);
    }

    private static double easeOutCubic(double t) {
        double inv = 1.0 - Math.max(0.0, Math.min(1.0, t));
        return 1.0 - inv * inv * inv;
    }

    private static double easeInQuad(double t) {
        double c = Math.max(0.0, Math.min(1.0, t));
        return c * c;
    }
}
