import java.util.*;

public class Optimizador {
    private static final int MAX_ITERACIONES = 50;

    public List<Cuadruplo> optimizar(List<Cuadruplo> originales) {
        List<Cuadruplo> actual = copiarLista(originales);
        if (actual.isEmpty()) return actual;

        boolean cambio = true;
        int iter = 0;

        while (cambio && iter < MAX_ITERACIONES) {
            cambio = false;
            iter++;

            // 1. Pasadas locales dentro de cada bloque básico
            GrafoFlujo cfgLocal = new GrafoFlujo(actual);
            if (aplicarPasadasLocales(cfgLocal)) {
                actual = cfgLocal.aplanar();
                cambio = true;
            }

            // 2. Optimizaciones de mirilla y código inalcanzable
            List<Cuadruplo> trasMirilla = aplicarMirilla(actual);
            if (!listasIguales(actual, trasMirilla)) {
                actual = trasMirilla;
                cambio = true;
            }

            // 3. Código muerto con análisis global de variables vivas
            List<Cuadruplo> trasDCE = eliminarCodigoMuertoGlobal(actual);
            if (!listasIguales(actual, trasDCE)) {
                actual = trasDCE;
                cambio = true;
            }
        }

        return actual;
    }

    // =========================================================================
    // 1. PASADAS LOCALES (Propagación, Plegado, Álgebra, Subexpresiones Comunes)
    // =========================================================================
    private boolean aplicarPasadasLocales(GrafoFlujo cfg) {
        boolean cambioGlobal = false;

        for (BloqueBasico bloque : cfg.getBloques()) {
            // var -> constante o variable copiada
            Map<String, String> env = new HashMap<>();
            // claveCanónicaExpr -> variable/temporal que guarda el resultado
            Map<String, String> expresiones = new HashMap<>();

            List<Cuadruplo> nuevas = new ArrayList<>();

            for (Cuadruplo c : bloque.instrucciones) {
                String op0 = c.op, a10 = c.arg1, a20 = c.arg2, r0 = c.res;

                // A. Propagación de constantes y copias en operandos leídos
                if (esOperadorBinario(c.op)) {
                    c.arg1 = propagar(c.arg1, env);
                    c.arg2 = propagar(c.arg2, env);
                } else if ("uminus".equals(c.op) || ":=".equals(c.op)
                        || "ifFalse".equals(c.op) || "print".equals(c.op)) {
                    c.arg1 = propagar(c.arg1, env);
                }

                // B. Plegado de constantes
                plegarConstantes(c);

                // C. Simplificación algebraica
                simplificarAlgebraicamente(c);

                // D. Subexpresiones comunes (CSE) con conmutatividad y uminus
                if (esOperadorBinario(c.op) || "uminus".equals(c.op)) {
                    String clave = claveExpresion(c);
                    if (expresiones.containsKey(clave)) {
                        String existente = expresiones.get(clave);
                        c.op = ":=";
                        c.arg1 = existente;
                        c.arg2 = null;
                    }
                }

                // Detectar cambios en la instrucción
                if (!Objects.equals(op0, c.op) || !Objects.equals(a10, c.arg1)
                        || !Objects.equals(a20, c.arg2) || !Objects.equals(r0, c.res)) {
                    cambioGlobal = true;
                }

                // Eliminar auto-asignación trivial (x := x)
                if (":=".equals(c.op) && c.res != null && c.res.equals(c.arg1)) {
                    cambioGlobal = true;
                    continue;
                }

                // E. Actualizar tablas al definir c.res
                if (defineVariable(c)) {
                    invalidarVariable(c.res, env, expresiones);

                    if (":=".equals(c.op)) {
                        env.put(c.res, c.arg1);
                    } else if (esOperadorBinario(c.op) || "uminus".equals(c.op)) {
                        // Registrar la subexpresión si c.res no sobreescribe sus propios operandos
                        boolean pisaOperando = c.res.equals(c.arg1) || c.res.equals(c.arg2);
                        if (!pisaOperando) {
                            expresiones.put(claveExpresion(c), c.res);
                        }
                    }
                }

                nuevas.add(c);
            }

            bloque.instrucciones = nuevas;
        }

        return cambioGlobal;
    }

    private String propagar(String operando, Map<String, String> env) {
        if (operando == null || esConstante(operando)) return operando;
        String actual = operando;
        Set<String> visitados = new HashSet<>();
        while (env.containsKey(actual) && visitados.add(actual)) {
            actual = env.get(actual);
        }
        return actual;
    }

    private void plegarConstantes(Cuadruplo c) {
        if ("uminus".equals(c.op) && esEntero(c.arg1)) {
            int val = -Integer.parseInt(c.arg1);
            c.op = ":=";
            c.arg1 = String.valueOf(val);
            c.arg2 = null;
            return;
        }

        if (esOperadorBinario(c.op) && esEntero(c.arg1) && esEntero(c.arg2)) {
            int v1 = Integer.parseInt(c.arg1);
            int v2 = Integer.parseInt(c.arg2);
            String resultado = null;

            switch (c.op) {
                case "+": resultado = String.valueOf(v1 + v2); break;
                case "-": resultado = String.valueOf(v1 - v2); break;
                case "*": resultado = String.valueOf(v1 * v2); break;
                case "/":
                    if (v2 == 0) return; // No plegar división por cero
                    resultado = String.valueOf(v1 / v2);
                    break;
                case "==": resultado = (v1 == v2) ? "verdadero" : "falso"; break;
                case "<":  resultado = (v1 < v2) ? "verdadero" : "falso"; break;
                case ">":  resultado = (v1 > v2) ? "verdadero" : "falso"; break;
            }

            if (resultado != null) {
                c.op = ":=";
                c.arg1 = resultado;
                c.arg2 = null;
            }
        }
    }

    private void simplificarAlgebraicamente(Cuadruplo c) {
        if (!esOperadorBinario(c.op)) return;

        switch (c.op) {
            case "+":
                if ("0".equals(c.arg2)) { convertirACopia(c, c.arg1); }
                else if ("0".equals(c.arg1)) { convertirACopia(c, c.arg2); }
                break;
            case "-":
                if ("0".equals(c.arg2)) { convertirACopia(c, c.arg1); }
                else if (c.arg1.equals(c.arg2)) { convertirACopia(c, "0"); }
                break;
            case "*":
                if ("1".equals(c.arg2)) { convertirACopia(c, c.arg1); }
                else if ("1".equals(c.arg1)) { convertirACopia(c, c.arg2); }
                else if ("0".equals(c.arg1) || "0".equals(c.arg2)) { convertirACopia(c, "0"); }
                break;
            case "/":
                if ("1".equals(c.arg2)) { convertirACopia(c, c.arg1); }
                // No se simplifica x/x ni 0/x por posible división entre cero en ejecución
                break;
            case "==":
                if (c.arg1.equals(c.arg2)) { convertirACopia(c, "verdadero"); }
                break;
            case "<":
            case ">":
                if (c.arg1.equals(c.arg2)) { convertirACopia(c, "falso"); }
                break;
        }
    }

    private void convertirACopia(Cuadruplo c, String valor) {
        c.op = ":=";
        c.arg1 = valor;
        c.arg2 = null;
    }

    private String claveExpresion(Cuadruplo c) {
        if ("uminus".equals(c.op)) {
            return "uminus|" + c.arg1;
        }
        String a1 = c.arg1;
        String a2 = c.arg2;
        if (esConmutativo(c.op) && a1.compareTo(a2) > 0) {
            String tmp = a1;
            a1 = a2;
            a2 = tmp;
        }
        return c.op + "|" + a1 + "|" + a2;
    }

    private void invalidarVariable(String var, Map<String, String> env, Map<String, String> expresiones) {
        env.remove(var);
        env.entrySet().removeIf(e -> var.equals(e.getValue()));

        expresiones.entrySet().removeIf(e -> {
            if (var.equals(e.getValue())) return true;
            String[] partes = e.getKey().split("\\|", -1);
            for (int i = 1; i < partes.length; i++) {
                if (var.equals(partes[i])) return true;
            }
            return false;
        });
    }

    // =========================================================================
    // 2. OPTIMIZACIÓN DE MIRILLA (Peephole)
    // =========================================================================
    private List<Cuadruplo> aplicarMirilla(List<Cuadruplo> lista) {
        List<Cuadruplo> res = copiarLista(lista);

        // 2.1 ifFalse con condición constante
        List<Cuadruplo> paso1 = new ArrayList<>();
        for (Cuadruplo c : res) {
            if ("ifFalse".equals(c.op)) {
                if ("verdadero".equals(c.arg1)) {
                    continue; // Nunca salta, se elimina
                } else if ("falso".equals(c.arg1)) {
                    paso1.add(new Cuadruplo("goto", null, null, c.res));
                    continue;
                }
            }
            paso1.add(c);
        }
        res = paso1;

        // 2.2 Salto a salto y etiquetas equivalentes consecutivas
        Map<String, String> redireccion = new HashMap<>();
        for (int i = 0; i < res.size() - 1; i++) {
            Cuadruplo actual = res.get(i);
            Cuadruplo sig = res.get(i + 1);
            if ("Label".equals(actual.op)) {
                if ("goto".equals(sig.op) && !actual.res.equals(sig.res)) {
                    redireccion.put(actual.res, sig.res);
                } else if ("Label".equals(sig.op) && !actual.res.equals(sig.res)) {
                    redireccion.put(actual.res, sig.res);
                }
            }
        }
        for (Cuadruplo c : res) {
            if ("goto".equals(c.op) || "ifFalse".equals(c.op)) {
                String destino = c.res;
                Set<String> visitados = new HashSet<>();
                while (redireccion.containsKey(destino) && visitados.add(destino)) {
                    destino = redireccion.get(destino);
                }
                c.res = destino;
            }
        }

        // 2.3 Saltos a la siguiente instrucción
        List<Cuadruplo> paso3 = new ArrayList<>();
        for (int i = 0; i < res.size(); i++) {
            Cuadruplo c = res.get(i);
            if ("goto".equals(c.op) || "ifFalse".equals(c.op)) {
                boolean saltaASiguiente = false;
                for (int j = i + 1; j < res.size() && "Label".equals(res.get(j).op); j++) {
                    if (c.res.equals(res.get(j).res)) {
                        saltaASiguiente = true;
                        break;
                    }
                }
                if (saltaASiguiente) continue;
            }
            paso3.add(c);
        }
        res = paso3;

        // 2.4 Código inalcanzable lineal (después de goto hasta un Label)
        List<Cuadruplo> paso4 = new ArrayList<>();
        boolean inalcanzable = false;
        for (Cuadruplo c : res) {
            if ("Label".equals(c.op)) {
                inalcanzable = false;
            }
            if (!inalcanzable) {
                paso4.add(c);
                if ("goto".equals(c.op)) {
                    inalcanzable = true;
                }
            }
        }
        res = paso4;

        // 2.5 Código inalcanzable por grafo de flujo (bloques desconectados de B0)
        GrafoFlujo cfg = new GrafoFlujo(res);
        Set<Integer> alcanzables = cfg.bloquesAlcanzables();
        List<Cuadruplo> paso5 = new ArrayList<>();
        for (BloqueBasico b : cfg.getBloques()) {
            if (alcanzables.contains(b.id)) {
                paso5.addAll(b.instrucciones);
            }
        }
        res = paso5;

        // 2.6 Etiquetas sin uso
        Set<String> etiquetasUsadas = new HashSet<>();
        for (Cuadruplo c : res) {
            if (("goto".equals(c.op) || "ifFalse".equals(c.op)) && c.res != null) {
                etiquetasUsadas.add(c.res);
            }
        }
        List<Cuadruplo> paso6 = new ArrayList<>();
        for (Cuadruplo c : res) {
            if ("Label".equals(c.op) && !etiquetasUsadas.contains(c.res)) {
                continue;
            }
            paso6.add(c);
        }

        return paso6;
    }

    // =========================================================================
    // 3. CÓDIGO MUERTO CON ANÁLISIS GLOBAL DE VARIABLES VIVAS
    // =========================================================================
    private List<Cuadruplo> eliminarCodigoMuertoGlobal(List<Cuadruplo> lista) {
        if (lista.isEmpty()) return lista;

        GrafoFlujo cfg = new GrafoFlujo(lista);
        List<BloqueBasico> bloques = cfg.getBloques();

        // Respaldo: si el programa no tiene ningún print, mantener vivas al salir
        // las variables de usuario (no temporales) para no vaciar pruebas sin impdig.
        boolean tienePrint = lista.stream().anyMatch(c -> "print".equals(c.op));
        Set<String> vivasSalidaGlobal = new HashSet<>();
        if (!tienePrint) {
            for (Cuadruplo c : lista) {
                if (defineVariable(c) && !esTemporal(c.res)) {
                    vivasSalidaGlobal.add(c.res);
                }
            }
        }

        // Paso 1: Calcular USE y DEF por bloque
        for (BloqueBasico b : bloques) {
            b.use.clear();
            b.def.clear();
            b.in.clear();
            b.out.clear();

            for (Cuadruplo c : b.instrucciones) {
                for (String leida : variablesLeidas(c)) {
                    if (!b.def.contains(leida)) {
                        b.use.add(leida);
                    }
                }
                if (defineVariable(c)) {
                    b.def.add(c.res);
                }
            }
        }

        // Paso 2: Punto fijo hacia atrás (IN y OUT)
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (int i = bloques.size() - 1; i >= 0; i--) {
                BloqueBasico b = bloques.get(i);

                Set<String> nuevoOut = new LinkedHashSet<>();
                if (b.sucesores.isEmpty()) {
                    nuevoOut.addAll(vivasSalidaGlobal);
                } else {
                    for (int sucId : b.sucesores) {
                        nuevoOut.addAll(bloques.get(sucId).in);
                    }
                }

                Set<String> nuevoIn = new LinkedHashSet<>(b.use);
                for (String v : nuevoOut) {
                    if (!b.def.contains(v)) {
                        nuevoIn.add(v);
                    }
                }

                if (!nuevoOut.equals(b.out) || !nuevoIn.equals(b.in)) {
                    b.out = nuevoOut;
                    b.in = nuevoIn;
                    cambio = true;
                }
            }
        }

        // Paso 3: Recorrer cada bloque hacia atrás eliminando definiciones muertas
        for (BloqueBasico b : bloques) {
            Set<String> vivas = new HashSet<>(b.out);
            List<Cuadruplo> conservadas = new ArrayList<>();

            for (int i = b.instrucciones.size() - 1; i >= 0; i--) {
                Cuadruplo c = b.instrucciones.get(i);
                boolean protegida = tieneEfectoSecundarioOPuedeFallar(c);

                if (!protegida && defineVariable(c) && !vivas.contains(c.res)) {
                    // Instrucción muerta: se omite
                    continue;
                }

                conservadas.add(c);

                if (defineVariable(c)) {
                    vivas.remove(c.res);
                }
                vivas.addAll(variablesLeidas(c));
            }

            Collections.reverse(conservadas);
            b.instrucciones = conservadas;
        }

        return cfg.aplanar();
    }

    private boolean tieneEfectoSecundarioOPuedeFallar(Cuadruplo c) {
        if ("print".equals(c.op) || "read".equals(c.op)
                || "Label".equals(c.op) || "goto".equals(c.op) || "ifFalse".equals(c.op)) {
            return true;
        }
        // Proteger divisiones cuyo divisor no sea constante distinta de cero
        if ("/".equals(c.op)) {
            if (!esEntero(c.arg2) || Integer.parseInt(c.arg2) == 0) {
                return true;
            }
        }
        return false;
    }

    private List<String> variablesLeidas(Cuadruplo c) {
        List<String> vars = new ArrayList<>();
        if (esOperadorBinario(c.op)) {
            if (esVariable(c.arg1)) vars.add(c.arg1);
            if (esVariable(c.arg2)) vars.add(c.arg2);
        } else if ("uminus".equals(c.op) || ":=".equals(c.op)
                || "ifFalse".equals(c.op) || "print".equals(c.op)) {
            if (esVariable(c.arg1)) vars.add(c.arg1);
        }
        return vars;
    }

    private boolean defineVariable(Cuadruplo c) {
        return c.res != null && (":=".equals(c.op) || "read".equals(c.op)
                || "uminus".equals(c.op) || esOperadorBinario(c.op));
    }

    // =========================================================================
    // UTILIDADES
    // =========================================================================
    private boolean esOperadorBinario(String op) {
        return "+".equals(op) || "-".equals(op) || "*".equals(op) || "/".equals(op)
                || "==".equals(op) || "<".equals(op) || ">".equals(op);
    }

    private boolean esConmutativo(String op) {
        return "+".equals(op) || "*".equals(op) || "==".equals(op);
    }

    private boolean esEntero(String s) {
        return s != null && s.matches("-?[0-9]+");
    }

    private boolean esBooleano(String s) {
        return "verdadero".equals(s) || "falso".equals(s);
    }

    private boolean esCadena(String s) {
        return s != null && s.startsWith("\"") && s.endsWith("\"");
    }

    private boolean esConstante(String s) {
        return esEntero(s) || esBooleano(s) || esCadena(s);
    }

    private boolean esVariable(String s) {
        return s != null && !esConstante(s);
    }

    private boolean esTemporal(String s) {
        return s != null && s.matches("t[0-9]+");
    }

    private List<Cuadruplo> copiarLista(List<Cuadruplo> lista) {
        List<Cuadruplo> copia = new ArrayList<>();
        for (Cuadruplo c : lista) copia.add(c.copiar());
        return copia;
    }

    private boolean listasIguales(List<Cuadruplo> a, List<Cuadruplo> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            Cuadruplo ca = a.get(i), cb = b.get(i);
            if (!Objects.equals(ca.op, cb.op) || !Objects.equals(ca.arg1, cb.arg1)
                    || !Objects.equals(ca.arg2, cb.arg2) || !Objects.equals(ca.res, cb.res)) {
                return false;
            }
        }
        return true;
    }
}