import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Un enemigo del castillo.
 *
 * La PRIORIDAD de amenaza es el valor que usa el monticulo (heap) para
 * decidir a quien conviene atacar primero:
 *
 *   prioridad = danoEfectivo * PESO_DANO + max(0, VIDA_REFERENCIA - vida) * PESO_VIDA
 */
public class Enemigo {

    public static final int PESO_DANO = 8;
    public static final int PESO_VIDA = 1;
    public static final int VIDA_REFERENCIA = 100;

    private final String nombre;
    private final int vidaMaxima;
    private final int dano;
    private int vida;
    private int bonoDanoTemporal = 0;
    private final HabilidadEnemiga habilidad;
    private EstadoSprite estadoSprite = EstadoSprite.QUIETO;

    // ---- Jefes e invocaciones ----
    private boolean jefe = false;
    private double umbralInvocacion = 0.0;
    private Enemigo[] aliadosPorInvocar = new Enemigo[0];
    private boolean invocacionRealizada = false;

    /** Tras una esquiva exitosa el enemigo queda expuesto: recibe +50% de dano hasta que vuelva a actuar. */
    private boolean expuesto = false;

    public Enemigo(String nombre, int vidaMaxima, int dano, HabilidadEnemiga habilidad) {
        this.nombre = nombre;
        this.vidaMaxima = vidaMaxima;
        this.vida = vidaMaxima;
        this.dano = dano;
        this.habilidad = habilidad;
    }

    public Enemigo(String nombre, int vidaMaxima, int dano) {
        this(nombre, vidaMaxima, dano, null);
    }

    // ------------------------------------------------------------------
    // Jefe e invocacion
    // ------------------------------------------------------------------

    /** Marca al enemigo como jefe (se dibuja mas grande en la arena). */
    public Enemigo comoJefe() {
        this.jefe = true;
        return this;
    }

    public boolean esJefe() {
        return jefe;
    }

    /**
     * Programa una invocacion UNICA: cuando la vida de este enemigo baje al
     * umbral indicado (por ejemplo 0.5 = la mitad), aparecen los aliados dados.
     * Cada aliado entra al monticulo con Monticulo.insertar().
     */
    public Enemigo conInvocacionAlLlegarA(double fraccionDeVida, Enemigo... aliados) {
        this.umbralInvocacion = fraccionDeVida;
        this.aliadosPorInvocar = aliados;
        this.invocacionRealizada = false;
        return this;
    }

    /** true si aun le queda una invocacion por hacer (aunque todavia no se active). */
    public boolean tieneInvocacionPendiente() {
        return aliadosPorInvocar.length > 0 && !invocacionRealizada;
    }

    /** Cuantos aliados traera todavia (0 si ya invoco o no invoca). */
    public int cantidadAliadosPorInvocar() {
        return tieneInvocacionPendiente() ? aliadosPorInvocar.length : 0;
    }

    /** Vida a la que se activa la invocacion (para mostrarla en pantalla). */
    public int getVidaDeInvocacion() {
        return (int) Math.floor(vidaMaxima * umbralInvocacion);
    }

    /** true si esta vivo, tiene invocacion pendiente y ya cayo al umbral de vida. */
    public boolean debeInvocar() {
        return estaVivo() && tieneInvocacionPendiente()
                && vida <= vidaMaxima * umbralInvocacion;
    }

    /** Ejecuta la invocacion (una sola vez) y devuelve los aliados que aparecen. */
    public List<Enemigo> invocar() {
        if (!tieneInvocacionPendiente()) {
            return new ArrayList<>();
        }
        invocacionRealizada = true;
        return new ArrayList<>(Arrays.asList(aliadosPorInvocar));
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

    public int getDanoEfectivo() {
        return dano + bonoDanoTemporal;
    }

    public int getBonoDanoTemporal() {
        return bonoDanoTemporal;
    }

    public void aplicarBonoDanoTemporal(int bono) {
        this.bonoDanoTemporal += bono;
    }

    public void limpiarBonosTemporales() {
        this.bonoDanoTemporal = 0;
    }

    public HabilidadEnemiga getHabilidad() {
        return habilidad;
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

    /** Aplica dano y devuelve el dano REAL recibido (con el bono de exposicion si lo hay). */
    public int recibirDano(int cantidad) {
        int real = expuesto ? (int) Math.round(cantidad * 1.5) : cantidad;
        int antes = vida;
        vida = Math.max(0, vida - real);
        if (vida == 0) {
            estadoSprite = EstadoSprite.MUERTO;
        }
        return antes - vida;
    }

    public boolean isExpuesto() {
        return expuesto;
    }

    public void setExpuesto(boolean expuesto) {
        this.expuesto = expuesto;
    }

    public int curar(int cantidad) {
        int antes = vida;
        vida = Math.min(vidaMaxima, vida + cantidad);
        if (vida > 0 && estadoSprite == EstadoSprite.MUERTO) {
            estadoSprite = EstadoSprite.QUIETO;
        }
        return vida - antes;
    }

    public int getPrioridad() {
        int factorVida = Math.max(0, VIDA_REFERENCIA - vida);
        return getDanoEfectivo() * PESO_DANO + factorVida * PESO_VIDA;
    }

    @Override
    public String toString() {
        return nombre + " (vida " + vida + "/" + vidaMaxima + ", dano " + getDanoEfectivo()
                + ", prioridad " + getPrioridad() + ")";
    }
}
