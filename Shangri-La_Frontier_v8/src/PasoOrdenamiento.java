import java.util.Arrays;
import java.util.List;

/**
 * Instantanea inmutable de un paso del algoritmo Heap Sort,
 * utilizada para animar el ordenamiento en pantalla con un delay de 0.3s.
 */
public class PasoOrdenamiento {

    public enum Tipo {
        INICIO,
        COMPARAR,
        INTERCAMBIAR,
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

    public PasoOrdenamiento(Tipo tipo, Enemigo[] arregloActual, int indiceA, int indiceB,
                            int limiteHeap, String descripcion) {
        this.tipo = tipo;
        this.estadoArreglo = Arrays.copyOf(arregloActual, arregloActual.length);
        this.indiceA = indiceA;
        this.indiceB = indiceB;
        this.limiteHeap = limiteHeap;
        this.descripcion = descripcion;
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
}
