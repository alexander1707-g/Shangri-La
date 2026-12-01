import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

/**
 * Carga y cachea los sprites tematicos de Shangri-La Frontier / Castillo de Valen.
 *
 * Busca primero archivos PNG en disco (carpeta "sprites/" o "src/sprites/") o en
 * el classpath ("/sprites/"). Si algun archivo no esta presente en el directorio de
 * ejecucion, sintetiza automaticamente su sprite pixel-art en memoria para garantizar
 * que el juego nunca falle por recursos faltantes.
 */
public final class GestorSprites {

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private GestorSprites() {
    }

    public static BufferedImage obtenerSpriteJugador(EstadoSprite estado) {
        if (estado == EstadoSprite.MUERTO) {
            return obtenerCazadorDerrotado();
        }
        String sufijo = sufijoEstado(estado);
        return cargarOSintetizar("cazador", sufijo, true);
    }

    /** Pose de derrota del Cazador (cazador_muerto.png); si no existe, usa la lapida. */
    private static BufferedImage obtenerCazadorDerrotado() {
        String clave = "cazador_muerto";
        if (!CACHE.containsKey(clave)) {
            BufferedImage img = intentarCargarPng(clave + ".png");
            CACHE.put(clave, img != null ? img : obtenerLapidaMuerto());
        }
        return CACHE.get(clave);
    }

    public static BufferedImage obtenerSpriteEnemigo(Enemigo enemigo, EstadoSprite estado) {
        if (enemigo == null) {
            return obtenerLapidaMuerto();
        }

        // Enemigos con sprites propios: conejos (nivel 1), abejas (nivel 2), escorpion (nivel 3) peces (nivel 4) y Wethermon (nivel 5).
        String conejo = resolverSpritePropio(normalizar(enemigo.getNombre()));
        if (conejo != null) {
            boolean caido = estado == EstadoSprite.MUERTO || !enemigo.estaVivo();
            BufferedImage imgConejo = cargarPngOpcional(conejo + "_" + (caido ? "muerto" : sufijoEstado(estado)));
            if (imgConejo != null) {
                return imgConejo;
            }
        }

        if (estado == EstadoSprite.MUERTO || !enemigo.estaVivo()) {
            return obtenerLapidaMuerto();
        }
        String sufijo = sufijoEstado(estado);

        // Los jefes reutilizan el sprite de un arquetipo existente, pero con un tinte propio.
        String norm = normalizar(enemigo.getNombre());
        if (norm.contains("custodio")) {
            return tintado("escudero", sufijo, new Color(214, 140, 52));   // bronce de autómata
        }
        if (norm.contains("arquitecto")) {
            return tintado("vigia", sufijo, new Color(110, 225, 255));     // cristal
        }

        String especial = resolverEspecial(norm);
        if (especial != null) {
            return especialProcedural(especial, sufijo);
        }

        String arquetipo = resolverArquetipoEnemigo(enemigo.getNombre());
        return cargarOSintetizar(arquetipo, sufijo, false);
    }

    /** Enemigos con sprites PNG propios (niveles 1 a 5). null si no es uno de ellos. */
    private static String resolverSpritePropio(String norm) {
        if (norm.equals("conejo vorpal de elite")) {
            return "conejo_capitan";
        }
        if (norm.equals("conejo vorpal")) {
            return "conejo";
        }
        // Nivel 2: la Abeja Reina Imperial (jefe) y las Abejas Imperiales que invoca.
        if (norm.equals("abeja reina imperial")) {
            return "abeja_reina";
        }
        if (norm.equals("abeja imperial")) {
            return "abeja";
        }
        // Nivel 3: el Escorpion de Cristal Dorado (jefe).
        if (norm.equals("escorpion gigante dorado de cristal")) {
            return "escorpion_dorado";
        }
        // Nivel 4: los cinco muertos vivientes comparten el sprite del pez humanoide.
        if (norm.equals("pescador podrido") || norm.equals("bagre cadaverico")
                || norm.equals("anguila espectral") || norm.equals("rape abisal muerto")
                || norm.equals("capitan escamoso")) {
            return "pez";
        }
        // Nivel 5: Wethermon, el Guardian de la Tumba (jefe final).
        if (norm.startsWith("wethermon")) {
            return "wethermon";
        }
        return null;
    }

    /** Carga (y cachea) un PNG por su nombre sin extension; null si no existe. */
    private static BufferedImage cargarPngOpcional(String clave) {
        if (!CACHE.containsKey(clave)) {
            CACHE.put(clave, intentarCargarPng(clave + ".png"));
        }
        return CACHE.get(clave);
    }

    /** Enemigos de los niveles 3 a 5 (dibujados en SpritesProcedurales). null si no es uno de ellos. */
    private static String resolverEspecial(String norm) {
        if (norm.contains("escorpion")) return "escorpion";
        if (norm.contains("wethermon")) return "wethermon";
        if (norm.contains("pescador")) return "pez_pescador";
        if (norm.contains("bagre")) return "pez_bagre";
        if (norm.contains("anguila")) return "pez_anguila";
        if (norm.contains("rape")) return "pez_rape";
        if (norm.contains("escamoso")) return "pez_capitan";
        return null;
    }

    private static BufferedImage especialProcedural(String clave, String sufijo) {
        String k = clave + "_" + sufijo;
        if (CACHE.containsKey(k)) {
            return CACHE.get(k);
        }
        BufferedImage img = intentarCargarPng(k + ".png");
        if (img == null) {
            boolean atacando = "atacando".equals(sufijo);
            BufferedImage base;
            if (clave.equals("escorpion")) {
                base = SpritesProcedurales.escorpion(atacando);
            } else if (clave.equals("wethermon")) {
                base = SpritesProcedurales.wethermon(atacando);
            } else {
                base = SpritesProcedurales.pezHumanoide(clave.substring(4), atacando);
            }
            img = "dano".equals(sufijo) ? SpritesProcedurales.danado(base) : base;
        }
        CACHE.put(k, img);
        return img;
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
    }

    /** Sprite base de un arquetipo recoloreado con un tinte (se cachea). */
    private static BufferedImage tintado(String arquetipo, String sufijo, Color tinte) {
        String clave = arquetipo + "_" + sufijo + "_tinte" + tinte.getRGB();
        if (CACHE.containsKey(clave)) {
            return CACHE.get(clave);
        }
        BufferedImage base = cargarOSintetizar(arquetipo, sufijo, false);
        BufferedImage out = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < base.getHeight(); y++) {
            for (int x = 0; x < base.getWidth(); x++) {
                int argb = base.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a == 0) {
                    continue;
                }
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                double luz = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
                double factor = 0.42 + 1.0 * luz;   // los contornos siguen siendo mas oscuros que el relleno
                int nr = (int) Math.min(255, tinte.getRed() * factor * 0.8 + r * 0.2);
                int ng = (int) Math.min(255, tinte.getGreen() * factor * 0.8 + g * 0.2);
                int nb = (int) Math.min(255, tinte.getBlue() * factor * 0.8 + b * 0.2);
                out.setRGB(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
            }
        }
        CACHE.put(clave, out);
        return out;
    }

    public static BufferedImage obtenerLapidaMuerto() {
        String clave = "lapida_muerto";
        if (CACHE.containsKey(clave)) {
            return CACHE.get(clave);
        }
        BufferedImage img = intentarCargarPng(clave + ".png");
        if (img == null) {
            img = sintetizarLapida();
        }
        CACHE.put(clave, img);
        return img;
    }

    private static String sufijoEstado(EstadoSprite estado) {
        if (estado == null) {
            return "quieto";
        }
        switch (estado) {
            case ATACANDO:
                return "atacando";
            case RECIBIENDO_DANO:
                return "dano";
            case MUERTO:
                return "muerto";
            case QUIETO:
            default:
                return "quieto";
        }
    }

    private static String resolverArquetipoEnemigo(String nombreEnemigo) {
        if (nombreEnemigo == null) {
            return "centinela";
        }
        String norm = Normalizer.normalize(nombreEnemigo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();

        if (norm.contains("arquero")) {
            return "arquero";
        }
        if (norm.contains("alabardero")) {
            return "alabardero";
        }
        if (norm.contains("escudero")) {
            return "escudero";
        }
        if (norm.contains("vigia")) {
            return "vigia";
        }
        if (norm.contains("capitan")) {
            return "capitan";
        }
        return "centinela";
    }

    private static BufferedImage cargarOSintetizar(String arquetipo, String sufijo, boolean mirarDerecha) {
        String clave = arquetipo + "_" + sufijo;
        if (CACHE.containsKey(clave)) {
            return CACHE.get(clave);
        }
        BufferedImage img = intentarCargarPng(clave + ".png");
        if (img == null) {
            img = sintetizarSpriteFallback(arquetipo, sufijo, mirarDerecha);
        }
        CACHE.put(clave, img);
        return img;
    }

    private static BufferedImage intentarCargarPng(String nombreArchivo) {
        String[] rutasPosibles = {
                "sprites/" + nombreArchivo,
                "src/sprites/" + nombreArchivo,
                "Shangri-La Frontier/sprites/" + nombreArchivo,
                "Shangri-La Frontier/src/sprites/" + nombreArchivo
        };
        for (String ruta : rutasPosibles) {
            File f = new File(ruta);
            if (f.exists() && f.isFile()) {
                try {
                    return EstilosUI.acelerarImagen(ImageIO.read(f));
                } catch (Exception ignored) {
                }
            }
        }
        try (InputStream is = GestorSprites.class.getResourceAsStream("/sprites/" + nombreArchivo)) {
            if (is != null) {
                return EstilosUI.acelerarImagen(ImageIO.read(is));
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // ---------- Sintetizador Pixel-Art Fallback (64x64) ----------

    private static BufferedImage sintetizarSpriteFallback(String arquetipo, String sufijo, boolean mirarDerecha) {
        if ("dano".equals(sufijo)) {
            BufferedImage base = sintetizarSpriteFallback(arquetipo, "quieto", mirarDerecha);
            BufferedImage danado = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    int sx = Math.min(63, Math.max(0, x + (mirarDerecha ? -4 : 4)));
                    int argb = base.getRGB(sx, y);
                    int a = (argb >>> 24) & 0xFF;
                    if (a > 0) {
                        int r = Math.min(255, (int) (((argb >>> 16) & 0xFF) * 0.45 + 210));
                        int g = Math.min(255, (int) (((argb >>> 8) & 0xFF) * 0.35 + 65));
                        int b = Math.min(255, (int) ((argb & 0xFF) * 0.35 + 65));
                        danado.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
                    }
                }
            }
            return danado;
        }

        Color capa;
        Color armadura;
        Color visor;
        Color arma;
        switch (arquetipo) {
            case "cazador":
                capa = new Color(30, 58, 138);
                armadura = new Color(71, 85, 105);
                visor = new Color(56, 189, 248);
                arma = new Color(226, 232, 240);
                break;
            case "arquero":
                capa = new Color(49, 46, 129);
                armadura = new Color(51, 65, 85);
                visor = new Color(167, 139, 250);
                arma = new Color(161, 98, 7);
                break;
            case "alabardero":
                capa = new Color(68, 64, 60);
                armadura = new Color(87, 83, 78);
                visor = new Color(248, 113, 113);
                arma = new Color(203, 213, 225);
                break;
            case "escudero":
                capa = new Color(55, 65, 81);
                armadura = new Color(75, 85, 99);
                visor = new Color(250, 204, 21);
                arma = new Color(156, 163, 175);
                break;
            case "vigia":
                capa = new Color(59, 7, 100);
                armadura = new Color(46, 16, 101);
                visor = new Color(52, 211, 153);
                arma = new Color(192, 132, 252);
                break;
            case "capitan":
                capa = new Color(153, 27, 27);
                armadura = new Color(51, 65, 85);
                visor = new Color(251, 191, 36);
                arma = new Color(245, 158, 11);
                break;
            default: // centinela
                capa = new Color(120, 53, 15);
                armadura = new Color(146, 64, 14);
                visor = new Color(251, 146, 60);
                arma = new Color(168, 162, 158);
                break;
        }

        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        int lunge = "atacando".equals(sufijo) ? 6 : 0;

        // Sombra en el suelo
        g.setColor(new Color(10, 14, 28, 140));
        g.fillOval(16 + lunge, 54, 30, 6);

        // Capa
        g.setColor(capa);
        g.fillRect(18 + lunge, 22, 12, 28);

        // Piernas
        g.setColor(armadura.darker());
        g.fillRect(22 + lunge, 44, 6, 12);
        g.fillRect(34 + lunge, 44, 6, 12);

        // Torso
        g.setColor(armadura);
        g.fillRect(22 + lunge, 24, 18, 20);
        g.setColor(Color.BLACK);
        g.drawRect(22 + lunge, 24, 18, 20);

        // Cabeza / Yelmo
        g.setColor(capa);
        g.fillRect(22 + lunge, 8, 18, 16);
        g.setColor(Color.BLACK);
        g.drawRect(22 + lunge, 8, 18, 16);

        // Visor brillante
        g.setColor(visor);
        g.fillRect(30 + lunge, 14, 8, 4);

        // Arma
        g.setColor(arma);
        if ("atacando".equals(sufijo)) {
            g.fillRect(40 + lunge, 26, 18, 4);
            g.setColor(visor);
            g.drawArc(36 + lunge, 14, 22, 26, -60, 120);
        } else {
            g.fillRect(40, 14, 4, 20);
        }

        g.dispose();

        if (!mirarDerecha) {
            BufferedImage volteado = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gv = volteado.createGraphics();
            gv.drawImage(img, 64, 0, -64, 64, null);
            gv.dispose();
            return volteado;
        }
        return img;
    }

    private static BufferedImage sintetizarLapida() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(10, 14, 28, 150));
        g.fillOval(12, 52, 40, 8);
        g.setColor(new Color(41, 37, 36));
        g.fillRect(14, 48, 36, 7);
        g.setColor(new Color(100, 116, 139));
        g.fillRoundRect(18, 16, 28, 34, 14, 14);
        g.setColor(new Color(15, 23, 42));
        g.drawRoundRect(18, 16, 28, 34, 14, 14);
        g.setColor(new Color(56, 189, 248));
        g.fillRect(30, 24, 4, 16);
        g.fillRect(25, 29, 14, 4);
        g.dispose();
        return img;
    }
}
