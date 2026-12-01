import java.util.List;
import java.util.Random;

/**
 * Habilidades especiales de los enemigos.
 * Cada arquetipo enemigo posee una tecnica propia con enfriamiento por turnos,
 * salvo dos casos especiales:
 *
 *  - PICADURA_VENENOSA: cada ataque tiene una PROBABILIDAD de envenenar al Cazador
 *    (Escorpion de Cristal Dorado).
 *  - GOLPE_CARGADO: ciclo de ataques de jefe. Golpes normales fuertes, luego una CARGA
 *    de varios turnos (el jefe no ataca, pero avisa) y finalmente un impacto enorme
 *    que el jugador puede ESQUIVAR con un minijuego de tiempo (Wethermon).
 */
public class HabilidadEnemiga {

    public enum Tipo {
        DISPARO_PERFORANTE,
        GRITO_GUERRA,
        BARRIDO_PESADO,
        GOLPE_ESCUDO,
        DRENAJE_SOMBRIO,
        BASTION_FERREO,
        PICADURA_VENENOSA,
        GOLPE_CARGADO
    }

    /** Que hizo el enemigo en su turno. */
    public enum Accion {
        ATAQUE,              // golpe normal o habilidad que hace dano
        CARGA,               // esta cargando: no hay dano este turno
        IMPACTO_ESQUIVABLE   // el golpe cargado: el jugador puede esquivarlo
    }

    private final Tipo tipo;
    private final String nombre;
    private final int frecuenciaTurnos;
    private int contadorTurnos;
    private Random azar = new Random();

    // ---- Veneno (PICADURA_VENENOSA) ----
    private double probabilidadVeneno = 0.0;
    private int danoVeneno = 0;
    private int turnosVeneno = 0;

    // ---- Golpe cargado (GOLPE_CARGADO) ----
    private int golpesNormalesPorCiclo = 2;
    private int turnosDeCarga = 2;
    private int danoCargado = 0;
    private int fase = 0;   // indice de la PROXIMA accion dentro del ciclo

    public HabilidadEnemiga(Tipo tipo, String nombre, int frecuenciaTurnos, int desfaseInicial) {
        this.tipo = tipo;
        this.nombre = nombre;
        this.frecuenciaTurnos = Math.max(2, frecuenciaTurnos);
        this.contadorTurnos = desfaseInicial;
    }

    /**
     * Cada ataque del portador tiene una probabilidad (0 a 1) de envenenar.
     * El veneno quita "danoVeneno" de vida al final de cada turno durante "turnosVeneno" turnos.
     */
    public static HabilidadEnemiga picaduraVenenosa(String nombre, double probabilidad,
                                                    int danoVeneno, int turnosVeneno) {
        HabilidadEnemiga h = new HabilidadEnemiga(Tipo.PICADURA_VENENOSA, nombre, 2, 0);
        h.probabilidadVeneno = Math.max(0.0, Math.min(1.0, probabilidad));
        h.danoVeneno = danoVeneno;
        h.turnosVeneno = turnosVeneno;
        return h;
    }

    /**
     * Ciclo de jefe: "golpesNormales" golpes fuertes (dano base del enemigo), luego
     * "turnosDeCarga" turnos cargando sin atacar, y por ultimo un impacto de "danoCargado".
     */
    public static HabilidadEnemiga golpeCargado(String nombre, int golpesNormales,
                                                int turnosDeCarga, int danoCargado) {
        HabilidadEnemiga h = new HabilidadEnemiga(Tipo.GOLPE_CARGADO, nombre, 2, 0);
        h.golpesNormalesPorCiclo = Math.max(1, golpesNormales);
        h.turnosDeCarga = Math.max(1, turnosDeCarga);
        h.danoCargado = danoCargado;
        return h;
    }

    /** Permite fijar el azar (pruebas reproducibles). */
    public void setAzar(Random azar) {
        this.azar = azar;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public double getProbabilidadVeneno() {
        return probabilidadVeneno;
    }

    public int getDanoVeneno() {
        return danoVeneno;
    }

    public int getTurnosVeneno() {
        return turnosVeneno;
    }

    public int getDanoCargado() {
        return danoCargado;
    }

    public int turnosParaActivar() {
        int restante = frecuenciaTurnos - contadorTurnos;
        return Math.max(0, restante);
    }

    // ------------------------------------------------------------------
    // Estado del golpe cargado (para mostrarlo en pantalla)
    // ------------------------------------------------------------------

    /** true mientras el jefe esta cargando (ya aviso, aun no golpea). */
    public boolean estaCargando() {
        return tipo == Tipo.GOLPE_CARGADO
                && fase > golpesNormalesPorCiclo
                && fase <= golpesNormalesPorCiclo + turnosDeCarga;
    }

    /** Turnos enemigos que faltan para el impacto (0 si no esta cargando). */
    public int turnosHastaImpacto() {
        if (!estaCargando()) {
            return 0;
        }
        return golpesNormalesPorCiclo + turnosDeCarga - fase + 1;
    }

    /** Texto corto para la tarjeta del enemigo. */
    public String descripcionBreve() {
        switch (tipo) {
            case PICADURA_VENENOSA:
                return nombre + " (" + Math.round(probabilidadVeneno * 100) + "% de envenenar)";
            case GOLPE_CARGADO:
                if (estaCargando()) {
                    return "⚡ CARGANDO " + nombre + " — impacto en " + turnosHastaImpacto()
                            + (turnosHastaImpacto() == 1 ? " turno" : " turnos");
                }
                return nombre + " (carga en " + (golpesNormalesPorCiclo - fase + 1) + "t)";
            default:
                int faltan = turnosParaActivar();
                return nombre + (faltan <= 1 ? " (¡Lista!)" : " (" + faltan + "t)");
        }
    }

    // ------------------------------------------------------------------
    // Turno del enemigo
    // ------------------------------------------------------------------

    /**
     * Ejecuta el turno de ataque individual del enemigo (habilidad o golpe normal)
     * y devuelve un resumen claro para mostrarlo paso a paso.
     */
    public ResultadoAccionEnemiga actuar(Enemigo portador, List<Enemigo> aliadosVivos) {
        if (tipo == Tipo.PICADURA_VENENOSA) {
            return actuarPicadura(portador);
        }
        if (tipo == Tipo.GOLPE_CARGADO) {
            return actuarGolpeCargado(portador);
        }

        contadorTurnos++;
        int danoBase = portador.getDanoEfectivo();

        if (contadorTurnos < frecuenciaTurnos) {
            return new ResultadoAccionEnemiga(
                    danoBase,
                    false,
                    portador.getNombre() + " te ataca con su arma",
                    null
            );
        }

        // Reinicia el ciclo y dispara la habilidad
        contadorTurnos = 0;

        switch (tipo) {
            case DISPARO_PERFORANTE: {
                int danoCritico = (int) Math.round(danoBase * 1.5);
                return new ResultadoAccionEnemiga(
                        danoCritico,
                        true,
                        portador.getNombre() + " dispara [" + nombre + "] (impacto crítico)",
                        nombre
                );
            }
            case GRITO_GUERRA: {
                for (Enemigo aliado : aliadosVivos) {
                    if (aliado != portador && aliado.estaVivo()) {
                        aliado.aplicarBonoDanoTemporal(2);
                    }
                }
                int danoGolpe = danoBase + 2;
                return new ResultadoAccionEnemiga(
                        danoGolpe,
                        true,
                        portador.getNombre() + " ruge [" + nombre + "] (+2 ATQ a aliados) y te golpea",
                        nombre
                );
            }
            case BARRIDO_PESADO: {
                int danoPesado = danoBase + 4;
                return new ResultadoAccionEnemiga(
                        danoPesado,
                        true,
                        portador.getNombre() + " descarga [" + nombre + "] con fuerza brutal",
                        nombre
                );
            }
            case GOLPE_ESCUDO: {
                int danoEscudo = danoBase + 3;
                return new ResultadoAccionEnemiga(
                        danoEscudo,
                        true,
                        portador.getNombre() + " embiste con [" + nombre + "]",
                        nombre
                );
            }
            case DRENAJE_SOMBRIO: {
                int danoDrenaje = danoBase + 2;
                int curado = portador.curar(8);
                return new ResultadoAccionEnemiga(
                        danoDrenaje,
                        true,
                        portador.getNombre() + " lanza [" + nombre + "] (absorbe +" + curado + " HP)",
                        nombre
                );
            }
            case BASTION_FERREO: {
                int curado = portador.curar(12);
                return new ResultadoAccionEnemiga(
                        danoBase,
                        true,
                        portador.getNombre() + " activa [" + nombre + "] (se cura +" + curado + " HP) y ataca",
                        nombre
                );
            }
            default:
                return new ResultadoAccionEnemiga(danoBase, false, portador.getNombre() + " te ataca", null);
        }
    }

    private ResultadoAccionEnemiga actuarPicadura(Enemigo portador) {
        int danoBase = portador.getDanoEfectivo();
        boolean envenena = azar.nextDouble() < probabilidadVeneno;
        if (envenena) {
            return new ResultadoAccionEnemiga(danoBase, true,
                    portador.getNombre() + " clava su aguijón [" + nombre + "] e inyecta veneno",
                    nombre, danoVeneno, turnosVeneno, Accion.ATAQUE, 0);
        }
        return new ResultadoAccionEnemiga(danoBase, false,
                portador.getNombre() + " te golpea con sus pinzas",
                null, 0, 0, Accion.ATAQUE, 0);
    }

    private ResultadoAccionEnemiga actuarGolpeCargado(Enemigo portador) {
        // Si el jugador lo dejo expuesto con una esquiva, la ventana termina cuando vuelve a actuar.
        portador.setExpuesto(false);

        int cicloTotal = golpesNormalesPorCiclo + turnosDeCarga + 1;
        int f = fase;
        fase = (fase + 1) % cicloTotal;

        if (f < golpesNormalesPorCiclo) {
            return new ResultadoAccionEnemiga(portador.getDanoEfectivo(), false,
                    portador.getNombre() + " descarga un tajo demoledor con su katana",
                    null, 0, 0, Accion.ATAQUE, 0);
        }

        if (f < golpesNormalesPorCiclo + turnosDeCarga) {
            int hastaImpacto = golpesNormalesPorCiclo + turnosDeCarga - f;
            String texto = (f == golpesNormalesPorCiclo)
                    ? portador.getNombre() + " alza su katana y la tumba empieza a brillar: ¡[" + nombre
                            + "] impactará en " + hastaImpacto + " turnos!"
                    : portador.getNombre() + " sigue cargando [" + nombre + "]: ¡impacto en "
                            + hastaImpacto + (hastaImpacto == 1 ? " turno!" : " turnos!");
            return new ResultadoAccionEnemiga(0, true, texto, nombre,
                    0, 0, Accion.CARGA, hastaImpacto);
        }

        return new ResultadoAccionEnemiga(danoCargado, true,
                portador.getNombre() + " libera [" + nombre + "]",
                nombre, 0, 0, Accion.IMPACTO_ESQUIVABLE, 0);
    }

    public static class ResultadoAccionEnemiga {
        public final int danoBruto;
        public final boolean usoHabilidad;
        public final String mensajeAccion;
        public final String nombreHabilidad;
        public final int venenoDano;
        public final int venenoTurnos;
        public final Accion accion;
        public final int turnosHastaImpacto;

        public ResultadoAccionEnemiga(int danoBruto, boolean usoHabilidad, String mensajeAccion, String nombreHabilidad) {
            this(danoBruto, usoHabilidad, mensajeAccion, nombreHabilidad, 0, 0, Accion.ATAQUE, 0);
        }

        public ResultadoAccionEnemiga(int danoBruto, boolean usoHabilidad, String mensajeAccion, String nombreHabilidad,
                                      int venenoDano, int venenoTurnos, Accion accion, int turnosHastaImpacto) {
            this.danoBruto = danoBruto;
            this.usoHabilidad = usoHabilidad;
            this.mensajeAccion = mensajeAccion;
            this.nombreHabilidad = nombreHabilidad;
            this.venenoDano = venenoDano;
            this.venenoTurnos = venenoTurnos;
            this.accion = accion;
            this.turnosHastaImpacto = turnosHastaImpacto;
        }
    }
}
