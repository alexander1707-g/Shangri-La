import java.util.Arrays;
import java.util.List;

/**
 * Instantanea inmutable de un paso del algoritmo Heap Sort,
 * utilizada para animar y explicar el ordenamiento en pantalla.
 */
public class PasoOrdenamiento {

    public enum Tipo {
        INICIO,
        COMPARAR,
        INTERCAMBIAR,
        OK,
        FASE,
        FIJADO,
        COMPLETADO
    }

    private final Tipo tipo;
    private final Enemigo[] estadoArreglo;
    private final int indiceA;
    private final int indiceB;
    private final int limiteHeap;
    private final String descripcion;
    private final String fase;
    private final String pseudocodigo;
    private final int comparaciones;
    private final int intercambios;
    private final int lineaCodigo;

    public PasoOrdenamiento(Tipo tipo, Enemigo[] arregloActual, int indiceA, int indiceB,
                            int limiteHeap, String descripcion) {
        this(tipo, arregloActual, indiceA, indiceB, limiteHeap, descripcion,
                "Heap Sort", "", 0, 0, -1);
    }

    public PasoOrdenamiento(Tipo tipo, Enemigo[] arregloActual, int indiceA, int indiceB,
                            int limiteHeap, String descripcion, String fase,
                            String pseudocodigo, int comparaciones, int intercambios, int lineaCodigo) {
        this.tipo = tipo;
        this.estadoArreglo = Arrays.copyOf(arregloActual, arregloActual.length);
        this.indiceA = indiceA;
        this.indiceB = indiceB;
        this.limiteHeap = limiteHeap;
        this.descripcion = descripcion;
        this.fase = fase != null ? fase : "Heap Sort";
        this.pseudocodigo = pseudocodigo != null ? pseudocodigo : "";
        this.comparaciones = comparaciones;
        this.intercambios = intercambios;
        this.lineaCodigo = lineaCodigo;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public Enemigo[] getEstadoArreglo() {
        return Arrays.copyOf(estadoArreglo, estadoArreglo.length);
    }

    public List<Enemigo> comoLista() {
        return Arrays.asList(estadoArreglo);
    }

    public int getIndiceA() {
        return indiceA;
    }

    public int getIndiceB() {
        return indiceB;
    }

    public int getLimiteHeap() {
        return limiteHeap;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getFase() {
        return fase;
    }

    public String getPseudocodigo() {
        return pseudocodigo;
    }

    public int getComparaciones() {
        return comparaciones;
    }

    public int getIntercambios() {
        return intercambios;
    }

    public int getLineaCodigo() {
        return lineaCodigo;
    }
}
