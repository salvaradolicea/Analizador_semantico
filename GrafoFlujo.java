import java.util.*;

public class GrafoFlujo {
    private List<BloqueBasico> bloques = new ArrayList<>();
    private Map<String, Integer> etiquetaABloque = new HashMap<>();

    public GrafoFlujo(List<Cuadruplo> cuadruplos) {
        construir(cuadruplos);
    }

    private void construir(List<Cuadruplo> cuadruplos) {
        if (cuadruplos == null || cuadruplos.isEmpty()) return;

        // 1. Identificar líderes
        Set<Integer> lideres = new TreeSet<>();
        lideres.add(0);

        for (int i = 0; i < cuadruplos.size(); i++) {
            Cuadruplo c = cuadruplos.get(i);
            if ("Label".equals(c.op)) {
                lideres.add(i);
            } else if ("goto".equals(c.op) || "ifFalse".equals(c.op)) {
                if (i + 1 < cuadruplos.size()) {
                    lideres.add(i + 1);
                }
            }
        }

        // 2. Crear bloques básicos
        List<Integer> indicesLideres = new ArrayList<>(lideres);
        for (int b = 0; b < indicesLideres.size(); b++) {
            int inicio = indicesLideres.get(b);
            int fin = (b + 1 < indicesLideres.size()) ? indicesLideres.get(b + 1) : cuadruplos.size();

            BloqueBasico bloque = new BloqueBasico(b);
            for (int i = inicio; i < fin; i++) {
                Cuadruplo c = cuadruplos.get(i);
                bloque.instrucciones.add(c);
                if ("Label".equals(c.op) && c.res != null) {
                    etiquetaABloque.put(c.res, b);
                }
            }
            bloques.add(bloque);
        }

        // 3. Conectar sucesores y predecesores
        for (int b = 0; b < bloques.size(); b++) {
            BloqueBasico actual = bloques.get(b);
            if (actual.instrucciones.isEmpty()) continue;

            Cuadruplo ultima = actual.instrucciones.get(actual.instrucciones.size() - 1);
            if ("goto".equals(ultima.op)) {
                Integer destino = etiquetaABloque.get(ultima.res);
                if (destino != null) agregarArista(b, destino);
            } else if ("ifFalse".equals(ultima.op)) {
                Integer destino = etiquetaABloque.get(ultima.res);
                if (destino != null) agregarArista(b, destino);
                if (b + 1 < bloques.size()) agregarArista(b, b + 1);
            } else {
                if (b + 1 < bloques.size()) agregarArista(b, b + 1);
            }
        }
    }

    private void agregarArista(int origen, int destino) {
        bloques.get(origen).sucesores.add(destino);
        bloques.get(destino).predecesores.add(origen);
    }

    public List<BloqueBasico> getBloques() {
        return bloques;
    }

    public List<Cuadruplo> aplanar() {
        List<Cuadruplo> resultado = new ArrayList<>();
        for (BloqueBasico b : bloques) {
            resultado.addAll(b.instrucciones);
        }
        return resultado;
    }

    public Set<Integer> bloquesAlcanzables() {
        Set<Integer> visitados = new LinkedHashSet<>();
        if (bloques.isEmpty()) return visitados;

        Deque<Integer> cola = new ArrayDeque<>();
        cola.add(0);
        visitados.add(0);

        while (!cola.isEmpty()) {
            int actual = cola.poll();
            for (int suc : bloques.get(actual).sucesores) {
                if (visitados.add(suc)) {
                    cola.add(suc);
                }
            }
        }
        return visitados;
    }

    public void imprimirGrafo(String titulo) {
        System.out.println("\n--- " + titulo + " ---");
        if (bloques.isEmpty()) {
            System.out.println("(Sin bloques)");
            return;
        }
        for (BloqueBasico b : bloques) {
            System.out.println("B" + b.id + " | Pred: " + formatearIds(b.predecesores)
                    + " | Suc: " + formatearIds(b.sucesores));
            for (Cuadruplo c : b.instrucciones) {
                System.out.println("    " + c.aTresDirecciones());
            }
        }
        System.out.println("--------------------------------------------------");
    }

    private String formatearIds(Set<Integer> ids) {
        if (ids.isEmpty()) return "[]";
        List<String> nombres = new ArrayList<>();
        for (int id : ids) nombres.add("B" + id);
        return nombres.toString();
    }
}