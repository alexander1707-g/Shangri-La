import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Efectos de sonido del combate.
 *
 * Todos los sonidos se sintetizan por codigo (no hay archivos de audio que
 * mantener), se generan una sola vez y se reproducen en un hilo aparte para
 * no bloquear la interfaz. Si el equipo no tiene salida de audio, el juego
 * simplemente continua en silencio.
 */
public final class GestorSonidos {

    public enum Efecto {
        GOLPE_JUGADOR,
        TORBELLINO,
        ESCUDO,
        GOLPE_ENEMIGO,
        HABILIDAD_ENEMIGA,
        ENEMIGO_DERROTADO,
        CUTIN_ESPECIAL,
        ESQUIVA_PERFECTA,
        VICTORIA_FANFARRIA,
        DERROTA_IMPACTO
    }

    private static final float TASA = 44100f;
    private static final AudioFormat FORMATO = new AudioFormat(TASA, 16, 1, true, false);

    private static final Map<Efecto, byte[]> CACHE = new EnumMap<>(Efecto.class);
    private static final ExecutorService HILO_AUDIO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "audio-juego");
        t.setDaemon(true);
        return t;
    });

    private static volatile boolean activo = true;

    private GestorSonidos() {
    }

    public static boolean estaActivo() {
        return activo;
    }

    public static void setActivo(boolean valor) {
        activo = valor;
    }

    /** Pre-sintetiza en segundo plano los efectos de combate para evitar micro-pausas al primer golpe. */
    public static void precalentar() {
        HILO_AUDIO.execute(() -> {
            for (Efecto ef : Efecto.values()) {
                synchronized (CACHE) {
                    CACHE.computeIfAbsent(ef, GestorSonidos::sintetizar);
                }
            }
        });
    }

    public static void reproducir(Efecto efecto) {
        if (!activo || efecto == null) {
            return;
        }
        HILO_AUDIO.execute(() -> {
            try {
                byte[] datos;
                synchronized (CACHE) {
                    datos = CACHE.computeIfAbsent(efecto, GestorSonidos::sintetizar);
                }
                Clip clip = AudioSystem.getClip();
                clip.open(FORMATO, datos, 0, datos.length);
                clip.addLineListener(ev -> {
                    if (ev.getType() == LineEvent.Type.STOP) {
                        clip.close();
                    }
                });
                clip.start();
            } catch (Exception | Error ignorado) {
                // Sin dispositivo de audio: el juego sigue sin sonido.
            }
        });
    }

    // ---------- Sintesis de cada efecto ----------

    private static byte[] sintetizar(Efecto efecto) {
        switch (efecto) {
            case GOLPE_JUGADOR:
                return golpeJugador();
            case TORBELLINO:
                return torbellino();
            case ESCUDO:
                return escudo();
            case GOLPE_ENEMIGO:
                return golpeEnemigo();
            case HABILIDAD_ENEMIGA:
                return habilidadEnemiga();
            case CUTIN_ESPECIAL:
                return cutinEspecial();
            case ESQUIVA_PERFECTA:
                return esquivaPerfecta();
            case VICTORIA_FANFARRIA:
                return victoriaFanfarria();
            case DERROTA_IMPACTO:
                return derrotaImpacto();
            case ENEMIGO_DERROTADO:
            default:
                return enemigoDerrotado();
        }
    }

    /** Tajo de espada: barrido agudo + impacto seco + destello metalico. */
    private static byte[] golpeJugador() {
        double[] s = new double[muestras(0.42)];
        Random rnd = new Random(7);
        mezclarRuidoFiltrado(s, rnd, 0.0, 0.16, 0.55, 0.6);
        barridoSeno(s, 0.0, 0.16, 500, 2400, 0.22, 3.0);
        golpeGrave(s, 0.11, 0.20, 210, 70, 0.75);
        tono(s, 0.11, 0.38, 1320, 0.16, 7.0);
        tono(s, 0.11, 0.34, 1980, 0.10, 8.0);
        return aPcm(s);
    }

    /** Torbellino de Eter: barrido largo con dos impactos. */
    private static byte[] torbellino() {
        double[] s = new double[muestras(0.62)];
        Random rnd = new Random(11);
        mezclarRuidoFiltrado(s, rnd, 0.0, 0.32, 0.5, 0.45);
        barridoSeno(s, 0.0, 0.32, 300, 1900, 0.25, 2.0);
        barridoSeno(s, 0.05, 0.36, 450, 2300, 0.14, 2.0);
        golpeGrave(s, 0.26, 0.20, 190, 60, 0.7);
        golpeGrave(s, 0.38, 0.20, 160, 55, 0.6);
        tono(s, 0.26, 0.34, 1500, 0.14, 6.0);
        return aPcm(s);
    }

    /** Escudo de Eter: arpegio ascendente cristalino. */
    private static byte[] escudo() {
        double[] s = new double[muestras(0.75)];
        double[] notas = {523.25, 659.25, 783.99, 1046.5};
        for (int i = 0; i < notas.length; i++) {
            double ini = i * 0.09;
            tono(s, ini, 0.45, notas[i], 0.26, 5.5);
            tono(s, ini, 0.45, notas[i] * 2, 0.07, 7.0);
        }
        return aPcm(s);
    }

    /** Golpe recibido por el Cazador: impacto grave y sordo. */
    private static byte[] golpeEnemigo() {
        double[] s = new double[muestras(0.38)];
        Random rnd = new Random(13);
        golpeGrave(s, 0.0, 0.30, 150, 45, 0.95);
        mezclarRuidoFiltrado(s, rnd, 0.0, 0.12, 0.45, 0.8);
        tono(s, 0.0, 0.20, 95, 0.3, 9.0);
        return aPcm(s);
    }

    /** Habilidad enemiga: zumbido disonante descendente + impacto. */
    private static byte[] habilidadEnemiga() {
        double[] s = new double[muestras(0.60)];
        Random rnd = new Random(17);
        for (int i = 0; i < s.length; i++) {
            double t = i / TASA;
            if (t < 0.34) {
                double f = 880 - 600 * (t / 0.34);
                double vib = 1 + 0.04 * Math.sin(2 * Math.PI * 28 * t);
                double env = Math.exp(-2.2 * t / 0.34);
                double saw = 2 * ((f * vib * t) % 1.0) - 1;
                s[i] += saw * 0.22 * env;
                double sq = Math.signum(Math.sin(2 * Math.PI * f * 1.51 * t));
                s[i] += sq * 0.07 * env;
            }
        }
        mezclarRuidoFiltrado(s, rnd, 0.0, 0.2, 0.5, 0.5);
        golpeGrave(s, 0.30, 0.25, 140, 40, 0.9);
        return aPcm(s);
    }

    /** Enemigo derrotado: tono descendente apagado. */
    private static byte[] enemigoDerrotado() {
        double[] s = new double[muestras(0.55)];
        barridoSeno(s, 0.0, 0.5, 420, 70, 0.4, 2.2);
        barridoSeno(s, 0.0, 0.5, 630, 105, 0.15, 2.2);
        return aPcm(s);
    }

    /** Destello arcade de cut-in estilo fighting game: barrido agudo + golpe de energia. */
    private static byte[] cutinEspecial() {
        double[] s = new double[muestras(0.32)];
        Random rnd = new Random(23);
        mezclarRuidoFiltrado(s, rnd, 0.0, 0.14, 0.45, 0.45);
        barridoSeno(s, 0.0, 0.18, 420, 1950, 0.28, 3.0);
        tono(s, 0.06, 0.24, 1567.98, 0.18, 6.5);
        tono(s, 0.09, 0.22, 2093.0, 0.12, 7.5);
        return aPcm(s);
    }

    /** Esquiva perfecta: destello rapido ascendente. */
    private static byte[] esquivaPerfecta() {
        double[] s = new double[muestras(0.35)];
        barridoSeno(s, 0.0, 0.22, 620, 1680, 0.25, 3.2);
        tono(s, 0.05, 0.28, 987.77, 0.16, 5.5);
        tono(s, 0.11, 0.24, 1318.51, 0.18, 5.0);
        return aPcm(s);
    }

    /** Fanfarria corta de victoria: acorde heroico ascendente. */
    private static byte[] victoriaFanfarria() {
        double[] s = new double[muestras(1.15)];
        double[] notas = {523.25, 659.25, 783.99, 1046.50};
        for (int i = 0; i < notas.length; i++) {
            double ini = i * 0.11;
            double dur = (i == notas.length - 1) ? 0.75 : 0.35;
            tono(s, ini, dur, notas[i], i == notas.length - 1 ? 0.30 : 0.22, 4.0);
            tono(s, ini, dur, notas[i] * 1.5, 0.09, 5.5);
        }
        tono(s, 0.33, 0.78, 783.99, 0.14, 3.8);
        return aPcm(s);
    }

    /** Impacto dramatico de derrota: golpe grave + caida disonante. */
    private static byte[] derrotaImpacto() {
        double[] s = new double[muestras(1.05)];
        Random rnd = new Random(31);
        golpeGrave(s, 0.0, 0.45, 160, 38, 0.90);
        mezclarRuidoFiltrado(s, rnd, 0.0, 0.30, 0.55, 0.60);
        barridoSeno(s, 0.08, 0.90, 380, 62, 0.35, 2.0);
        barridoSeno(s, 0.08, 0.90, 452, 74, 0.20, 2.4);
        return aPcm(s);
    }

    // ---------- Bloques basicos de sintesis ----------

    private static int muestras(double segundos) {
        return (int) (segundos * TASA);
    }

    /** Seno con decaimiento exponencial. */
    private static void tono(double[] s, double inicio, double duracion, double freq,
                             double amp, double decaimiento) {
        int i0 = muestras(inicio);
        int n = muestras(duracion);
        for (int i = 0; i < n && i0 + i < s.length; i++) {
            double t = i / TASA;
            double env = Math.exp(-decaimiento * t / duracion) * Math.min(1.0, i / 90.0);
            s[i0 + i] += Math.sin(2 * Math.PI * freq * t) * amp * env;
        }
    }

    /** Seno de frecuencia variable (barrido), con envolvente de ataque/caida. */
    private static void barridoSeno(double[] s, double inicio, double duracion,
                                    double f0, double f1, double amp, double decaimiento) {
        int i0 = muestras(inicio);
        int n = muestras(duracion);
        double fase = 0;
        for (int i = 0; i < n && i0 + i < s.length; i++) {
            double p = (double) i / n;
            double f = f0 + (f1 - f0) * p;
            fase += 2 * Math.PI * f / TASA;
            double env = Math.exp(-decaimiento * p) * Math.min(1.0, i / 120.0);
            s[i0 + i] += Math.sin(fase) * amp * env;
        }
    }

    /** Impacto grave: seno que cae de frecuencia con un clic inicial. */
    private static void golpeGrave(double[] s, double inicio, double duracion,
                                   double f0, double f1, double amp) {
        int i0 = muestras(inicio);
        int n = muestras(duracion);
        double fase = 0;
        for (int i = 0; i < n && i0 + i < s.length; i++) {
            double p = (double) i / n;
            double f = f1 + (f0 - f1) * Math.exp(-6 * p);
            fase += 2 * Math.PI * f / TASA;
            double env = Math.exp(-5 * p);
            s[i0 + i] += Math.sin(fase) * amp * env;
            if (i < 60) {
                s[i0 + i] += (1 - i / 60.0) * 0.25 * amp;
            }
        }
    }

    /** Ruido blanco suavizado (pasa-bajos simple) con caida exponencial. */
    private static void mezclarRuidoFiltrado(double[] s, Random rnd, double inicio, double duracion,
                                             double suavizado, double amp) {
        int i0 = muestras(inicio);
        int n = muestras(duracion);
        double previo = 0;
        for (int i = 0; i < n && i0 + i < s.length; i++) {
            double p = (double) i / n;
            double ruido = rnd.nextDouble() * 2 - 1;
            previo = previo * suavizado + ruido * (1 - suavizado);
            double env = Math.exp(-4 * p) * Math.min(1.0, i / 60.0);
            s[i0 + i] += previo * amp * env;
        }
    }

    private static byte[] aPcm(double[] s) {
        byte[] out = new byte[s.length * 2];
        for (int i = 0; i < s.length; i++) {
            double v = Math.tanh(s[i] * 1.1);
            int pcm = (int) Math.round(v * 30000);
            out[2 * i] = (byte) (pcm & 0xFF);
            out[2 * i + 1] = (byte) ((pcm >> 8) & 0xFF);
        }
        return out;
    }
}
