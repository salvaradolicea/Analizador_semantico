import java.util.*;

public class BloqueBasico {
    public int id;
    public List<Cuadruplo> instrucciones = new ArrayList<>();
    public Set<Integer> sucesores = new LinkedHashSet<>();
    public Set<Integer> predecesores = new LinkedHashSet<>();

    // Conjuntos para análisis global de variables vivas
    public Set<String> use = new LinkedHashSet<>();
    public Set<String> def = new LinkedHashSet<>();
    public Set<String> in = new LinkedHashSet<>();
    public Set<String> out = new LinkedHashSet<>();

    public BloqueBasico(int id) {
        this.id = id;
    }
}