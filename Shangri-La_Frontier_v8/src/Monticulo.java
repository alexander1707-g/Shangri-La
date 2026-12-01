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
     * Genera la secuencia completa de pasos de Heap Sort para animacion visual
     * con intervalos de 0.3s en VentanaOrdenamientoHeap.
     */
    public static List<PasoOrdenamiento> generarPasosHeapSort(Collection<Enemigo> enemigos) {
        List<PasoOrdenamiento> pasos = new ArrayList<>();
        Enemigo[] a = enemigos.toArray(new Enemigo[0]);
        int n = a.length;

        if (n == 0) {
            return pasos;
        }

        pasos.add(new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.INICIO, a, -1, -1, n,
                "Evaluando la amenaza de los " + n + " enemigos..."
        ));

        if (n == 1) {
            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.COMPLETADO, a, 0, -1, 1,
                    "Solo queda 1 enemigo: ★ " + a[0].getNombre() + " (Prioridad " + a[0].getPrioridad() + ")."
            ));
            return pasos;
        }

        // Fase 1: Construir Max-Heap (Floyd)
        for (int i = n / 2 - 1; i >= 0; i--) {
            hundirConPasos(a, i, n, n, pasos, "Fase 1 (Max-Heap)");
        }

        pasos.add(new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.FASE, a, 0, -1, n,
                "Mayor amenaza detectada: " + a[0].getNombre()
                        + " (Prioridad " + a[0].getPrioridad() + "). Ordenando al resto..."
        ));

        // Fase 2: Extraer maximo hacia el final y restaurar monticulo
        for (int fin = n - 1; fin > 0; fin--) {
            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.COMPARAR, a, 0, fin, fin + 1,
                    "Apartando a " + a[0].getNombre() + " hacia su lugar en el orden."
            ));

            intercambiar(a, 0, fin);

            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.INTERCAMBIAR, a, 0, fin, fin + 1,
                    a[fin].getNombre() + " (Prioridad " + a[fin].getPrioridad() + ") ocupa su posición."
            ));

            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.FIJADO, a, fin, -1, fin,
                    a[fin].getNombre() + " queda fijado. Reevaluando al resto..."
            ));

            if (fin > 1) {
                hundirConPasos(a, 0, fin, fin, pasos, "Fase 2 (Heapify)");
            }
        }

        // Invertir para ordenar de MAYOR a MENOR prioridad
        Enemigo[] descendente = new Enemigo[n];
        for (int i = 0; i < n; i++) {
            descendente[i] = a[n - 1 - i];
        }

        pasos.add(new PasoOrdenamiento(
                PasoOrdenamiento.Tipo.COMPLETADO, descendente, 0, -1, n,
                "¡Orden establecido! Objetivo prioritario: ★ "
                        + descendente[0].getNombre() + " (Prioridad " + descendente[0].getPrioridad() + ")."
        ));

        return pasos;
    }

    private static void hundirConPasos(Enemigo[] a, int i, int n, int limiteHeap,
                                       List<PasoOrdenamiento> pasos, String etiquetaFase) {
        while (true) {
            int izq = 2 * i + 1;
            int der = 2 * i + 2;
            int mayor = i;

            if (izq < n) {
                pasos.add(new PasoOrdenamiento(
                        PasoOrdenamiento.Tipo.COMPARAR, a, i, izq, limiteHeap,
                        "Comparando a " + a[i].getNombre() + " (Prioridad " + a[i].getPrioridad() + ") con "
                                + a[izq].getNombre() + " (Prioridad " + a[izq].getPrioridad() + ")."
                ));
                if (tieneMasPrioridad(a[izq], a[mayor])) {
                    mayor = izq;
                }
            }

            if (der < n) {
                pasos.add(new PasoOrdenamiento(
                        PasoOrdenamiento.Tipo.COMPARAR, a, mayor, der, limiteHeap,
                        "Comparando a " + a[mayor].getNombre() + " (Prioridad " + a[mayor].getPrioridad() + ") con "
                            + a[der].getNombre() + " (Prioridad " + a[der].getPrioridad() + ")."
                ));
                if (tieneMasPrioridad(a[der], a[mayor])) {
                    mayor = der;
                }
            }

            if (mayor == i) {
                break;
            }

            intercambiar(a, i, mayor);
            pasos.add(new PasoOrdenamiento(
                    PasoOrdenamiento.Tipo.INTERCAMBIAR, a, i, mayor, limiteHeap,
                    a[i].getNombre() + " (Prioridad " + a[i].getPrioridad() + ") sube de posición."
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
