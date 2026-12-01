import java.util.ArrayList;
import java.util.List;

/**
 * Mejoras que el jugador puede elegir entre niveles.
 *
 * Despues del Nivel 1 se elige UNA de las tres primeras; despues del
 * Nivel 2 se elige UNA de las tres ultimas. Al elegir una, las demas
 * se pierden.
 */
public enum Mejora {

    // Despues del Nivel 1
    FILO_REFORZADO(8, "Filo Reforzado", 1,
            "Una piedra de afilar con runas de impacto y una empuñadura pesada para tu "
                    + "espada (+6 de daño base en combate)."),

    VENDAS_Y_ELIXIR(9, "Vendas y Elixir de Vitalidad", 1,
            "Un tónico alquímico usado por la guardia para resistir turnos prolongados de "
                    + "asedio (+60 de vida máxima y curación inmediata)."),

    CHISPA_ALQUIMICA(4, "Frasco de Chispa Alquímica", 1,
            "Un vial recargable de esencia volátil que amplifica tu reserva energética "
                    + "(+25 de Éter máximo y +5 de regeneración por turno)."),

    // Despues del Nivel 2
    RAFAGA_CINETICA(1, "Ráfaga Cinética", 2,
            "Un guantelete ligero que libera un pulso de aire comprimido, permitiéndote "
                    + "reposicionarte o esquivar el siguiente ataque enemigo sin gastar tu acción "
                    + "principal."),

    BARRERA_DE_CRISTAL(5, "Barrera de Cristal", 2,
            "Un fragmento del núcleo que proyecta un escudo temporal en tu turno, "
                    + "absorbiendo gran parte del daño de los ataques más pesados."),

    RELOJ_FRACTURADO(10, "Reloj de Bolsillo Fracturado", 2,
            "Un artefacto que distorsiona el ritmo de la batalla, ralentizando las "
                    + "acciones del enemigo para darte ventaja en el orden de los turnos."),

    // Despues del Nivel 3 (Escorpion de Cristal Dorado) - TEXTOS PROVISIONALES
    ANTIDOTO_DORADO(11, "Antídoto de Cristal Dorado", 3,
            "Un frasco con el veneno del escorpión ya neutralizado (sirve también contra la Espina Putrefacta del Bagre): el veneno te hace la mitad de "
                    + "daño por turno y dura un turno menos."),

    AGUIJON_DORADO(12, "Aguijón Dorado", 3,
            "El aguijón del escorpión, engarzado en tu espada como una punta de cristal (+5 de "
                    + "daño base en combate)."),

    CAPARAZON_DORADO(13, "Caparazón Dorado", 3,
            "Una placa del caparazón forjada como peto ligero (+50 de vida máxima y curación "
                    + "inmediata de 80)."),

    // Despues del Nivel 4 (muelles hundidos) - TEXTOS PROVISIONALES
    FAROL_DEL_GUARDIAN(14, "Farol del Guardián", 4,
            "Un farol que el guardián de la tumba nunca llegó a encender: su luz marca el instante "
                    + "exacto del golpe (la zona de esquiva es 50% más ancha)."),

    SAL_DE_MAREA(15, "Sal de Marea Bendita", 4,
            "Un puñado de sal consagrada por las mareas que cubre tu hoja y quema a los muertos "
                    + "(+7 de daño base en combate)."),

    PERLA_DE_ALIENTO(16, "Perla de Aliento", 4,
            "Una perla negra que respira cuando tú respiras (+35 de Éter máximo y +8 de "
                    + "regeneración de Éter por turno).");

    private final int id;
    private final String nombre;
    private final int nivelCompletado;
    private final String descripcion;

    Mejora(int id, String nombre, int nivelCompletado, String descripcion) {
        this.id = id;
        this.nombre = nombre;
        this.nivelCompletado = nivelCompletado;
        this.descripcion = descripcion;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getNivelCompletado() {
        return nivelCompletado;
    }

    public static List<Mejora> disponiblesTras(int nivel) {
        List<Mejora> lista = new ArrayList<>();
        for (Mejora m : values()) {
            if (m.nivelCompletado == nivel) {
                lista.add(m);
            }
        }
        return lista;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
