import java.util.*;

public class InterpreteCuadruplos {
    private static final int LIMITE_PASOS = 1_000_000;

    public static class ResultadoEjecucion {
        public List<String> salidas = new ArrayList<>();
        public List<Integer> entradasUsadas = new ArrayList<>();
        public int instruccionesEjecutadas = 0;
        public String error = null;
    }

    public ResultadoEjecucion ejecutar(List<Cuadruplo> cuadruplos, SymbolTable symTable,
                                       List<Integer> entradasPregrabadas, Scanner scanner) {
        ResultadoEjecucion res = new ResultadoEjecucion();
        Map<String, Object> memoria = inicializarMemoria(symTable);
        Map<String, Integer> etiquetas = new HashMap<>();

        for (int i = 0; i < cuadruplos.size(); i++) {
            if ("Label".equals(cuadruplos.get(i).op)) {
                etiquetas.put(cuadruplos.get(i).res, i);
            }
        }

        int pc = 0;
        int idxEntrada = 0;

        try {
            while (pc < cuadruplos.size()) {
                if (res.instruccionesEjecutadas >= LIMITE_PASOS) {
                    throw new RuntimeException("Límite de ejecución alcanzado (posible ciclo infinito).");
                }

                Cuadruplo c = cuadruplos.get(pc);

                if ("Label".equals(c.op)) {
                    pc++;
                    continue;
                }

                res.instruccionesEjecutadas++;

                switch (c.op) {
                    case ":=":
                        memoria.put(c.res, obtenerValor(c.arg1, memoria));
                        pc++;
                        break;

                    case "uminus":
                        int valU = (Integer) obtenerValor(c.arg1, memoria);
                        memoria.put(c.res, -valU);
                        pc++;
                        break;

                    case "+":
                    case "-":
                    case "*":
                    case "/":
                    case "==":
                    case "<":
                    case ">":
                        Object izq = obtenerValor(c.arg1, memoria);
                        Object der = obtenerValor(c.arg2, memoria);
                        memoria.put(c.res, evaluarBinaria(c.op, izq, der));
                        pc++;
                        break;

                    case "goto":
                        pc = etiquetas.get(c.res);
                        break;

                    case "ifFalse":
                        boolean cond = (Boolean) obtenerValor(c.arg1, memoria);
                        if (!cond) {
                            pc = etiquetas.get(c.res);
                        } else {
                            pc++;
                        }
                        break;

                    case "print":
                        Object valPrint = obtenerValor(c.arg1, memoria);
                        res.salidas.add(String.valueOf(valPrint));
                        pc++;
                        break;

                    case "read":
                        int lectura;
                        if (entradasPregrabadas != null && idxEntrada < entradasPregrabadas.size()) {
                            lectura = entradasPregrabadas.get(idxEntrada++);
                        } else {
                            System.out.print(">> [Cuádruplos] INGRESA VALOR PARA '" + c.res + "': ");
                            lectura = scanner.nextInt();
                        }
                        res.entradasUsadas.add(lectura);
                        memoria.put(c.res, lectura);
                        pc++;
                        break;

                    default:
                        throw new RuntimeException("Operación desconocida en cuádruplo: " + c.op);
                }
            }
        } catch (RuntimeException ex) {
            res.error = ex.getMessage();
        }

        return res;
    }

    private Map<String, Object> inicializarMemoria(SymbolTable symTable) {
        Map<String, Object> mem = new HashMap<>();
        for (EntradaSimbolo e : symTable.getTabla().values()) {
            switch (e.getTipo()) {
                case "int":      mem.put(e.getNombre(), 0); break;
                case "cad":      mem.put(e.getNombre(), ""); break;
                case "booleano": mem.put(e.getNombre(), false); break;
            }
        }
        return mem;
    }

    private Object obtenerValor(String operando, Map<String, Object> memoria) {
        if (operando == null) return null;
        if (operando.matches("-?[0-9]+")) return Integer.parseInt(operando);
        if ("verdadero".equals(operando)) return true;
        if ("falso".equals(operando)) return false;
        if (operando.startsWith("\"") && operando.endsWith("\"")) {
            return operando.substring(1, operando.length() - 1);
        }
        if (memoria.containsKey(operando)) return memoria.get(operando);
        return 0;
    }

    private Object evaluarBinaria(String op, Object izq, Object der) {
        switch (op) {
            case "+":  return (Integer) izq + (Integer) der;
            case "-":  return (Integer) izq - (Integer) der;
            case "*":  return (Integer) izq * (Integer) der;
            case "/":
                if ((Integer) der == 0) {
                    throw new RuntimeException("Expresión indefinida (división por cero).");
                }
                return (Integer) izq / (Integer) der;
            case "==": return izq.equals(der);
            case "<":  return (Integer) izq < (Integer) der;
            case ">":  return (Integer) izq > (Integer) der;
            default:   throw new RuntimeException("Operador inválido: " + op);
        }
    }

    public static void imprimirReporteComparativo(List<Cuadruplo> orig, List<Cuadruplo> opt,
                                                  GrafoFlujo cfgOrig, GrafoFlujo cfgOpt,
                                                  ResultadoEjecucion resOrig, ResultadoEjecucion resOpt) {
        int tempsOrig = contarTemporales(orig);
        int tempsOpt = contarTemporales(opt);
        int labelsOrig = contarEtiquetas(orig);
        int labelsOpt = contarEtiquetas(opt);

        double redCuad = orig.isEmpty() ? 0.0 : (100.0 * (orig.size() - opt.size()) / orig.size());
        double redEjec = resOrig.instruccionesEjecutadas == 0 ? 0.0
                : (100.0 * (resOrig.instruccionesEjecutadas - resOpt.instruccionesEjecutadas) / resOrig.instruccionesEjecutadas);

        System.out.println("\n================ MÉTRICAS DE OPTIMIZACIÓN ================");
        System.out.printf("%-28s | %-10s | %-10s | %s%n", "MÉTRICA", "ORIGINAL", "OPTIMIZADO", "MEJORA");
        System.out.println("----------------------------------------------------------");
        System.out.printf("%-28s | %-10d | %-10d | %.1f%%%n", "Cuádruplos totales", orig.size(), opt.size(), redCuad);
        System.out.printf("%-28s | %-10d | %-10d | -%d%n", "Temporales distintos", tempsOrig, tempsOpt, tempsOrig - tempsOpt);
        System.out.printf("%-28s | %-10d | %-10d | -%d%n", "Bloques básicos", cfgOrig.getBloques().size(), cfgOpt.getBloques().size(), cfgOrig.getBloques().size() - cfgOpt.getBloques().size());
        System.out.printf("%-28s | %-10d | %-10d | -%d%n", "Etiquetas", labelsOrig, labelsOpt, labelsOrig - labelsOpt);
        System.out.printf("%-28s | %-10d | %-10d | %.1f%%%n", "Instrucciones ejecutadas", resOrig.instruccionesEjecutadas, resOpt.instruccionesEjecutadas, redEjec);
        System.out.println("----------------------------------------------------------");

        System.out.println("Salida original  : " + (resOrig.error != null ? "ERROR: " + resOrig.error : resOrig.salidas));
        System.out.println("Salida optimizada: " + (resOpt.error != null ? "ERROR: " + resOpt.error : resOpt.salidas));

        boolean equivalentes = Objects.equals(resOrig.salidas, resOpt.salidas)
                && Objects.equals(resOrig.error, resOpt.error);
        System.out.println("Verificación de equivalencia: " + (equivalentes ? "OK (salidas idénticas)" : "ERROR (salidas diferentes)"));
        System.out.println("==========================================================\n");
    }

    private static int contarTemporales(List<Cuadruplo> lista) {
        Set<String> temps = new HashSet<>();
        for (Cuadruplo c : lista) {
            if (c.res != null && c.res.matches("t[0-9]+")) temps.add(c.res);
        }
        return temps.size();
    }

    private static int contarEtiquetas(List<Cuadruplo> lista) {
        int count = 0;
        for (Cuadruplo c : lista) {
            if ("Label".equals(c.op)) count++;
        }
        return count;
    }
}