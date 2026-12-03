package mx.unison.scpc.datos;

public record Opcion(Object valor, String texto) {
    @Override public String toString() { return texto; }
}
