import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Monticulo maximo (max-heap) de enemigos, ordenado por prioridad de amenaza.
 * La RAIZ (posicion 0) siempre es el enemigo al que conviene atacar primero.
 *
 * Incluye ademas un generador de pasos (generarPasosHeapSort) para visualizar
 * cada comparacion e intercambio del algoritmo paso a paso en una ventana dedicada.
 */
public class Monticulo {

    private Enemigo[] datos = new Enemigo[16];
    private int tamano = 0;

    /** true si "a" debe atacarse ANTES que "b". */
    public static boolean tieneMasPrioridad(Enemigo a, Enemigo b) {
        if (a.getPrioridad() != b.getPrioridad()) {
            return a.getPrioridad() > b.getPrioridad();
        }
        if (a.getDanoEfectivo() != b.getDanoEfectivo()) {
            return a.getDanoEfectivo() > b.getDanoEfectivo();
        }
        return a.getNombre().compareTo(b.getNombre()) < 0;
    }

    public int tamano() {
        return tamano;
    }

    public boolean estaVacio() {
        return tamano == 0;
    }

    public Enemigo verMax() {
        return tamano == 0 ? null : datos[0];
    }

    /** Construye el monticulo a partir de varios enemigos (build-heap). */
    public void construir(Collection<Enemigo> enemigos) {
        datos = new Enemigo[Math.max(16, enemigos.size())];
        tamano = 0;
        for (Enemigo e : enemigos) {
            datos[tamano++] = e;
        }
        for (int i = tamano / 2 - 1; i >= 0; i--) {
            hundir(datos, i, tamano);
        }
    }

    public void insertar(Enemigo e) {
        if (tamano == datos.length) {
            datos = Arrays.copyOf(datos, datos.length * 2);
        }
        datos[tamano] = e;
        subir(tamano);
        tamano++;
    }

    public Enemigo extraerMax() {
        if (tamano == 0) {
            return null;
        }
        Enemigo max = datos[0];
        eliminarEn(0);
        return max;
    }

    public boolean eliminar(Enemigo e) {
        int i = indiceDe(e);
        if (i < 0) {
            return false;
        }
        eliminarEn(i);
        return true;
    }

    public void actualizar(Enemigo e) {
        int i = indiceDe(e);
        if (i >= 0) {
            subir(i);
            hundir(datos, indiceDe(e), tamano);
        }
    }

    public List<Enemigo> elementos() {
        return new ArrayList<>(Arrays.asList(datos).subList(0, tamano));
    }

    public Enemigo[] copiaArreglo() {
        return Arrays.copyOf(datos, tamano);
    }

    public boolean esMonticuloValido() {
        for (int i = 1; i < tamano; i++) {
            if (tieneMasPrioridad(datos[i], datos[(i - 1) / 2])) {
                return false;
            }
        }
        return true;
    }

    /**
     * HEAP SORT directo: devuelve los enemigos ordenados del MAS al MENOS prioritario.
     */
    public static List<Enemigo> heapSort(Collection<Enemigo> enemigos) {
        Enemigo[] a = enemigos.toArray(new Enemigo[0]);
        int n = a.length;

        for (int i = n / 2 - 1; i >= 0; i--) {
            hundir(a, i, n);
        }
        for (int fin = n - 1; fin > 0; fin--) {
            intercambiar(a, 0, fin);
            hundir(a, 0, fin);
        }

        List<Enemigo> resultado = new ArrayList<>(n);
        for (int i = n - 1; i >= 0; i--) {
            resultado.add(a[i]);
        }
        return resultado;
    }

    /**
     * Lineas canonicas del pseudocodigo de Heap Sort usadas por los visualizadores educativos.
     */
    public static final String[] PSEUDOCODIGO_HEAP_SORT = {
            "01  // Fase 1: Armar la pirámide (Floyd) — O(n)",
            "02  for (int i = n / 2 - 1; i >= 0; i--)",
            "03      hundir(a, i, n);",
            "04  // Fase 2: Sacar la cima y reordenar — O(n log n)",
            "05  for (int fin = n - 1; fin > 0; fin--) {",
            "06      swap(a[0], a[fin]); // fijar máximo",
            "07      hundir(a, 0, fin);  // bajar reemplazo",
            "08  }",
            "09  // En hundir(a, i, n):",
            "10  izq = 2*i + 1; der = 2*i + 2;",
            "11  if (hijo > a[mayor]) mayor = hijo;",
            "12  if (mayor != i) swap(a[i], a[mayor]);"
    };

    /** Explicacion sencilla de cada linea de PSEUDOCODIGO_HEAP_SORT. */
    public static final String[] EXPLICACION_LINEA_HEAP_SORT = {
            "Fase 1: Convertimos la lista desordenada en una pirámide donde cada padre es mayor que sus hijos.",
            "Recorremos desde el último nodo que tiene hijos (n/2 - 1) hacia atrás hasta llegar a la cima [0].",
            "Bajamos ('hundimos') cada nodo si alguno de sus hijos es más peligroso que él.",
            "Fase 2: Con el más peligroso ya en la cima [0], vamos sacándolo hacia el final uno por uno.",
            "En cada vuelta reducimos la pirámide en 1 porque el último lugar ya quedó ordenado.",
            "Mandamos la cima [0] (el mayor actual) al final de la pirámide y subimos al último para reemplazarlo.",
            "Hundimos al nuevo elemento que quedó en la cima [0] para que vuelva a subir el siguiente mayor.",
            "Cuando solo queda un elemento sin fijar, ¡toda la lista ya está ordenada!",
            "Regla para 'hundir' un nodo i dentro de la pirámide:",
            "Calculamos la posición de sus dos posibles hijos debajo: izquierdo (2·i+1) y derecho (2·i+2).",
            "Buscamos quién tiene mayor peligro entre el padre y sus hijos.",
            "Si un hijo es mayor, lo subimos intercambiándolo con el padre; si no, el padre ya está en orden."
    };

    /**
     * Genera la secuencia completa de pasos de Heap Sort para animacion visual
     * con metadatos educativos simples y claros.
     */
    public static List<PasoOrdenamiento> generarPasosHeapSort(Collection<Enemigo> enemigos) {
        List<PasoOrdenamiento> pasos = new ArrayList<>();
        Enemigo[] a = enemigos.toArray(new Enemigo[0]);
        int n = a.length;

        if (n == 0) {
            return pasos;
        }

        int[] cont = new int[2]; // cont[0] = comparaciones, cont[1] = intercambios

        pasos.add(new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.INICIO, a, -1, -1, n,
                "Tenemos " + n + " elementos desordenados. Heap Sort trabaja en 2 fases simples: "
                        + "(1) Armar una pirámide para poner al más peligroso en la cima [0], y "
                        + "(2) Sacar al de la cima hacia el final uno por uno hasta ordenar todo.",
                "Inicio · Preparar pirámide",
                "for (i = n/2 - 1; i >= 0; i--) hundir(a, i, n);",
                0, 0, 1
        ));

        if (n == 1) {
            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.COMPLETADO, a, 0, -1, 1,
                    "Solo hay 1 enemigo: ★ " + a[0].getNombre() + " (Peligro " + a[0].getPrioridad()
                            + ") ya es el más peligroso en la cima.",
                    "Completado · 1 elemento",
                    "return a; // n = 1",
                    0, 0, 7
            ));
            return pasos;
        }

        int ultimoPadre = n / 2 - 1;
        pasos.add(new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.FASE, a, ultimoPadre, -1, n,
                "Fase 1 (Armar la pirámide): Los últimos nodos [" + (ultimoPadre + 1) + ".." + (n - 1)
                        + "] no tienen hijos debajo, así que ya están bien solos. Empezamos revisando desde el último padre ["
                        + ultimoPadre + "] hacia arriba hasta [0].",
                "Fase 1 · Armar la pirámide O(n)",
                "i = " + ultimoPadre + " (último nodo con hijos)",
                0, 0, 2
        ));

        // Fase 1: Construir Max-Heap (Floyd)
        for (int i = ultimoPadre; i >= 0; i--) {
            hundirConPasos(a, i, n, n, pasos, "Fase 1 · Armar la pirámide O(n)", cont);
        }

        pasos.add(new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.FASE, a, 0, -1, n,
                "¡Pirámide armada! Cada padre es mayor que sus hijos y en la cima [0] ya está el más peligroso: ★ "
                        + a[0].getNombre() + " (P=" + a[0].getPrioridad() + "). "
                        + "Ahora empieza la Fase 2: sacar siempre al de la cima hacia el final.",
                "Fase 2 · Sacar al mayor O(n log n)",
                "for (fin = n - 1; fin > 0; fin--)",
                cont[0], cont[1], 4
        ));

        // Fase 2: Extraer maximo hacia el final y restaurar monticulo
        for (int fin = n - 1; fin > 0; fin--) {
            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.COMPARAR, a, 0, fin, fin + 1,
                    "Sacamos al mayor de la pirámide: la cima [0] " + a[0].getNombre() + " (P=" + a[0].getPrioridad()
                            + "). La vamos a intercambiar con el último activo [" + fin + "] " + a[fin].getNombre() + ".",
                    "Fase 2 · Extraer cima [0] → [" + fin + "]",
                    "swap(a[0], a[" + fin + "]);",
                    cont[0], cont[1], 5
            ));

            intercambiar(a, 0, fin);
            cont[1]++;

            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.INTERCAMBIAR, a, 0, fin, fin + 1,
                    "¡Intercambio hecho! " + a[fin].getNombre() + " (P=" + a[fin].getPrioridad()
                            + ") pasó al final [" + fin + "], y " + a[0].getNombre() + " subió a la cima [0].",
                    "Fase 2 · Extraer cima [0] → [" + fin + "]",
                    "swap(a[0], a[" + fin + "]); // intercambios=" + cont[1],
                    cont[0], cont[1], 5
            ));

            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.FIJADO, a, fin, -1, fin,
                    "✔ Posición [" + fin + "] fijada: " + a[fin].getNombre()
                            + " ya quedó ordenado (verde) y sale de la pirámide."
                            + (fin > 1 ? " Ahora hundimos la nueva cima [0] para que suba el siguiente mayor."
                            : " Solo queda [0], así que ya terminamos."),
                    "Fase 2 · Fijado [" + fin + "]",
                    fin > 1 ? "hundir(a, 0, " + fin + ");" : "// Último elemento listo",
                    cont[0], cont[1], 6
            ));

            if (fin > 1) {
                hundirConPasos(a, 0, fin, fin, pasos, "Fase 2 · Reacomodar pirámide", cont);
            }
        }

        // Invertir para ordenar de MAYOR a MENOR prioridad
        Enemigo[] descendente = new Enemigo[n];
        for (int i = 0; i < n; i++) {
            descendente[i] = a[n - 1 - i];
        }

        pasos.add(new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.COMPLETADO, descendente, 0, -1, n,
                "¡Heap Sort completado! Quedan ordenados de mayor a menor peligro. Objetivo prioritario: ★ "
                        + descendente[0].getNombre() + " (P=" + descendente[0].getPrioridad() + "). "
                        + "Total: " + cont[0] + " comparaciones y " + cont[1] + " intercambios.",
                "Completado · Orden final O(n log n)",
                "// Lista ordenada de mayor a menor prioridad",
                cont[0], cont[1], 7
        ));

        return pasos;
    }

    private static void hundirConPasos(Enemigo[] a, int i, int n, int limiteHeap,
                                       List<PasoOrdenamiento> pasos, String etiquetaFase, int[] cont) {
        while (true) {
            int izq = 2 * i + 1;
            int der = 2 * i + 2;
            int mayor = i;
            boolean comparoHijo = false;

            if (izq < n) {
                comparoHijo = true;
                cont[0]++;
                boolean izqGana = tieneMasPrioridad(a[izq], a[mayor]);
                pasos.add(new PasoOrdenamiento(
                        PasoOrdenamiento.Tipo.COMPARAR, a, i, izq, limiteHeap,
                        "Comparamos al padre [" + i + "] " + a[i].getNombre() + " (P=" + a[i].getPrioridad()
                                + ") con su hijo izquierdo [" + izq + "] "
                                + a[izq].getNombre() + " (P=" + a[izq].getPrioridad() + "). "
                                + (izqGana ? "El hijo izquierdo es mayor." : "El padre sigue siendo mayor."),
                        etiquetaFase,
                        "izq = " + izq + "; if (a[izq] > a[mayor]) mayor = izq;",
                        cont[0], cont[1], 10
                ));
                if (izqGana) {
                    mayor = izq;
                }
            }

            if (der < n) {
                comparoHijo = true;
                cont[0]++;
                boolean derGana = tieneMasPrioridad(a[der], a[mayor]);
                pasos.add(new PasoOrdenamiento(
                        PasoOrdenamiento.Tipo.COMPARAR, a, mayor, der, limiteHeap,
                        "Comparamos al mayor actual [" + mayor + "] " + a[mayor].getNombre() + " (P=" + a[mayor].getPrioridad()
                                + ") con el hijo derecho [" + der + "] "
                                + a[der].getNombre() + " (P=" + a[der].getPrioridad() + "). "
                                + (derGana ? "El hijo derecho es aún mayor." : "Mantenemos a [" + mayor + "] como el mayor."),
                        etiquetaFase,
                        "der = " + der + "; if (a[der] > a[mayor]) mayor = der;",
                        cont[0], cont[1], 10
                ));
                if (derGana) {
                    mayor = der;
                }
            }

            if (mayor == i) {
                if (comparoHijo) {
                    pasos.add(new PasoOrdenamiento(
                            PasoOrdenamiento.Tipo.OK, a, i, -1, limiteHeap,
                            "✔ [" + i + "] " + a[i].getNombre() + " (P=" + a[i].getPrioridad()
                                    + ") ya es mayor que sus hijos. No se mueve: esta rama cumple la regla.",
                            etiquetaFase,
                            "if (mayor != i) // false: ya está en su lugar",
                            cont[0], cont[1], 11
                    ));
                }
                break;
            }

            intercambiar(a, i, mayor);
            cont[1]++;
            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.INTERCAMBIAR, a, i, mayor, limiteHeap,
                    "¡El hijo [" + mayor + "] (" + a[i].getNombre() + ", P=" + a[i].getPrioridad()
                            + ") era mayor! Sube a [" + i + "] y el padre baja a [" + mayor + "] para seguir hundiéndose.",
                    etiquetaFase,
                    "swap(a[" + i + "], a[" + mayor + "]); i = " + mayor + ";",
                    cont[0], cont[1], 11
            ));
            i = mayor;
        }
    }

    public String representacionPorNiveles() {
        if (tamano == 0) {
            return "(montículo vacío)";
        }
        StringBuilder sb = new StringBuilder();
        int nivel = 0;
        for (int ini = 0, ancho = 1; ini < tamano; ini += ancho, ancho *= 2, nivel++) {
            sb.append(nivel == 0 ? "Raíz (prioridad máxima)" : "Nivel " + nivel).append('\n');
            for (int i = ini; i < Math.min(tamano, ini + ancho); i++) {
                sb.append("  [").append(i).append("] ")
                        .append(datos[i].getNombre())
                        .append("  P=").append(datos[i].getPrioridad())
                        .append('\n');
            }
        }
        return sb.toString();
    }

    private int indiceDe(Enemigo e) {
        for (int i = 0; i < tamano; i++) {
            if (datos[i] == e) {
                return i;
            }
        }
        return -1;
    }

    private void eliminarEn(int i) {
        int ultimo = tamano - 1;
        intercambiar(datos, i, ultimo);
        datos[ultimo] = null;
        tamano--;
        if (i < tamano) {
            hundir(datos, i, tamano);
            subir(i);
        }
    }

    private void subir(int i) {
        while (i > 0) {
            int padre = (i - 1) / 2;
            if (tieneMasPrioridad(datos[i], datos[padre])) {
                intercambiar(datos, i, padre);
                i = padre;
            } else {
                break;
            }
        }
    }

    private static void hundir(Enemigo[] a, int i, int n) {
        while (true) {
            int izq = 2 * i + 1;
            int der = 2 * i + 2;
            int mayor = i;
            if (izq < n && tieneMasPrioridad(a[izq], a[mayor])) {
                mayor = izq;
            }
            if (der < n && tieneMasPrioridad(a[der], a[mayor])) {
                mayor = der;
            }
            if (mayor == i) {
                return;
            }
            intercambiar(a, i, mayor);
            i = mayor;
        }
    }

    private static void intercambiar(Enemigo[] a, int i, int j) {
        Enemigo t = a[i];
        a[i] = a[j];
        a[j] = t;
    }
}
