import java.util.*;

public class GeneradorCodigoObjeto {

    public static class InstruccionObjeto {
        public final String instruccion;
        public final String desarrollo;
        public final int costo;
        public final String descripcion;

        public InstruccionObjeto(String instruccion, String desarrollo, int costo, String descripcion) {
            this.instruccion = instruccion;
            this.desarrollo = desarrollo;
            this.costo = costo;
            this.descripcion = descripcion;
        }
    }

    private final int numRegistros;
    private final String[] registros;
    private final Map<String, Set<String>> regDesc = new LinkedHashMap<>();
    private final Map<String, Set<String>> addrDesc = new HashMap<>();
    private final List<InstruccionObjeto> codigoObjeto = new ArrayList<>();
    private SymbolTable symbolTable;

    public GeneradorCodigoObjeto() {
        this(3); // R0, R1, R2
    }

    public GeneradorCodigoObjeto(int numRegistros) {
        this.numRegistros = Math.max(2, numRegistros);
        this.registros = new String[this.numRegistros];
        for (int i = 0; i < this.numRegistros; i++) {
            this.registros[i] = "R" + i;
            this.regDesc.put(this.registros[i], new LinkedHashSet<>());
        }
    }

    public List<InstruccionObjeto> generar(List<Cuadruplo> cuadruplos, SymbolTable symTable) {
        this.codigoObjeto.clear();
        this.symbolTable = symTable;

        if (cuadruplos == null || cuadruplos.isEmpty()) {
            return codigoObjeto;
        }

        GrafoFlujo cfg = new GrafoFlujo(cuadruplos);
        calcularVariablesVivas(cfg);

        for (BloqueBasico bloque : cfg.getBloques()) {
            procesarBloque(bloque);
        }

        return codigoObjeto;
    }

    // =========================================================================
    // ANÁLISIS DE VARIABLES VIVAS EN EL GRAFO DE FLUJO
    // =========================================================================
    private void calcularVariablesVivas(GrafoFlujo cfg) {
        List<BloqueBasico> bloques = cfg.getBloques();

        // Variables declaradas por el usuario se consideran vivas al salir del programa
        // para garantizar que sus valores finales se almacenen en memoria (ST x, Rk).
        Set<String> vivasSalidaPrograma = new LinkedHashSet<>();
        if (symbolTable != null) {
            vivasSalidaPrograma.addAll(symbolTable.getTabla().keySet());
        }

        for (BloqueBasico b : bloques) {
            b.use.clear();
            b.def.clear();
            b.in.clear();
            b.out.clear();

            for (Cuadruplo c : b.instrucciones) {
                for (String v : variablesLeidas(c)) {
                    if (!b.def.contains(v)) b.use.add(v);
                }
                if (defineVariable(c)) {
                    b.def.add(c.res);
                }
            }
        }

        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (int i = bloques.size() - 1; i >= 0; i--) {
                BloqueBasico b = bloques.get(i);
                Set<String> nuevoOut = new LinkedHashSet<>();
                if (b.sucesores.isEmpty()) {
                    nuevoOut.addAll(vivasSalidaPrograma);
                } else {
                    for (int suc : b.sucesores) {
                        nuevoOut.addAll(bloques.get(suc).in);
                    }
                }

                Set<String> nuevoIn = new LinkedHashSet<>(b.use);
                for (String v : nuevoOut) {
                    if (!b.def.contains(v)) nuevoIn.add(v);
                }

                if (!nuevoOut.equals(b.out) || !nuevoIn.equals(b.in)) {
                    b.out = nuevoOut;
                    b.in = nuevoIn;
                    cambio = true;
                }
            }
        }
    }

    // =========================================================================
    // ALGORITMO 8.5 (AHO, PÁG. 526) POR BLOQUE BÁSICO
    // =========================================================================
    private void procesarBloque(BloqueBasico bloque) {
        reiniciarDescriptores(bloque);

        List<Cuadruplo> insts = bloque.instrucciones;
        int n = insts.size();

        // Calcular qué variables siguen vivas DESPUÉS de cada instrucción i
        @SuppressWarnings("unchecked")
        Set<String>[] vivasDespues = new Set[n];
        Set<String> vivas = new LinkedHashSet<>(bloque.out);
        for (int i = n - 1; i >= 0; i--) {
            vivasDespues[i] = new LinkedHashSet<>(vivas);
            Cuadruplo c = insts.get(i);
            if (defineVariable(c)) {
                vivas.remove(c.res);
            }
            vivas.addAll(variablesLeidas(c));
        }

        boolean yaVolcoSalida = false;

        for (int i = 0; i < n; i++) {
            Cuadruplo c = insts.get(i);
            Set<String> vivasPost = vivasDespues[i];

            switch (c.op) {
                case "Label":
                    emitir(c.res + ":", "Etiqueta " + c.res, 0,
                            "Marca destino de salto en el flujo de control.");
                    break;

                case "goto":
                    volcarVivasAlSalir(bloque.out);
                    yaVolcoSalida = true;
                    emitir("BR " + c.res, "PC = " + c.res, 2,
                            "Salto incondicional hacia la etiqueta " + c.res + ".");
                    break;

                case "ifFalse": {
                    String regCond;
                    if (esConstante(c.arg1)) {
                        regCond = obtenerRegistroParaOperando(c.arg1, Collections.emptySet(), vivasPost);
                    } else {
                        regCond = obtenerRegistroParaOperando(c.arg1, Collections.emptySet(), vivasPost);
                    }
                    volcarVivasAlSalir(bloque.out);
                    yaVolcoSalida = true;
                    emitir("BEQZ " + regCond + ", " + c.res,
                            "si " + regCond + " == 0 -> " + c.res, 2,
                            "Salta a " + c.res + " si la condición en " + regCond + " es falsa.");
                    break;
                }

                case "read":
                    eliminarDeTodosLosRegistros(c.res);
                    addrDesc.computeIfAbsent(c.res, k -> new LinkedHashSet<>()).clear();
                    addrDesc.get(c.res).add("MEM");
                    emitir("READ " + c.res, c.res + " = entrada", 2,
                            "Lee un valor de entrada y lo almacena en memoria (" + c.res + ").");
                    break;

                case "print":
                    generarPrint(c.arg1, vivasPost);
                    break;

                case ":=":
                    generarCopia(c.res, c.arg1, vivasPost);
                    break;

                case "uminus":
                    generarUnaria(c.res, c.arg1, vivasPost);
                    break;

                case "+":
                case "-":
                case "*":
                case "/":
                case "==":
                case "<":
                case ">":
                    generarBinaria(c.op, c.res, c.arg1, c.arg2, vivasPost);
                    break;

                default:
                    emitir("; OP NO SOPORTADA " + c.op, "-", 0, "Operación desconocida.");
                    break;
            }
        }

        if (!yaVolcoSalida) {
            volcarVivasAlSalir(bloque.out);
        }
    }

    private void generarCopia(String destino, String fuente, Set<String> vivasPost) {
        if (destino.equals(fuente)) return;

        if (esConstante(fuente)) {
            String rx = seleccionarRegistroDestino(destino, null, null, vivasPost);
            asegurarLibreParaEscritura(rx, destino, vivasPost);
            String lit = formatearConstante(fuente);
            emitir("LD " + rx + ", " + lit, rx + " = " + lit, 2,
                    "Carga la constante " + lit + " en " + rx + " para '" + destino + "'.");
            actualizarDescriptoresResultado(rx, destino);
            return;
        }

        // Algoritmo 8.5 para x = y: asegurar 'y' en registro Ry y asociar 'x' a Ry sin emitir otra instrucción
        String ry = obtenerRegistroParaOperando(fuente, Collections.emptySet(), vivasPost);

        // Quitar ubicación previa de destino
        eliminarDeTodosLosRegistros(destino);
        Set<String> locsDest = addrDesc.computeIfAbsent(destino, k -> new LinkedHashSet<>());
        locsDest.clear();
        locsDest.add(ry);
        regDesc.get(ry).add(destino);
    }

    private void generarUnaria(String destino, String arg1, Set<String> vivasPost) {
        String ry = obtenerRegistroParaOperando(arg1, Collections.emptySet(), vivasPost);
        String rx = seleccionarRegistroDestino(destino, arg1, ry, vivasPost);
        asegurarLibreParaEscritura(rx, destino, vivasPost);

        emitir("NEG " + rx + ", " + ry, rx + " = -" + ry, 1,
                "Niega aritméticamente el valor de " + ry + " en " + rx + " sin acceso a memoria.");
        actualizarDescriptoresResultado(rx, destino);
    }

    private void generarBinaria(String op, String destino, String arg1, String arg2, Set<String> vivasPost) {
        String mnemonico = mapearOperador(op);
        String descOp = descripcionOperador(op);

        // Si arg1 es constante y el operador es conmutativo con arg2 variable, intercambiar para evitar LD extra
        if (esConstante(arg1) && !esConstante(arg2) && esConmutativo(op)) {
            String tmp = arg1;
            arg1 = arg2;
            arg2 = tmp;
        }

        String ry = obtenerRegistroParaOperando(arg1, Collections.emptySet(), vivasPost);

        boolean arg2Inmediato = esConstanteNumericaOBool(arg2);
        String opZ;
        int costoInst;
        String descDetalle;

        if (arg2Inmediato) {
            opZ = formatearConstante(arg2);
            costoInst = 2; // 1 base + 1 constante inmediata
            descDetalle = descOp + " " + ry + " con la constante " + opZ + ".";
        } else {
            opZ = obtenerRegistroParaOperando(arg2, Collections.singleton(ry), vivasPost);
            costoInst = 1; // 1 base + 0 registros
            descDetalle = descOp + " " + ry + " y " + opZ + ", sin uso de memoria adicional.";
        }

        String rx = seleccionarRegistroDestino(destino, arg1, ry, vivasPost);
        asegurarLibreParaEscritura(rx, destino, vivasPost);

        emitir(mnemonico + " " + rx + ", " + ry + ", " + opZ,
                rx + " = " + ry + " " + op + " " + opZ,
                costoInst,
                descDetalle);

        actualizarDescriptoresResultado(rx, destino);
    }

    private void generarPrint(String arg1, Set<String> vivasPost) {
        if (esCadena(arg1) || esConstanteNumericaOBool(arg1)) {
            String lit = formatearConstante(arg1);
            emitir("OUT " + lit, "salida = " + lit, 2,
                    "Imprime directamente la constante " + lit + ".");
        } else {
            String r = obtenerRegistroParaOperando(arg1, Collections.emptySet(), vivasPost);
            emitir("OUT " + r, "salida = " + r, 1,
                    "Imprime el valor contenido en el registro " + r + " sin acceso a memoria.");
        }
    }

    // =========================================================================
    // FUNCIÓN getReg (SELECCIÓN Y DESALOJO DE REGISTROS)
    // =========================================================================
    private String obtenerRegistroParaOperando(String operando, Set<String> protegidos, Set<String> vivasPost) {
        if (!esConstante(operando)) {
            String existente = buscarRegistroCon(operando);
            if (existente != null) {
                return existente;
            }
        }

        String libre = buscarRegistroVacio(protegidos);
        String elegido = (libre != null) ? libre : elegirRegistroParaDesalojo(protegidos, vivasPost);
        desalojarRegistro(elegido, vivasPost);

        if (esConstante(operando)) {
            String lit = formatearConstante(operando);
            emitir("LD " + elegido + ", " + lit, elegido + " = " + lit, 2,
                    "Carga la constante " + lit + " en el registro " + elegido + ".");
        } else {
            emitir("LD " + elegido + ", " + operando, elegido + " = " + operando, 2,
                    "Asigna el valor de memoria (" + operando + ") a " + elegido + ".");
            regDesc.get(elegido).add(operando);
            addrDesc.computeIfAbsent(operando, k -> new LinkedHashSet<>()).add(elegido);
        }

        return elegido;
    }

    private String seleccionarRegistroDestino(String destino, String arg1, String ry, Set<String> vivasPost) {
        // 1. Si 'destino' ya está solo en un registro, reutilizarlo
        String regDest = buscarRegistroCon(destino);
        if (regDest != null && regDesc.get(regDest).size() == 1) {
            return regDest;
        }

        // 2. Si arg1 está en Ry, y todas las variables en Ry están respaldadas en MEM o mueren aquí,
        //    reutilizar Ry (comportamiento clásico de Aho Algoritmo 8.5).
        if (ry != null && puedeReutilizarseSinVolcado(ry, destino, vivasPost)) {
            return ry;
        }

        // 3. Buscar registro vacío
        String libre = buscarRegistroVacio(Collections.emptySet());
        if (libre != null) {
            return libre;
        }

        // 4. Desalojar el registro con menor costo de spill
        return elegirRegistroParaDesalojo(Collections.emptySet(), vivasPost);
    }

    private boolean puedeReutilizarseSinVolcado(String reg, String destino, Set<String> vivasPost) {
        for (String v : regDesc.get(reg)) {
            if (v.equals(destino)) continue;
            boolean enMem = estaEnMemoria(v);
            boolean viva = vivasPost.contains(v);
            if (!enMem && viva) {
                return false;
            }
        }
        return true;
    }

    private void asegurarLibreParaEscritura(String reg, String destino, Set<String> vivasPost) {
        List<String> actuales = new ArrayList<>(regDesc.get(reg));
        for (String v : actuales) {
            if (v.equals(destino)) continue;
            boolean enMem = estaEnMemoria(v);
            boolean viva = vivasPost.contains(v);
            if (!enMem && (viva || esVariableUsuario(v))) {
                emitir("ST " + v + ", " + reg, v + " = " + reg, 2,
                        "Guarda '" + v + "' en memoria antes de reutilizar " + reg + ".");
                addrDesc.computeIfAbsent(v, k -> new LinkedHashSet<>()).add("MEM");
            }
        }
    }

    private void actualizarDescriptoresResultado(String rx, String destino) {
        // Quitar rx de los descriptores de las variables que vivían ahí
        for (String v : new ArrayList<>(regDesc.get(rx))) {
            Set<String> locs = addrDesc.get(v);
            if (locs != null) locs.remove(rx);
        }
        regDesc.get(rx).clear();

        // Quitar 'destino' de cualquier otro registro
        eliminarDeTodosLosRegistros(destino);

        // Registrar que el valor actual de 'destino' vive únicamente en rx
        regDesc.get(rx).add(destino);
        Set<String> locsDest = addrDesc.computeIfAbsent(destino, k -> new LinkedHashSet<>());
        locsDest.clear();
        locsDest.add(rx);
    }

    private String elegirRegistroParaDesalojo(Set<String> protegidos, Set<String> vivasPost) {
        String mejorReg = null;
        int mejorScore = Integer.MAX_VALUE;

        for (String r : registros) {
            if (protegidos.contains(r)) continue;
            int score = 0;
            for (String v : regDesc.get(r)) {
                if (!estaEnMemoria(v) && (vivasPost.contains(v) || esVariableUsuario(v))) {
                    score += 2; // Requerirá emitir un ST
                } else {
                    score += 1;
                }
            }
            if (score < mejorScore) {
                mejorScore = score;
                mejorReg = r;
            }
        }
        return (mejorReg != null) ? mejorReg : registros[0];
    }

    private void desalojarRegistro(String reg, Set<String> vivasPost) {
        for (String v : new ArrayList<>(regDesc.get(reg))) {
            if (!estaEnMemoria(v) && (vivasPost.contains(v) || esVariableUsuario(v))) {
                emitir("ST " + v + ", " + reg, v + " = " + reg, 2,
                        "Almacena '" + v + "' en memoria al liberar el registro " + reg + ".");
                addrDesc.computeIfAbsent(v, k -> new LinkedHashSet<>()).add("MEM");
            }
            Set<String> locs = addrDesc.get(v);
            if (locs != null) locs.remove(reg);
        }
        regDesc.get(reg).clear();
    }

    private void volcarVivasAlSalir(Set<String> vivasSalida) {
        for (String r : registros) {
            for (String v : new ArrayList<>(regDesc.get(r))) {
                if (!estaEnMemoria(v) && (vivasSalida.contains(v) || esVariableUsuario(v))) {
                    emitir("ST " + v + ", " + r, v + " = " + r, 2,
                            "Almacena el resultado de una operación en la memoria (" + v + ").");
                    addrDesc.computeIfAbsent(v, k -> new LinkedHashSet<>()).add("MEM");
                }
            }
        }
    }

    // =========================================================================
    // UTILIDADES DE DESCRIPTORES
    // =========================================================================
    private void reiniciarDescriptores(BloqueBasico bloque) {
        for (String r : registros) {
            regDesc.get(r).clear();
        }
        addrDesc.clear();

        if (symbolTable != null) {
            for (String var : symbolTable.getTabla().keySet()) {
                Set<String> locs = new LinkedHashSet<>();
                locs.add("MEM");
                addrDesc.put(var, locs);
            }
        }
        for (String v : bloque.in) {
            addrDesc.computeIfAbsent(v, k -> new LinkedHashSet<>()).add("MEM");
        }
    }

    private String buscarRegistroCon(String var) {
        Set<String> locs = addrDesc.get(var);
        if (locs == null) return null;
        for (String loc : locs) {
            if (loc.startsWith("R")) return loc;
        }
        return null;
    }

    private String buscarRegistroVacio(Set<String> protegidos) {
        for (String r : registros) {
            if (!protegidos.contains(r) && regDesc.get(r).isEmpty()) {
                return r;
            }
        }
        return null;
    }

    private void eliminarDeTodosLosRegistros(String var) {
        for (String r : registros) {
            regDesc.get(r).remove(var);
        }
    }

    private boolean estaEnMemoria(String var) {
        Set<String> locs = addrDesc.get(var);
        return locs != null && locs.contains("MEM");
    }

    private boolean esVariableUsuario(String var) {
        return symbolTable != null && symbolTable.existe(var);
    }

    private void emitir(String inst, String desarrollo, int costo, String descripcion) {
        codigoObjeto.add(new InstruccionObjeto(inst, desarrollo, costo, descripcion));
    }

    // =========================================================================
    // AUXILIARES DE OPERADORES Y CONSTANTES
    // =========================================================================
    private String mapearOperador(String op) {
        switch (op) {
            case "+":  return "ADD";
            case "-":  return "SUB";
            case "*":  return "MUL";
            case "/":  return "DIV";
            case "==": return "SEQ";
            case "<":  return "SLT";
            case ">":  return "SGT";
            default:   return op;
        }
    }

    private String descripcionOperador(String op) {
        switch (op) {
            case "+":  return "Suma";
            case "-":  return "Resta";
            case "*":  return "Multiplica";
            case "/":  return "Divide";
            case "==": return "Compara igualdad entre";
            case "<":  return "Compara menor que entre";
            case ">":  return "Compara mayor que entre";
            default:   return "Opera";
        }
    }

    private boolean esConmutativo(String op) {
        return "+".equals(op) || "*".equals(op) || "==".equals(op);
    }

    private boolean esOperadorBinario(String op) {
        return "+".equals(op) || "-".equals(op) || "*".equals(op) || "/".equals(op)
                || "==".equals(op) || "<".equals(op) || ">".equals(op);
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

    private boolean esConstanteNumericaOBool(String s) {
        return esEntero(s) || esBooleano(s);
    }

    private boolean esConstante(String s) {
        return esEntero(s) || esBooleano(s) || esCadena(s);
    }

    private boolean esVariable(String s) {
        return s != null && !esConstante(s);
    }

    private String formatearConstante(String s) {
        if ("verdadero".equals(s)) return "#1";
        if ("falso".equals(s)) return "#0";
        if (esEntero(s)) return "#" + s;
        return s;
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
    // REPORTES DE SALIDA (CÓDIGO OBJETO + TABLA DE COSTOS AHO PÁG. 515)
    // =========================================================================
    public List<InstruccionObjeto> getCodigoObjeto() {
        return codigoObjeto;
    }

    public int getCostoTotal() {
        int total = 0;
        for (InstruccionObjeto inst : codigoObjeto) {
            total += inst.costo;
        }
        return total;
    }

    public String formatearCodigoObjeto() {
        StringBuilder sb = new StringBuilder();
        sb.append("--- CÓDIGO OBJETO (ALGORITMO 8.5, AHO) ---\n");
        if (codigoObjeto.isEmpty()) {
            sb.append("(Sin instrucciones)\n");
        } else {
            for (InstruccionObjeto inst : codigoObjeto) {
                sb.append(inst.instruccion).append("\n");
            }
        }
        sb.append("------------------------------------------\n");
        return sb.toString();
    }

    public String formatearTablaCostos() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n==================== TABLA DE COSTOS (AHO PÁG. 515) ====================\n");
        sb.append(String.format("%-22s | %-20s | %-6s | %s%n",
                "INSTRUCCIÓN", "DESARROLLO", "COSTO", "DESCRIPCIÓN"));
        sb.append("-".repeat(105)).append("\n");

        for (InstruccionObjeto inst : codigoObjeto) {
            sb.append(String.format("%-22s | %-20s | %-6d | %s%n",
                    inst.instruccion, inst.desarrollo, inst.costo, inst.descripcion));
        }

        sb.append("-".repeat(105)).append("\n");
        sb.append(String.format("%-22s | %-20s | %-6d | %s%n",
                "Costo total", codigoObjeto.size() + " instrucciones", getCostoTotal(),
                "Suma acumulada de costos del código objeto generado."));
        sb.append("=".repeat(105)).append("\n");
        return sb.toString();
    }
}