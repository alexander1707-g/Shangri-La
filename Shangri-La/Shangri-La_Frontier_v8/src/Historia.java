/**
 * Textos de la historia del juego: PRECUELA.
 *
 * Todo ocurre siete noches ANTES del Eclipse Carmesi, cuando el Castillo de Valen
 * aun estaba vivo y el Corazon de Eter empezaba a fallar. El Cazador no llega a una
 * ruina maldita: baja por el castillo para sellar el Corazon antes de que sea tarde.
 *
 * Todos los textos viven aqui para que sea facil editarlos sin tocar la logica del juego.
 */
public final class Historia {

    private Historia() {
    }

    // ================== PROLOGO ==================

    public static final String TITULO_PROLOGO = "Siete noches antes del Eclipse Carmesí";

    public static final String PROLOGO =
            "El Castillo de Valen es la cuna de los Arquitectos del Éter: una orden que destila "
                    + "la esencia del tiempo para curar la enfermedad y la vejez. En sus torres "
                    + "nadie pasa hambre y nadie muere joven. Pero hace siete noches el Corazón de "
                    + "Éter, el motor que mantiene todo en pie, empezó a desafinar. El éter se "
                    + "filtra por las grietas, y todo lo que lo respira cambia: los animales de los "
                    + "patios, las abejas de los talleres, las plantas del jardín subterráneo.\n\n"
                    + "El Gran Arquitecto te llama a su estudio, a ti, su mejor Cazador de "
                    + "Reliquias. Te entrega el Sello de Valen y el Códice del Montículo, su método "
                    + "para ordenar las amenazas en un árbol donde cada padre es más peligroso que "
                    + "sus hijos: \"Quien sabe quién ocupa la raíz, sabe a quién golpear primero.\" "
                    + "Tu misión: bajar hasta la tumba del Corazón y sellarlo antes de que la "
                    + "noche del eclipse lo desborde. Quedan siete noches. El camino empieza en "
                    + "los patios.";

    // ================== NIVEL 1: PATIOS ==================

    public static final String TITULO_PRE_NIVEL1 = "Nivel 1: Los Patios de Valen";

    public static final String PRE_NIVEL1 =
            "Los patios de entrenamiento están vacíos de soldados, pero llenos de ojos rojos. "
                    + "Los conejos vorpal que la guardia criaba para cazar plagas bebieron el éter "
                    + "derramado de los canales y ahora saltan sobre cualquiera que cruce los "
                    + "adoquines. Son rápidos, afilados y están organizados, con un Conejo Vorpal "
                    + "de Élite que los dirige. Saca el Códice: decide quién es la raíz.";

    public static final String TITULO_INTERLUDIO_1 = "Entre el Nivel 1 y el Nivel 2: La Hoguera del Capitán";

    public static final String INTERLUDIO_1 =
            "El Capitán de la Guardia te espera en la puerta de los barracones, con la armadura "
                    + "abollada y un pañuelo atado al brazo. Mantendrá esa puerta mientras "
                    + "puedas bajar. \"Los conejos eran nuestra mascota\", dice con una sonrisa "
                    + "torcida. \"Si el éter les hace esto, ¿qué les hará a mis hombres?\" "
                    + "No espera respuesta. Enciende una hoguera en el cuerpo de guardia y te "
                    + "deja descansar.\n\n"
                    + "Antes de dormir repasas el Códice del Montículo a la luz del fuego: retirar "
                    + "la raíz, subir el último nodo y hundirlo hasta su lugar. Lo que hagas bien "
                    + "esta noche se notará mañana.";

    public static final String TITULO_CAMPAMENTO_1 = "La Hoguera: Repaso del Códice";

    public static final String CAMPAMENTO_1 =
            "Repasa el Códice con la mente fresca: hunde la raíz eligiendo siempre al hijo mayor. "
                    + "Cuantos menos errores cometas, mejor descansarás.";

    public static final String TITULO_SUMINISTROS_1 = "Suministros del Capitán";

    // ================== NIVEL 2: TALLERES ==================

    public static final String TITULO_PRE_NIVEL2 = "Nivel 2: Los Talleres del Tiempo";

    public static final String PRE_NIVEL2 =
            "Más allá de los barracones están los talleres: un laberinto de péndulos y "
                    + "colmenas de latón. Aquí los Arquitectos criaban abejas imperiales, que "
                    + "producen la miel de éter que alimenta los relojes del castillo. El zumbido "
                    + "es tan grave que se siente en los dientes.\n\n"
                    + "En el centro, sobre un panal del tamaño de una casa, espera la Abeja Reina "
                    + "Imperial. Cuando la veas sufrir, llamará a su enjambre.";

    public static final String TITULO_JEFE2 = "Jefe: Abeja Reina Imperial";

    public static final String JEFE2 =
            "La Abeja Reina despliega las alas y el taller entero vibra. Su coraza de cera "
                    + "endurecida se regenera a cada ciclo y, cuando llegue a la mitad de su vida, "
                    + "dos abejas imperiales acudirán a su llamado. Cuando eso pase, te aparecerá "
                    + "un minijuego: sube al nuevo refuerzo en el montículo lo más rápido que "
                    + "puedas. Si fallas, la reina se cura; si aciertas, las abejas llegan heridas.";

    public static final String TITULO_INTERLUDIO_2 = "Entre el Nivel 2 y el Nivel 3: El Espejo del Observatorio";

    public static final String INTERLUDIO_2 =
            "Tras la colmena hay una sala que no estaba en ningún plano: el observatorio privado "
                    + "del Gran Arquitecto. En el centro, un espejo de obsidiana te muestra un "
                    + "recuerdo: el Arquitecto de rodillas junto al lecho de su hija enferma, "
                    + "con el Corazón de Éter latiendo a su lado. Habla en voz baja: \"Un poco más "
                    + "de tiempo. Solo un poco más.\" Comprendes algo que él no te dijo en su "
                    + "estudio: el Corazón no está fallando solo. Alguien lo está forzando.\n\n"
                    + "Sobre un pedestal descansan los prototipos que él mismo usó para estudiar "
                    + "el éter, listos para ser ordenados por su valor. Abres el cofre: ordena "
                    + "su contenido con Heap Sort antes de elegir.";

    public static final String TITULO_BOTIN_2 = "El Cofre de Prototipos: Ordena con Heap Sort";

    public static final String BOTIN_2 =
            "Las reliquias están desordenadas y el mecanismo exige que las extraigas de mayor a "
                    + "menor valor. Hazlo con Heap Sort: si ordenas bien, el cofre se abre del todo.";

    public static final String TITULO_SUMINISTROS_2 = "Prototipos del Arquitecto";

    // ================== NIVEL 3: JARDIN DE CRISTAL ==================

    public static final String TITULO_PRE_NIVEL3 = "Nivel 3: El Jardín de Cristal";

    public static final String PRE_NIVEL3 =
            "Una escalera de caracol baja, no sube. Al final hay un jardín subterráneo que el "
                    + "Arquitecto cultivaba para su hija: flores, helechos y enredaderas que "
                    + "hoy son cristal dorado, endurecidas por el éter derramado. Tintinean "
                    + "con la corriente como campanillas.\n\n"
                    + "Entre los tallos se oye un arrastrar de patas. Algo grande, paciente y "
                    + "dorado se vuelve hacia ti.";

    public static final String TITULO_JEFE3 = "Guardián del Jardín: Escorpión Gigante Dorado de Cristal";

    public static final String JEFE3 =
            "El Escorpión Gigante chasquea las pinzas y alza el aguijón. No golpea con tanta "
                    + "fuerza como los demás, pero cada picadura puede dejar veneno en tu sangre, "
                    + "que te quitará vida al final de cada turno. La Guardia de Éter lo purga: "
                    + "acaba con él rápido o prepárate para resistir.";

    public static final String TITULO_INTERLUDIO_3 = "Entre el Nivel 3 y el Nivel 4: El Diario Empapado";

    public static final String INTERLUDIO_3 =
            "Al fondo del jardín hay una puerta de hierro y un túnel que huele a sal. Dentro "
                    + "encuentras un diario empapado, con la letra del Arquitecto: antes de forzar "
                    + "el Corazón, probó el \"agua que recuerda\" de la bahía interior con sus "
                    + "pescadores. \"Fracaso\", escribe. \"No murieron, pero tampoco viven. "
                    + "Volverán con más.\"\n\n"
                    + "Te sientas a recuperar el aliento sobre una raíz de cristal. Repasa el "
                    + "Códice una vez más antes de seguir.";

    public static final String TITULO_CAMPAMENTO_3 = "El Túnel: Repaso del Códice";

    public static final String CAMPAMENTO_3 =
            "El veneno todavía arde en tus venas. Repasa el Códice para despejar la mente: "
                    + "hunde la raíz con el menor número de errores.";

    public static final String TITULO_SUMINISTROS_3 = "Cofre del Escorpión";

    // ================== NIVEL 4: MUELLES HUNDIDOS ==================

    public static final String TITULO_PRE_NIVEL4 = "Nivel 4: Los Muelles Hundidos";

    public static final String PRE_NIVEL4 =
            "El túnel desemboca en una costa que no debería existir bajo tierra: un muelle de "
                    + "madera podrida, un mar negro y quieto, y una luna que cuelga siempre en el "
                    + "mismo lugar. Hay redes tendidas, barcas varadas y faroles apagados. Y "
                    + "figuras que se enderezan despacio sobre las tablas.\n\n"
                    + "Son los pescadores del Arquitecto, o lo que el agua que recuerda dejó de "
                    + "ellos: cabezas de pez, piel verdosa, ropas hechas jirones. Cinco muertos "
                    + "vivientes avanzan chapoteando hacia ti. \"Volverán con más\", dice la marea. "
                    + "Esta vez tiene razón.";

    public static final String TITULO_INTERLUDIO_4 = "Entre el Nivel 4 y el Nivel 5: La Barca del Último Pescador";

    public static final String INTERLUDIO_4 =
            "Al final del muelle una barca ha quedado atada a un poste. Dentro hay un fardo que "
                    + "el último pescador dejó para quien llegara hasta aquí: reliquias del mar, "
                    + "desordenadas dentro de una red. Es todo lo que su dueño pudo salvar.\n\n"
                    + "Más allá, una escalinata baja hasta una puerta de piedra sellada con "
                    + "runas violetas: la tumba del Corazón. Solo se abre con la ley del "
                    + "montículo.";

    public static final String TITULO_BOTIN_4 = "La Red del Pescador: Ordena con Heap Sort";

    public static final String BOTIN_4 =
            "Desenreda la red extrayendo siempre la reliquia de mayor valor. Cuanto mejor "
                    + "ordenes, más te llevarás.";

    public static final String TITULO_SUMINISTROS_4 = "Barca del Último Pescador";

    // ================== NIVEL 5: TUMBA ==================

    public static final String TITULO_PUERTA = "La Puerta de la Tumba: El Sello de Runas";

    public static final String PUERTA =
            "La puerta de piedra tiene siete runas fuera de lugar. El Arquitecto la diseñó "
                    + "con una regla simple: solo cede si las runas forman un montículo máximo, con "
                    + "la más poderosa en la cima y cada padre mayor que sus hijos. Si la abres "
                    + "con elegancia, Wethermon despertará debilitado. Si la fuerzas a ciegas, "
                    + "despertará furioso.";

    public static final String TITULO_PRE_NIVEL5 = "Nivel 5: La Tumba del Corazón";

    public static final String PRE_NIVEL5 =
            "La puerta cede con un gemido. Dentro hay una cripta circular, columnas rotas y un "
                    + "sarcófago de cristal que late con un ritmo roto, como un corazón al borde "
                    + "del infarto. Frente a él, inmóvil, un guerrero de piedra y runas con una "
                    + "katana larga como un hombre.\n\n"
                    + "Abre los ojos. Brillan en violeta.";

    public static final String TITULO_JEFE5 = "Jefe Final: Wethermon, el Guardián de la Tumba";

    public static final String JEFE5 =
            "\"Nadie pasa sin el Sello. Y nadie con el Sello pasa sin demostrar que puede "
                    + "cargarlo\", dice Wethermon con la voz de una losa que se mueve. Golpea "
                    + "fuerte, pero lo más peligroso es su GOLPE CARGADO: durante dos turnos alzará "
                    + "la katana y la tumba brillará. Cuando caiga, pulsa ESPACIO justo cuando el "
                    + "marcador esté en la zona verde. Si esquivas, quedará expuesto y recibirá "
                    + "+50% de daño. Si fallas, el golpe será devastador.";

    // ================== FINAL ==================

    public static final String TITULO_FINAL = "Final: El Último Sello";

    public static final String FINAL =
            "Wethermon cae de rodillas y la katana se deshace en polvo violeta. \"Eras tú\", "
                    + "murmura. \"El Arquitecto dijo que vendría alguien digno.\" Se aparta. "
                    + "Colocas el Sello de Valen sobre el sarcófago y el Corazón de Éter deja de "
                    + "latir de golpe, como un animal que por fin duerme. Wethermon promete "
                    + "guardarlo cien años, cien más si hace falta.\n\n"
                    + "Subes los escalones, cruzas los muelles y llegas a los patios justo al "
                    + "amanecer. Pero en el estudio del Arquitecto la luz sigue encendida, y su "
                    + "hija sigue enferma. Y un Arquitecto desesperado nunca ha respetado un "
                    + "sello. Esa noche, el Eclipse Carmesí llegará de todos modos. Pero la "
                    + "niebla tardará cien años en cruzar las murallas, y eso, Cazador, lo "
                    + "ganaste tú.";

    // ================== RESULTADOS DE MINIJUEGOS ==================

    public static final String RES_CAMPAMENTO_PERFECTO =
            "Repasas el Códice sin una sola duda y duermes como nunca. ";
    public static final String RES_CAMPAMENTO_BIEN =
            "Dudas una vez, pero logras descansar lo suficiente. ";
    public static final String RES_CAMPAMENTO_MAL =
            "Te equivocas una y otra vez, los nervios te traicionan y duermes mal. ";

    public static final String RES_BOTIN_PERFECTO =
            "Extraes las reliquias en orden perfecto y el mecanismo se abre del todo: puedes llevarte DOS.";
    public static final String RES_BOTIN_BIEN =
            "Ordenas con algún tropiezo, pero el mecanismo cede: puedes llevarte UNA.";
    public static final String RES_BOTIN_MAL =
            "Mezclas el orden y el mecanismo se traba: una de las reliquias se pierde, y solo puedes "
                    + "elegir entre las que quedan.";

    public static final String RES_PUERTA_PERFECTO =
            "Las runas se alinean con una música limpia. La puerta se abre sola y Wethermon "
                    + "despertará DEBILITADO (-25% de vida).";
    public static final String RES_PUERTA_BIEN =
            "La cerradura cede con un chirrido. Wethermon despierta ligeramente cansado (-10% de vida).";
    public static final String RES_PUERTA_MAL =
            "Las runas se descontrolan y la puerta salta en pedazos. Wethermon despierta FURIOSO "
                    + "(+10% de vida y +15% de daño).";

    public static final String RES_REFUERZOS_PERFECTO =
            "¡Subes al refuerzo con precisión! Las abejas entran heridas, con solo la mitad de vida.";
    public static final String RES_REFUERZOS_BIEN =
            "Subes al refuerzo con algún error. Las abejas entran algo heridas (75% de vida).";
    public static final String RES_REFUERZOS_MAL =
            "Pierdes el ritmo y el enjambre se fortalece: la Abeja Reina se cura un 15% de su vida.";
}