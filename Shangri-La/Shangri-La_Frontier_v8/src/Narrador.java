import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Narrador cinematografico de la historia.
 *
 * Reproduce archivos de audio WAV pregrabados de estudio (estilo narrador
 * epico de videojuego) desde "audio/", "src/audio/" o el classpath "/audio/".
 * Si algun texto dinamico no tiene audio pregrabado, usa la sintesis de voz
 * del sistema operativo como respaldo silencioso.
 */
public final class Narrador {

    private static final String SO = System.getProperty("os.name", "").toLowerCase();
    private static final Map<String, String> MAPA_PREFIJOS = crearMapaPrefijos();

    private static volatile Process procesoTts;
    private static volatile Clip clipActual;
    private static volatile boolean activada = true;
    private static volatile boolean hablando = false;
    private static volatile String ultimaClave;
    private static volatile String ultimoTexto;
    private static volatile Runnable alCambiarEstado;

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(Narrador::detener));
    }

    private Narrador() {
    }

    public static boolean estaActivada() {
        return activada;
    }

    public static void setActivada(boolean valor) {
        activada = valor;
        if (!valor) {
            detener();
        }
        notificarCambioEstado();
    }

    public static boolean estaHablando() {
        return hablando;
    }

    public static void setAlCambiarEstado(Runnable listener) {
        alCambiarEstado = listener;
    }

    /** Reproduce la narracion buscando automaticamente su clip WAV o usando TTS de respaldo. */
    public static void hablar(String texto) {
        hablar(resolverClave(texto), texto);
    }

    /** Reproduce un clip especifico por clave (ej. "prologo", "prueba_voz") con texto de respaldo. */
    public static void hablar(String claveAudio, String textoFallback) {
        detener();
        ultimaClave = claveAudio;
        ultimoTexto = textoFallback;
        if (!activada) {
            return;
        }
        if (claveAudio != null && !claveAudio.isEmpty()) {
            if (reproducirWav(claveAudio)) {
                return;
            }
        }
        if (textoFallback == null || textoFallback.trim().isEmpty()) {
            return;
        }
        reproducirTtsSistema(textoFallback);
    }

    /** Vuelve a reproducir la ultima narracion lanzada. */
    public static void repetir() {
        if (!activada) {
            return;
        }
        if (ultimaClave != null || ultimoTexto != null) {
            hablar(ultimaClave, ultimoTexto);
        }
    }

    public static void detener() {
        hablando = false;
        Clip c = clipActual;
        clipActual = null;
        if (c != null) {
            try {
                c.stop();
                c.close();
            } catch (Exception ignored) {
            }
        }
        Process p = procesoTts;
        procesoTts = null;
        if (p != null) {
            try {
                p.destroyForcibly();
            } catch (Exception ignored) {
            }
        }
        notificarCambioEstado();
    }

    // ---------- Reproduccion WAV ----------

    private static boolean reproducirWav(String clave) {
        String archivo = clave.endsWith(".wav") ? clave : clave + ".wav";
        try (InputStream raw = abrirAudio(archivo)) {
            if (raw == null) {
                return false;
            }
            BufferedInputStream bis = new BufferedInputStream(raw);
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(bis)) {
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                clipActual = clip;
                hablando = true;
                notificarCambioEstado();
                clip.addLineListener(ev -> {
                    if (ev.getType() == LineEvent.Type.STOP) {
                        if (clipActual == clip) {
                            clipActual = null;
                            hablando = false;
                            notificarCambioEstado();
                        }
                        try {
                            clip.close();
                        } catch (Exception ignored) {
                        }
                    }
                });
                clip.start();
                return true;
            }
        } catch (Exception | Error ignored) {
            clipActual = null;
            hablando = false;
            return false;
        }
    }

    private static InputStream abrirAudio(String nombreArchivo) {
        String[] rutas = {
                "audio/" + nombreArchivo,
                "src/audio/" + nombreArchivo,
                "Shangri-La Frontier/audio/" + nombreArchivo,
                "Shangri-La Frontier/src/audio/" + nombreArchivo
        };
        for (String ruta : rutas) {
            File f = new File(ruta);
            if (f.exists() && f.isFile()) {
                try {
                    return new FileInputStream(f);
                } catch (Exception ignored) {
                }
            }
        }
        return Narrador.class.getResourceAsStream("/audio/" + nombreArchivo);
    }

    // ---------- Mapeo automatico texto -> clip WAV ----------

    private static String resolverClave(String texto) {
        if (texto == null || texto.isEmpty()) {
            return null;
        }
        String norm = normalizar(texto);
        for (Map.Entry<String, String> entry : MAPA_PREFIJOS.entrySet()) {
            if (norm.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static Map<String, String> crearMapaPrefijos() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(normalizar(Historia.TITULO_PROLOGO), "prologo");
        m.put(normalizar(Historia.TITULO_PRE_NIVEL1), "pre_nivel1");
        m.put(normalizar(Historia.TITULO_INTERLUDIO_1), "interludio_1");
        m.put(normalizar(Historia.TITULO_CAMPAMENTO_1), "campamento_1");
        m.put(normalizar(Historia.TITULO_PRE_NIVEL2), "pre_nivel2");
        m.put(normalizar(Historia.TITULO_JEFE2), "jefe_2");
        m.put(normalizar(Historia.TITULO_INTERLUDIO_2), "interludio_2");
        m.put(normalizar(Historia.TITULO_BOTIN_2), "botin_2");
        m.put(normalizar(Historia.TITULO_PRE_NIVEL3), "pre_nivel3");
        m.put(normalizar(Historia.TITULO_JEFE3), "jefe_3");
        m.put(normalizar(Historia.TITULO_INTERLUDIO_3), "interludio_3");
        m.put(normalizar(Historia.TITULO_CAMPAMENTO_3), "campamento_3");
        m.put(normalizar(Historia.TITULO_PRE_NIVEL4), "pre_nivel4");
        m.put(normalizar(Historia.TITULO_INTERLUDIO_4), "interludio_4");
        m.put(normalizar(Historia.TITULO_BOTIN_4), "botin_4");
        m.put(normalizar(Historia.TITULO_PUERTA), "puerta");
        m.put(normalizar(Historia.TITULO_PRE_NIVEL5), "pre_nivel5");
        m.put(normalizar(Historia.TITULO_JEFE5), "jefe_5");
        m.put(normalizar(Historia.TITULO_FINAL), "final");

        // Resultados de minijuegos
        m.put(normalizar(Historia.RES_CAMPAMENTO_PERFECTO), "campamento_res_perfecto");
        m.put(normalizar(Historia.RES_CAMPAMENTO_BIEN), "campamento_res_bien");
        m.put(normalizar(Historia.RES_CAMPAMENTO_MAL), "campamento_res_mal");

        m.put(normalizar(Historia.RES_BOTIN_PERFECTO), "botin_res_perfecto");
        m.put(normalizar(Historia.RES_BOTIN_BIEN), "botin_res_bien");
        m.put(normalizar(Historia.RES_BOTIN_MAL), "botin_res_mal");

        m.put(normalizar(Historia.RES_PUERTA_PERFECTO), "puerta_res_perfecto");
        m.put(normalizar(Historia.RES_PUERTA_BIEN), "puerta_res_bien");
        m.put(normalizar(Historia.RES_PUERTA_MAL), "puerta_res_mal");

        // Victorias y derrota
        m.put("todos los guardianes de los patios del castillo", "victoria_nivel1");
        m.put("derrotado a la abeja reina imperial", "victoria_nivel2");
        m.put("escorpion gigante se hace anicos", "victoria_nivel3");
        m.put("muertos de la marea vuelven a hundirse", "victoria_nivel4");
        m.put("wethermon cae de rodillas y se aparta del sarcofago", "victoria_nivel5");
        m.put("has caido en combate", "derrota");

        // Reliquias / Mejoras
        for (Mejora mejora : Mejora.values()) {
            m.put(normalizar(mejora.getNombre()), "mejora_" + mejora.getId());
        }
        return m;
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("\\s+", " ")
                .trim();
    }

    // ---------- Respaldo TTS del sistema ----------

    private static void reproducirTtsSistema(String texto) {
        final String limpio = limpiar(texto);
        if (limpio.isEmpty()) {
            return;
        }
        hablando = true;
        notificarCambioEstado();
        Thread t = new Thread(() -> {
            try {
                for (String[] cmd : comandos()) {
                    if (intentar(cmd, limpio)) {
                        return;
                    }
                }
            } finally {
                if (procesoTts == null && clipActual == null) {
                    hablando = false;
                    notificarCambioEstado();
                }
            }
        }, "narrador-tts");
        t.setDaemon(true);
        t.start();
    }

    private static boolean intentar(String[] cmd, String texto) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            procesoTts = p;
            try (OutputStream os = p.getOutputStream()) {
                os.write(texto.getBytes(StandardCharsets.UTF_8));
            }
            p.getInputStream().readAllBytes();
            boolean ok = p.waitFor() == 0 || procesoTts != p;
            if (procesoTts == p) {
                procesoTts = null;
                hablando = false;
                notificarCambioEstado();
            }
            return ok;
        } catch (Exception e) {
            return false;
        }
    }

    private static String[][] comandos() {
        if (SO.contains("win")) {
            String ps = "try { [Console]::InputEncoding=[Text.Encoding]::UTF8;"
                    + "Add-Type -AssemblyName System.Speech;"
                    + "$s=New-Object System.Speech.Synthesis.SpeechSynthesizer;"
                    + "$v=$s.GetInstalledVoices()|Where-Object{$_.VoiceInfo.Culture.Name -like 'es*'}|Select-Object -First 1;"
                    + "if($v){$s.SelectVoice($v.VoiceInfo.Name)};$s.Rate=-1;"
                    + "$s.Speak([Console]::In.ReadToEnd()) } catch {}";
            return new String[][]{{"powershell", "-NoProfile", "-Command", ps}};
        }
        if (SO.contains("mac")) {
            return new String[][]{{"say", "-v", "Paulina", "-r", "165"}, {"say", "-r", "165"}};
        }
        return new String[][]{
                {"espeak-ng", "-v", "es", "-s", "140", "-p", "30"},
                {"espeak", "-v", "es", "-s", "140", "-p", "30"}};
    }

    private static String limpiar(String t) {
        return t.replaceAll("[═─★⚔⚡⚠✔✨🛡💀▸•]", " ")
                .replaceAll("\\s+", " ").trim();
    }

    private static void notificarCambioEstado() {
        Runnable r = alCambiarEstado;
        if (r != null) {
            javax.swing.SwingUtilities.invokeLater(r);
        }
    }
}
