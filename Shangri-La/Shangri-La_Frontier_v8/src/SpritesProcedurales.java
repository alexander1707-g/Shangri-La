import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Sprites pixel-art 64x64 dibujados por codigo para los enemigos de los niveles 3 a 5:
 * el Escorpion de Cristal Dorado, los pescados humanoides podridos y Wethermon.
 * Todos miran hacia la izquierda (hacia el Cazador). Estados: "quieto" y "atacando".
 * Si colocas un PNG con el mismo nombre en sprites/ (ej. escorpion_quieto.png), tiene prioridad.
 */
public final class SpritesProcedurales {

    private SpritesProcedurales() {
    }

    private static final Color CONTORNO = new Color(12, 10, 18);

    // ------------------------------------------------------------------
    // Escorpion de Cristal Dorado
    // ------------------------------------------------------------------
    public static BufferedImage escorpion(boolean atacando) {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        int d = atacando ? -5 : 0;                 // el cuerpo se lanza hacia adelante
        Color oro = new Color(234, 179, 8), oroClaro = new Color(253, 224, 71), oroOscuro = new Color(161, 98, 7);

        g.setColor(new Color(10, 14, 28, 140));
        g.fillOval(10 + d, 54, 46, 6);

        // Patas
        g.setColor(oroOscuro);
        for (int i = 0; i < 4; i++) {
            int px = 22 + i * 8 + d;
            g.fillRect(px, 46, 3, 8);
            g.fillRect(px - 3, 52, 4, 3);
        }

        // Cola curvada sobre la espalda
        g.setColor(oroOscuro);
        g.fillRect(44 + d, 34, 10, 10);
        g.fillRect(50 + d, 22, 9, 14);
        g.fillRect(46 + d, 12, 10, 12);
        g.setColor(oro);
        g.fillRect(45 + d, 35, 8, 8);
        g.fillRect(51 + d, 23, 7, 12);
        g.fillRect(47 + d, 13, 8, 10);
        // Aguijon
        g.setColor(new Color(244, 63, 94));
        g.fillPolygon(new int[]{44 + d, 40 + d, 48 + d}, new int[]{14, 24, 22}, 3);
        g.setColor(Color.WHITE);
        g.fillRect(42 + d, 18, 2, 2);

        // Cuerpo (caparazon de cristal)
        g.setColor(oroOscuro);
        g.fillOval(18 + d, 32, 34, 20);
        g.setColor(oro);
        g.fillOval(20 + d, 33, 30, 16);
        g.setColor(oroClaro);
        g.fillRect(26 + d, 36, 6, 3);
        g.fillRect(36 + d, 38, 5, 3);
        g.setColor(CONTORNO);
        g.drawOval(18 + d, 32, 34, 20);

        // Pinzas
        g.setColor(oroOscuro);
        g.fillRect(8 + d, 30, 12, 6);
        g.fillRect(4 + d, 22, 8, 10);
        g.fillRect(4 + d, 38, 8, 10);
        g.setColor(oro);
        g.fillRect(5 + d, 23, 6, 8);
        g.fillRect(5 + d, 39, 6, 8);
        g.setColor(CONTORNO);
        g.drawRect(4 + d, 22, 8, 10);
        g.drawRect(4 + d, 38, 8, 10);

        // Ojos
        g.setColor(new Color(239, 68, 68));
        g.fillRect(18 + d, 38, 3, 3);
        g.fillRect(18 + d, 44, 3, 3);
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------------
    // Pescados humanoides podridos (varias variantes por color/accesorio)
    // ------------------------------------------------------------------
    public static BufferedImage pezHumanoide(String variante, boolean atacando) {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        int d = atacando ? -6 : 0;

        Color piel, pielOscura, aleta, ojo;
        switch (variante) {
            case "bagre":
                piel = new Color(100, 108, 90); pielOscura = new Color(60, 66, 54); aleta = new Color(130, 120, 80); ojo = new Color(250, 250, 160);
                break;
            case "anguila":
                piel = new Color(70, 120, 130); pielOscura = new Color(36, 70, 84); aleta = new Color(56, 189, 248); ojo = new Color(125, 249, 255);
                break;
            case "rape":
                piel = new Color(88, 70, 110); pielOscura = new Color(52, 40, 72); aleta = new Color(167, 139, 250); ojo = new Color(253, 224, 71);
                break;
            case "capitan":
                piel = new Color(120, 98, 70); pielOscura = new Color(76, 58, 40); aleta = new Color(185, 28, 28); ojo = new Color(248, 113, 113);
                break;
            default: // pescador
                piel = new Color(96, 130, 96); pielOscura = new Color(56, 84, 58); aleta = new Color(170, 140, 70); ojo = new Color(220, 245, 120);
                break;
        }
        Color ropa = new Color(51, 56, 66);

        g.setColor(new Color(10, 14, 28, 140));
        g.fillOval(16 + d, 54, 32, 6);

        // Piernas
        g.setColor(pielOscura);
        g.fillRect(24 + d, 44, 6, 11);
        g.fillRect(34 + d, 44, 6, 11);
        g.fillRect(21 + d, 53, 9, 3);       // pies palmeados
        g.fillRect(31 + d, 53, 9, 3);

        // Aleta dorsal / cola a la espalda
        g.setColor(aleta);
        g.fillPolygon(new int[]{40 + d, 54 + d, 42 + d}, new int[]{26, 40, 44}, 3);

        // Torso con jirones de ropa
        g.setColor(piel);
        g.fillRect(22 + d, 26, 20, 20);
        g.setColor(ropa);
        g.fillRect(22 + d, 32, 20, 10);
        g.fillRect(24 + d, 42, 4, 5);
        g.fillRect(34 + d, 42, 5, 4);
        g.setColor(CONTORNO);
        g.drawRect(22 + d, 26, 20, 20);
        // Manchas de putrefaccion
        g.setColor(new Color(150, 190, 80, 190));
        g.fillRect(26 + d, 28, 3, 3);
        g.fillRect(36 + d, 36, 3, 3);
        g.setColor(new Color(180, 60, 60, 190));
        g.fillRect(32 + d, 28, 2, 4);

        // Brazos
        g.setColor(piel);
        g.fillRect(14 + d, 28, 8, 5);
        g.fillRect(42 + d, 30, 6, 5);

        // Cabeza de pez
        g.setColor(piel);
        g.fillOval(14 + d, 8, 28, 20);
        g.setColor(pielOscura);
        g.fillArc(14 + d, 8, 28, 20, 200, 140);
        g.setColor(CONTORNO);
        g.drawOval(14 + d, 8, 28, 20);
        // Aleta de la cabeza
        g.setColor(aleta);
        g.fillPolygon(new int[]{26 + d, 30 + d, 34 + d, 38 + d}, new int[]{9, 1, 6, 10}, 4);
        // Ojo saltón y agallas
        g.setColor(ojo);
        g.fillOval(17 + d, 12, 9, 9);
        g.setColor(CONTORNO);
        g.fillRect(20 + d, 15, 3, 3);
        g.setColor(pielOscura);
        g.drawLine(33 + d, 16, 33 + d, 22);
        g.drawLine(36 + d, 16, 36 + d, 22);
        // Boca con dientes
        g.setColor(CONTORNO);
        g.fillRect(14 + d, 23, 11, 3);
        g.setColor(new Color(230, 230, 210));
        g.fillRect(15 + d, 23, 2, 2);
        g.fillRect(19 + d, 23, 2, 2);
        g.fillRect(23 + d, 23, 2, 2);

        // Accesorios segun variante
        switch (variante) {
            case "pescador": {   // arpon
                g.setColor(new Color(120, 90, 50));
                g.fillRect(8 + d, 14, 3, 40);
                g.setColor(new Color(203, 213, 225));
                g.fillPolygon(new int[]{6 + d, 9 + d, 12 + d}, new int[]{16, 4, 16}, 3);
                break;
            }
            case "bagre": {      // bigotes
                g.setColor(CONTORNO);
                g.drawLine(14 + d, 22, 6 + d, 26);
                g.drawLine(14 + d, 20, 6 + d, 18);
                break;
            }
            case "anguila": {    // chispas
                g.setColor(new Color(125, 249, 255));
                g.drawLine(44 + d, 24, 50 + d, 20);
                g.drawLine(50 + d, 20, 47 + d, 28);
                g.drawLine(47 + d, 28, 54 + d, 24);
                break;
            }
            case "rape": {       // farol sobre la cabeza
                g.setColor(CONTORNO);
                g.drawLine(26 + d, 8, 20 + d, 2);
                g.setColor(new Color(253, 224, 71));
                g.fillOval(16 + d, 0, 7, 7);
                break;
            }
            case "capitan": {    // sombrero y espada
                g.setColor(new Color(30, 30, 40));
                g.fillRect(18 + d, 4, 24, 5);
                g.fillRect(22 + d, 0, 16, 5);
                g.setColor(new Color(203, 213, 225));
                g.fillRect(6 + d, 30, 14, 3);
                g.setColor(new Color(245, 158, 11));
                g.fillRect(18 + d, 28, 3, 7);
                break;
            }
            default:
                break;
        }
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------------
    // Wethermon, el Guardian de la Tumba
    // ------------------------------------------------------------------
    public static BufferedImage wethermon(boolean atacando) {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        int d = atacando ? -6 : 0;
        Color piedra = new Color(71, 63, 88), piedraClara = new Color(110, 98, 135), piedraOscura = new Color(38, 32, 52);
        Color runa = new Color(192, 132, 252);

        g.setColor(new Color(10, 14, 28, 150));
        g.fillOval(8 + d, 55, 48, 6);

        // Capa harapienta
        g.setColor(new Color(36, 26, 56));
        g.fillPolygon(new int[]{40 + d, 56 + d, 50 + d, 36 + d}, new int[]{20, 56, 58, 50}, 4);

        // Piernas
        g.setColor(piedraOscura);
        g.fillRect(20 + d, 44, 10, 12);
        g.fillRect(34 + d, 44, 10, 12);
        g.setColor(piedra);
        g.fillRect(19 + d, 54, 12, 4);
        g.fillRect(33 + d, 54, 12, 4);

        // Torso de piedra con runas
        g.setColor(piedra);
        g.fillRect(16 + d, 20, 32, 26);
        g.setColor(piedraClara);
        g.fillRect(16 + d, 20, 32, 5);
        g.setColor(CONTORNO);
        g.drawRect(16 + d, 20, 32, 26);
        g.setColor(runa);
        g.fillRect(30 + d, 28, 4, 12);
        g.fillRect(26 + d, 32, 12, 3);

        // Hombreras
        g.setColor(piedraClara);
        g.fillRect(10 + d, 16, 12, 10);
        g.fillRect(42 + d, 16, 12, 10);
        g.setColor(CONTORNO);
        g.drawRect(10 + d, 16, 12, 10);
        g.drawRect(42 + d, 16, 12, 10);

        // Capucha / yelmo
        g.setColor(piedraOscura);
        g.fillRect(20 + d, 2, 24, 20);
        g.setColor(piedra);
        g.fillRect(22 + d, 4, 20, 6);
        g.setColor(CONTORNO);
        g.drawRect(20 + d, 2, 24, 20);
        // Ojos brillantes
        g.setColor(runa);
        g.fillRect(24 + d, 12, 6, 3);
        g.fillRect(34 + d, 12, 6, 3);
        g.setColor(Color.WHITE);
        g.fillRect(25 + d, 12, 2, 2);
        g.fillRect(35 + d, 12, 2, 2);
        // Cuernos
        g.setColor(piedraClara);
        g.fillPolygon(new int[]{20 + d, 14 + d, 22 + d}, new int[]{6, -1, 10}, 3);
        g.fillPolygon(new int[]{44 + d, 50 + d, 42 + d}, new int[]{6, -1, 10}, 3);

        // Gran maza
        g.setColor(new Color(120, 90, 50));
        if (atacando) {
            g.fillRect(2 + d, 24, 20, 4);
            g.setColor(piedraClara);
            g.fillRect(-4 + d + 4, 16, 14, 20);
            g.setColor(runa);
            g.drawRect(-2 + d + 4, 20, 8, 12);
        } else {
            g.fillRect(6 + d, 16, 4, 38);
            g.setColor(piedraClara);
            g.fillRect(0 + d, 6, 16, 14);
            g.setColor(CONTORNO);
            g.drawRect(0 + d, 6, 16, 14);
            g.setColor(runa);
            g.fillRect(6 + d, 10, 4, 6);
        }
        g.dispose();
        return img;
    }

    /** Imagen "recibiendo dano": la base desplazada y teñida de rojo. */
    public static BufferedImage danado(BufferedImage base) {
        BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int sx = Math.min(63, Math.max(0, x + 4));
                int argb = base.getRGB(sx, y);
                int a = (argb >>> 24) & 0xFF;
                if (a > 0) {
                    int r = Math.min(255, (int) (((argb >>> 16) & 0xFF) * 0.45 + 210));
                    int gr = Math.min(255, (int) (((argb >>> 8) & 0xFF) * 0.35 + 65));
                    int b = Math.min(255, (int) ((argb & 0xFF) * 0.35 + 65));
                    out.setRGB(x, y, (a << 24) | (r << 16) | (gr << 8) | b);
                }
            }
        }
        return out;
    }
}
