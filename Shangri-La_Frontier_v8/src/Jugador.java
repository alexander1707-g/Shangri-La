import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * El Cazador de Reliquias (el personaje del jugador).
 * Gestiona vida, dano, Eter (energia para habilidades), escudos temporales,
 * mejoras y su estado visual de animacion en combate.
 */
public class Jugador {

    private final String nombre;
    private int vidaMaxima;
    private int dano;
    private int vida;

    private int eterMaxima = 100;
    private int eter = 100;
    private int regeneracionEter = 15;
    private double reduccionDanoTurno = 0.0;
    private EstadoSprite estadoSprite = EstadoSprite.QUIETO;

    // ---- Veneno: dano directo al final de cada turno (ignora la reduccion de dano) ----
    private int venenoDano = 0;
    private int venenoTurnos = 0;

    private final List<Mejora> mejoras = new ArrayList<>();
    private final List<Habilidad> habilidades = new ArrayList<>();

    public Jugador(String nombre, int vidaMaxima, int dano) {
        this.nombre = nombre;
        this.vidaMaxima = vidaMaxima;
        this.vida = vidaMaxima;
        this.dano = dano;

        habilidades.add(Habilidad.tajoVorpal());
        habilidades.add(Habilidad.torbellinoEter());
        habilidades.add(Habilidad.posturaVigor());
    }

    public String getNombre() {
        return nombre;
    }

    public int getVida() {
        return vida;
    }

    public int getVidaMaxima() {
        return vidaMaxima;
    }

    public int getDano() {
        return dano;
    }

    public int getEter() {
        return eter;
    }

    public int getEterMaxima() {
        return eterMaxima;
    }

    public double getReduccionDanoTurno() {
        return reduccionDanoTurno;
    }

    public boolean estaVivo() {
        return vida > 0;
    }

    public EstadoSprite getEstadoSprite() {
        if (!estaVivo()) {
            return EstadoSprite.MUERTO;
        }
        return estadoSprite;
    }

    public void setEstadoSprite(EstadoSprite nuevoEstado) {
        if (!estaVivo()) {
            this.estadoSprite = EstadoSprite.MUERTO;
            return;
        }
        this.estadoSprite = (nuevoEstado != null) ? nuevoEstado : EstadoSprite.QUIETO;
    }

    public int recibirDano(int cantidad) {
        int finalDano = cantidad;
        if (reduccionDanoTurno > 0.0) {
            finalDano = (int) Math.max(1, Math.round(cantidad * (1.0 - reduccionDanoTurno)));
        }
        vida = Math.max(0, vida - finalDano);
        if (vida == 0) {
            estadoSprite = EstadoSprite.MUERTO;
        }
        return finalDano;
    }

    // ------------------------------------------------------------------
    // Veneno
    // ------------------------------------------------------------------

    /** Envenena al Cazador. Si ya lo estaba, se renueva la duracion (no se acumula el dano). */
    public void aplicarVeneno(int danoPorTurno, int turnos) {
        if (danoPorTurno <= 0 || turnos <= 0 || !estaVivo()) {
            return;
        }
        if (tiene(Mejora.ANTIDOTO_DORADO)) {
            danoPorTurno = Math.max(1, (danoPorTurno + 1) / 2);
            turnos = Math.max(1, turnos - 1);
        }
        venenoDano = Math.max(venenoDano, danoPorTurno);
        venenoTurnos = Math.max(venenoTurnos, turnos);
    }

    public boolean estaEnvenenado() {
        return venenoTurnos > 0;
    }

    public int getVenenoDano() {
        return venenoDano;
    }

    public int getVenenoTurnos() {
        return venenoTurnos;
    }

    /** Aplica el dano del veneno de este turno y devuelve cuanto quito (0 si no hay veneno). */
    /** Pierde vida sin reducciones ni muerte (entre combates; deja al menos 1 HP). */
    public int recibirDanoDirecto(int cantidad) {
        int quitado = Math.max(0, Math.min(vida - 1, cantidad));
        vida -= quitado;
        return quitado;
    }

    public int procesarVeneno() {
        if (venenoTurnos <= 0) {
            return 0;
        }
        int quitado = Math.min(vida, venenoDano);
        vida -= quitado;
        venenoTurnos--;
        if (venenoTurnos == 0) {
            venenoDano = 0;
        }
        if (vida == 0) {
            estadoSprite = EstadoSprite.MUERTO;
        }
        return quitado;
    }

    /** Elimina el veneno. Devuelve true si estaba envenenado. */
    public boolean curarVeneno() {
        boolean estaba = estaEnvenenado();
        venenoDano = 0;
        venenoTurnos = 0;
        return estaba;
    }

    /** Multiplicador del ancho de la zona de esquiva (Farol del Guardian la ensancha). */
    public double getFactorZonaEsquiva() {
        return tiene(Mejora.FAROL_DEL_GUARDIAN) ? 1.5 : 1.0;
    }

    public int curar(int cantidad) {
        int antes = vida;
        vida = Math.min(vidaMaxima, vida + cantidad);
        if (vida > 0 && estadoSprite == EstadoSprite.MUERTO) {
            estadoSprite = EstadoSprite.QUIETO;
        }
        return vida - antes;
    }

    public void consumirEter(int cantidad) {
        eter = Math.max(0, eter - cantidad);
    }

    public int recuperarEter(int cantidad) {
        int antes = eter;
        eter = Math.min(eterMaxima, eter + cantidad);
        return eter - antes;
    }

    public void activarReduccionDano(double porcentaje) {
        this.reduccionDanoTurno = Math.min(0.85, Math.max(0.0, porcentaje));
    }

    /** Llamado al finalizar cada turno completo de combate. */
    public void avanzarTurno() {
        reduccionDanoTurno = 0.0;
        recuperarEter(regeneracionEter);
        for (Habilidad h : habilidades) {
            h.reducirEnfriamiento();
        }
        if (estaVivo()) {
            estadoSprite = EstadoSprite.QUIETO;
        }
    }

    public void prepararParaCombate() {
        reduccionDanoTurno = 0.0;
        curarVeneno();
        eter = eterMaxima;
        estadoSprite = estaVivo() ? EstadoSprite.QUIETO : EstadoSprite.MUERTO;
        for (Habilidad h : habilidades) {
            h.reiniciarEnfriamiento();
        }
    }

    public List<Habilidad> getHabilidades() {
        return Collections.unmodifiableList(habilidades);
    }

    public void agregarMejora(Mejora mejora) {
        mejoras.add(mejora);
        switch (mejora) {
            case FILO_REFORZADO:
                dano += 6;
                break;
            case VENDAS_Y_ELIXIR:
                vidaMaxima += 60;
                curar(90);
                break;
            case CHISPA_ALQUIMICA:
                eterMaxima += 25;
                regeneracionEter += 5;
                eter = eterMaxima;
                break;
            case AGUIJON_DORADO:
                dano += 5;
                break;
            case CAPARAZON_DORADO:
                vidaMaxima += 50;
                curar(80);
                break;
            case SAL_DE_MAREA:
                dano += 7;
                break;
            case PERLA_DE_ALIENTO:
                eterMaxima += 35;
                regeneracionEter += 8;
                eter = eterMaxima;
                break;
            // ANTIDOTO_DORADO y FAROL_DEL_GUARDIAN actuan al consultarse (veneno / esquiva).
            default:
                break;
        }
    }

    public boolean tiene(Mejora mejora) {
        return mejoras.contains(mejora);
    }

    public List<Mejora> getMejoras() {
        return Collections.unmodifiableList(mejoras);
    }
}
