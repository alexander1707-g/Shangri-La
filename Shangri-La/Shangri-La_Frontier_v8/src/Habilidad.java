import java.util.List;

/**
 * Habilidades activas del Cazador de Reliquias en combate.
 * Consumen Eter (energia) y tienen enfriamiento (cooldown) por turnos.
 */
public class Habilidad {

    public enum Tipo {
        TAJO_VORPAL,
        TORBELLINO_ETER,
        POSTURA_VIGOR
    }

    private final Tipo tipo;
    private final String nombre;
    private final String descripcion;
    private final int costoEter;
    private final int enfriamientoMaximo;
    private int enfriamientoRestante = 0;

    public Habilidad(Tipo tipo, String nombre, String descripcion, int costoEter, int enfriamientoMaximo) {
        this.tipo = tipo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.costoEter = costoEter;
        this.enfriamientoMaximo = enfriamientoMaximo;
    }

    public static Habilidad tajoVorpal() {
        return new Habilidad(
                Tipo.TAJO_VORPAL,
                "Tajo Vorpal",
                "Golpe crítico concentrado (1.85x daño). Inflige +12 de daño extra si el objetivo es la raíz (★) o tiene menos del 40% de vida.",
                30,
                2
        );
    }

    public static Habilidad torbellinoEter() {
        return new Habilidad(
                Tipo.TORBELLINO_ETER,
                "Torbellino de Éter",
                "Onda cortante que golpea hasta a 3 enemigos a la vez (22 de daño a cada uno), y apunta a los 3 enemigos más amenazantes (extraer el máximo del montículo 3 veces).",
                45,
                3
        );
    }

    public static Habilidad posturaVigor() {
        return new Habilidad(
                Tipo.POSTURA_VIGOR,
                "Guardia de Éter",
                "Recupera 55 de vida al instante, purga el veneno y activa un escudo que reduce en 60% el daño enemigo durante este turno.",
                35,
                3
        );
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getCostoEter() {
        return costoEter;
    }

    public int getEnfriamientoMaximo() {
        return enfriamientoMaximo;
    }

    public int getEnfriamientoRestante() {
        return enfriamientoRestante;
    }

    public boolean estaDisponible(int eterActual) {
        return enfriamientoRestante == 0 && eterActual >= costoEter;
    }

    public void reducirEnfriamiento() {
        if (enfriamientoRestante > 0) {
            enfriamientoRestante--;
        }
    }

    public void reiniciarEnfriamiento() {
        enfriamientoRestante = 0;
    }

    /**
     * Ejecuta la habilidad del jugador y devuelve el texto descriptivo para el registro y banner de combate.
     */
    public String ejecutar(Jugador jugador, Enemigo objetivoPrincipal, List<Enemigo> enemigosOrdenados, boolean esObjetivoPrioritario) {
        jugador.consumirEter(costoEter);
        enfriamientoRestante = enfriamientoMaximo;

        switch (tipo) {
            case TAJO_VORPAL: {
                if (objetivoPrincipal == null || !objetivoPrincipal.estaVivo()) {
                    return "No hay un objetivo válido para Tajo Vorpal.";
                }
                int danoBase = (int) Math.round(jugador.getDano() * 1.85);
                boolean ejecucion = esObjetivoPrioritario
                        || objetivoPrincipal.getVida() <= (objetivoPrincipal.getVidaMaxima() * 0.40);
                int bono = ejecucion ? 12 : 0;
                int total = danoBase + bono;
                int real = objetivoPrincipal.recibirDano(total);
                return "Tajo Vorpal sobre " + objetivoPrincipal.getNombre()
                        + ": -" + real + " HP"
                        + (ejecucion ? " (¡Ejecución Vorpal!)" : "")
                        + " — Vida restante: " + objetivoPrincipal.getVida() + "/" + objetivoPrincipal.getVidaMaxima();
            }
            case TORBELLINO_ETER: {
                int objetivosAfectados = Math.min(3, enemigosOrdenados.size());
                int danoArea = Math.max(18, jugador.getDano() - 2);
                StringBuilder sb = new StringBuilder("Torbellino de Éter golpea a ");
                for (int i = 0; i < objetivosAfectados; i++) {
                    Enemigo e = enemigosOrdenados.get(i);
                    int real = e.recibirDano(danoArea);
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(e.getNombre()).append(" (-").append(real).append(" HP)");
                }
                return sb.toString();
            }
            case POSTURA_VIGOR: {
                int curado = jugador.curar(55);
                jugador.activarReduccionDano(0.60);
                boolean purgado = jugador.curarVeneno();
                return "Guardia de Éter activa: +" + curado
                        + " HP recuperados" + (purgado ? ", veneno purgado" : "")
                        + " y escudo del 60% contra ataques enemigos este turno.";
            }
            default:
                return "";
        }
    }
}
