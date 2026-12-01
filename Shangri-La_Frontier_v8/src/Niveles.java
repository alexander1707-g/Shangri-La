import java.util.ArrayList;
import java.util.List;

/**
 * Definicion balanceada de los enemigos de cada nivel.
 * Cada enemigo posee vida, dano base y una habilidad activa propia.
 */
public final class Niveles {

    private Niveles() {
    }

    /** Nivel 1: cinco Conejos Vorpal y un Conejo Vorpal de Elite en los patios del castillo. */
    public static List<Enemigo> nivel1() {
        List<Enemigo> lista = new ArrayList<>();
        lista.add(new Enemigo("Conejo Vorpal", 46, 5,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.GOLPE_ESCUDO, "Golpe de Escudo", 3, 1)));
        lista.add(new Enemigo("Conejo Vorpal", 34, 8,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.DISPARO_PERFORANTE, "Disparo Perforante", 2, 0)));
        lista.add(new Enemigo("Conejo Vorpal", 58, 6,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.BARRIDO_PESADO, "Barrido Pesado", 3, 0)));
        lista.add(new Enemigo("Conejo Vorpal", 75, 3,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.BASTION_FERREO, "Bastión Férreo", 3, 1)));
        lista.add(new Enemigo("Conejo Vorpal", 30, 4,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.DRENAJE_SOMBRIO, "Drenaje Sombrío", 2, 1)));
        lista.add(new Enemigo("Conejo Vorpal de Élite", 52, 9,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.GRITO_GUERRA, "Grito de Guerra", 3, 1)));
        return lista;
    }

    /**
     * Nivel 2: los talleres de relojeria. UN solo enemigo, la Abeja Reina Imperial,
     * que al llegar a la mitad de su vida invoca a dos Abejas Imperiales (el heap crece
     * en pleno combate).
     */
    public static List<Enemigo> nivel2() {
        Enemigo aliado1 = new Enemigo("Abeja Imperial", 70, 9,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.GOLPE_ESCUDO, "Golpe de Escudo", 3, 1));
        Enemigo aliado2 = new Enemigo("Abeja Imperial", 46, 12,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.DISPARO_PERFORANTE, "Disparo Perforante", 2, 0));

        Enemigo custodio = new Enemigo("Abeja Reina Imperial", VIDA_CUSTODIO, DANO_CUSTODIO,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.BASTION_FERREO, "Bastión Férreo", 3, 1))
                .comoJefe()
                .conInvocacionAlLlegarA(0.5, aliado1, aliado2);

        List<Enemigo> lista = new ArrayList<>();
        lista.add(custodio);
        return lista;
    }

    /**
     * Nivel 3: el Jardin de Cristal. UN solo enemigo, el Escorpion Gigante Dorado de Cristal:
     * dano moderado, pero cada ataque tiene probabilidad de envenenar.
     */
    public static List<Enemigo> nivel3() {
        List<Enemigo> lista = new ArrayList<>();
        lista.add(new Enemigo("Escorpión Gigante Dorado de Cristal", VIDA_ESCORPION, DANO_ESCORPION,
                HabilidadEnemiga.picaduraVenenosa("Aguijón Dorado", PROB_VENENO, DANO_VENENO, TURNOS_VENENO))
                .comoJefe());
        return lista;
    }

    /** Nivel 4: los muelles hundidos. Cinco muertos vivientes: pescados humanoides podridos. */
    public static List<Enemigo> nivel4() {
        List<Enemigo> lista = new ArrayList<>();
        lista.add(new Enemigo("Pescador Podrido", 80, 12,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.BARRIDO_PESADO, "Arponazo Oxidado", 3, 0)));
        lista.add(new Enemigo("Bagre Cadavérico", 105, 8,
                HabilidadEnemiga.picaduraVenenosa("Espina Putrefacta", 0.40, 5, 3)));
        lista.add(new Enemigo("Anguila Espectral", 52, 15,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.DISPARO_PERFORANTE, "Latigazo Eléctrico", 2, 0)));
        lista.add(new Enemigo("Rape Abisal Muerto", 62, 10,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.DRENAJE_SOMBRIO, "Luz Hipnótica", 2, 1)));
        lista.add(new Enemigo("Capitán Escamoso", 84, 13,
                new HabilidadEnemiga(HabilidadEnemiga.Tipo.GRITO_GUERRA, "Graznido de Marea", 3, 1)));
        return lista;
    }

    /**
     * Nivel 5: la tumba. Wethermon, el guardian de la tumba. Golpes normales fuertes y un
     * golpe cargado de varios turnos que se puede esquivar con el minijuego.
     */
    public static List<Enemigo> nivel5() {
        return nivel5(1.0, 1.0);
    }

    /**
     * Wethermon con el resultado del minijuego de la puerta aplicado:
     * factorVida < 1 lo debilita (exito) y factorDano > 1 lo enfurece (fracaso).
     */
    public static List<Enemigo> nivel5(double factorVida, double factorDano) {
        List<Enemigo> lista = new ArrayList<>();
        lista.add(new Enemigo("Wethermon, el Guardián de la Tumba",
                (int) Math.round(VIDA_WETHERMON * factorVida),
                (int) Math.round(DANO_WETHERMON * factorDano),
                HabilidadEnemiga.golpeCargado("Juicio de la Tumba", GOLPES_NORMALES_WETHERMON,
                        TURNOS_CARGA_WETHERMON, (int) Math.round(DANO_CARGADO_WETHERMON * factorDano)))
                .comoJefe());
        return lista;
    }

    /** Wethermon segun el resultado del minijuego de la puerta de la tumba. */
    public static List<Enemigo> nivel5(MinijuegosHeap.Resultado puerta) {
        switch (puerta) {
            case PERFECTO:
                return nivel5(0.75, 1.0);
            case BIEN:
                return nivel5(0.90, 1.0);
            default:
                return nivel5(1.10, 1.15);
        }
    }

    // Valores de los jefes (aqui se ajusta la dificultad)
    static final int VIDA_CUSTODIO = 240;
    static final int DANO_CUSTODIO = 15;
    static final int VIDA_ESCORPION = 330;
    static final int DANO_ESCORPION = 18;
    static final double PROB_VENENO = 0.5;
    static final int DANO_VENENO = 8;
    static final int TURNOS_VENENO = 3;

    static final int VIDA_WETHERMON = 700;
    static final int DANO_WETHERMON = 36;
    static final int GOLPES_NORMALES_WETHERMON = 2;
    static final int TURNOS_CARGA_WETHERMON = 2;
    static final int DANO_CARGADO_WETHERMON = 120;
}
