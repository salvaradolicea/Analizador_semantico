import java.util.*;

public class Main {

    public static void main(String[] args) {
        try {
            System.out.println("==========================================================");
            System.out.println("   COMPILADOR INTEGRADO - EJECUCIÓN DE TODAS LAS FASES    ");
            System.out.println("==========================================================\n");

            // ------------------------------------------------------------------
            // FASE 1: ANÁLISIS LÉXICO
            // ------------------------------------------------------------------
            List<String> programa = FileManager.leerArchivo("progfte.txt");
            StringBuilder sbAll = new StringBuilder();
            for (String l : programa) sbAll.append(l).append("\n");
            String todo = sbAll.toString();

            todo = todo.replaceAll("(?s)/\\*.*?\\*/", "");
            todo = todo.replaceAll("//.*(?=\\n)", "");

            String[] lineasLimpiasArr = todo.split("\\r?\\n");
            List<String> lineasLimpias = new ArrayList<>();
            for (String l : lineasLimpiasArr) {
                String t = l.replace("\t", " ").trim();
                if (!t.isEmpty()) lineasLimpias.add(t);
            }

            Lexer lexer = new Lexer();
            List<Token> tokens = lexer.analizar(lineasLimpias);

            StringBuilder depSb = new StringBuilder();
            for (int i = 0; i < lineasLimpias.size(); i++) {
                if (i > 0) depSb.append(' ');
                depSb.append(lineasLimpias.get(i));
            }
            FileManager.escribirArchivoDep("progfte.dep", Arrays.asList(depSb.toString()));

            String contenidoTok = generarArchivoTok(tokens, lexer.getErrores());
            FileManager.escribirArchivo("progfte.tok", Arrays.asList(contenidoTok.split("\\r?\\n")));

            if (!lexer.getErrores().isEmpty()) {
                System.out.println("[FASE 1 - ANÁLISIS LÉXICO] ERROR: Se encontraron "
                        + lexer.getErrores().size() + " error(es).");
                for (ErrorLexico err : lexer.getErrores()) {
                    err.mostrarError();
                }
                System.out.println("\nCompilación detenida. Corrige los errores léxicos en progfte.txt.");
                return;
            }
            System.out.println("[FASE 1 - ANÁLISIS LÉXICO] ÉXITO ("
                    + (tokens.size() - 1) + " tokens reconocidos). Reportes: progfte.dep, progfte.tok");

            // ------------------------------------------------------------------
            // FASES 2 y 3: TABLA DE SÍMBOLOS, ANÁLISIS SINTÁCTICO Y SEMÁNTICO
            // ------------------------------------------------------------------
            List<EntradaSimbolo> tablaSimbolos = construirTablaSimbolos(tokens);
            SymbolTable symTable = new SymbolTable();

            try {
                for (EntradaSimbolo e : tablaSimbolos) {
                    symTable.agregar(e.getNombre(), e);
                }
            } catch (RuntimeException ex) {
                System.out.println("[FASE 3 - ANÁLISIS SEMÁNTICO] ERROR: " + ex.getMessage());
                System.out.println("\nCompilación detenida. Corrige la declaración duplicada.");
                return;
            }

            String contenidoTab = generarArchivoTab(tablaSimbolos);
            FileManager.escribirArchivo("progfte.tab", Arrays.asList(contenidoTab.split("\\r?\\n")));

            Parser parser = new Parser(tokens, symTable);
            Nodo arbol;
            try {
                arbol = parser.parse();
            } catch (RuntimeException ex) {
                String msg = ex.getMessage() != null ? ex.getMessage() : ex.toString();
                if (msg.toUpperCase().contains("SEMÁNTICO")) {
                    System.out.println("[FASE 2 - ANÁLISIS SINTÁCTICO] ÉXITO (parcial hasta punto de falla)");
                    System.out.println("[FASE 3 - ANÁLISIS SEMÁNTICO] ERROR: " + msg);
                } else {
                    System.out.println("[FASE 2 - ANÁLISIS SINTÁCTICO] ERROR: " + msg);
                }
                System.out.println("\nCompilación detenida. Corrige el error indicado para continuar.");
                return;
            }

            System.out.println("[FASE 2 - ANÁLISIS SINTÁCTICO] ÉXITO (árbol sintáctico construido).");
            System.out.println("[FASE 3 - ANÁLISIS SEMÁNTICO] ÉXITO ("
                    + tablaSimbolos.size() + " símbolos validados). Reporte: progfte.tab");

            // ------------------------------------------------------------------
            // FASE 4: GENERACIÓN DE CÓDIGO INTERMEDIO
            // ------------------------------------------------------------------
            GeneradorCodigoIntermedio generador = new GeneradorCodigoIntermedio();
            generador.generar(arbol);
            List<Cuadruplo> cuadOriginales = generador.getCuadruplos();
            System.out.println("[FASE 4 - CÓDIGO INTERMEDIO] ÉXITO ("
                    + cuadOriginales.size() + " cuádruplos generados).");

            GeneradorCodigoIntermedio.imprimirCodigoTresDirecciones(
                    "CÓDIGO DE TRES DIRECCIONES (ORIGINAL)", cuadOriginales);
            GeneradorCodigoIntermedio.imprimirCuadruplos(
                    "CUÁDRUPLOS (ORIGINAL)", cuadOriginales);

            GrafoFlujo cfgOriginal = new GrafoFlujo(cuadOriginales);
            cfgOriginal.imprimirGrafo("GRAFO DE FLUJO (ORIGINAL)");

            // ------------------------------------------------------------------
            // FASE 5: OPTIMIZACIÓN DE CÓDIGO
            // ------------------------------------------------------------------
            Optimizador optimizador = new Optimizador();
            List<Cuadruplo> cuadOptimizados = optimizador.optimizar(cuadOriginales);
            System.out.println("[FASE 5 - OPTIMIZACIÓN] ÉXITO ("
                    + cuadOriginales.size() + " -> " + cuadOptimizados.size() + " cuádruplos).");

            GeneradorCodigoIntermedio.imprimirCodigoTresDirecciones(
                    "CÓDIGO DE TRES DIRECCIONES (OPTIMIZADO)", cuadOptimizados);
            GeneradorCodigoIntermedio.imprimirCuadruplos(
                    "CUÁDRUPLOS (OPTIMIZADO)", cuadOptimizados);

            GrafoFlujo cfgOptimizado = new GrafoFlujo(cuadOptimizados);
            cfgOptimizado.imprimirGrafo("GRAFO DE FLUJO (OPTIMIZADO)");

            // ------------------------------------------------------------------
            // FASE 6: GENERACIÓN DE CÓDIGO OBJETO (ALGORITMO 8.5) Y COSTOS
            // ------------------------------------------------------------------
            GeneradorCodigoObjeto genObjOriginal = new GeneradorCodigoObjeto(3);
            genObjOriginal.generar(cuadOriginales, symTable);

            GeneradorCodigoObjeto genObjOpt = new GeneradorCodigoObjeto(3);
            genObjOpt.generar(cuadOptimizados, symTable);

            String reporteObj = genObjOpt.formatearCodigoObjeto();
            String reporteCostos = genObjOpt.formatearTablaCostos();

            System.out.println("[FASE 6 - CÓDIGO OBJETO] ÉXITO ("
                    + genObjOpt.getCodigoObjeto().size() + " instrucciones, costo total: "
                    + genObjOpt.getCostoTotal() + " | costo sin optimizar: "
                    + genObjOriginal.getCostoTotal() + "). Reportes: progfte.cod, progfte.cos");

            System.out.println(reporteObj);
            System.out.println(reporteCostos);

            FileManager.escribirArchivo("progfte.cod", Arrays.asList(reporteObj.split("\\r?\\n")));
            FileManager.escribirArchivo("progfte.cos", Arrays.asList(reporteCostos.split("\\r?\\n")));

            // ------------------------------------------------------------------
            // FASE 7: GENERACIÓN DE CÓDIGO ENSAMBLADOR (.inc + .asm)
            // ------------------------------------------------------------------
            GeneradorEnsamblador genAsm = new GeneradorEnsamblador();
            String contenidoLib = genAsm.generarLibreriaMacros();
            String contenidoAsm = genAsm.generarAsm(cuadOptimizados, symTable);

            FileManager.escribirArchivo("libmarco.inc", Arrays.asList(contenidoLib.split("\\r?\\n", -1)));
            FileManager.escribirArchivo("progfte.asm", Arrays.asList(contenidoAsm.split("\\r?\\n", -1)));

            System.out.println("[FASE 7 - ENSAMBLADOR] ÉXITO. Archivos generados: libmarco.inc, progfte.asm");
            System.out.println("  -> Para generar el ejecutable (.exe) con TASM/TLINK:");
            System.out.println("     tasm progfte.asm");
            System.out.println("     tlink progfte.obj");
            System.out.println("     progfte.exe\n");

            // ------------------------------------------------------------------
            // VERIFICACIÓN CON INTÉRPRETE DE CUÁDRUPLOS E INTÉRPRETE DEL ÁRBOL
            // ------------------------------------------------------------------
            Scanner scCuad = new Scanner(System.in);
            InterpreteCuadruplos interpCuad = new InterpreteCuadruplos();
            InterpreteCuadruplos.ResultadoEjecucion resOrig =
                    interpCuad.ejecutar(cuadOriginales, symTable, null, scCuad);
            InterpreteCuadruplos.ResultadoEjecucion resOpt =
                    interpCuad.ejecutar(cuadOptimizados, symTable, resOrig.entradasUsadas, scCuad);

            InterpreteCuadruplos.imprimirReporteComparativo(
                    cuadOriginales, cuadOptimizados, cfgOriginal, cfgOptimizado, resOrig, resOpt);

            System.out.println("--------------------------------------");
            Interprete interprete = new Interprete();
            try {
                interprete.interpretar(arbol);
            } catch (RuntimeException e) {
                System.out.println("\nERROR DE EJECUCIÓN: " + e.getMessage());
            }

            System.out.println("--------------------------------------");
            System.out.println("\nÁRBOL SINTÁCTICO CON EXPRESIONES EVALUADAS:");
            imprimirArbol(arbol, 0);

        } catch (Exception e) {
            System.out.println("[ERROR CRÍTICO] " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static List<EntradaSimbolo> construirTablaSimbolos(List<Token> tokens) {
        List<EntradaSimbolo> tabla = new ArrayList<>();
        boolean dentroDecl = false;
        String tipoActual = "";
        int contador = 1;

        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (t.getTipo() == TokenType.DECL) {
                dentroDecl = true;
                continue;
            }
            if (t.getTipo() == TokenType.INICIO) break;

            if (dentroDecl && t.getTipo() == TokenType.TIPO) {
                tipoActual = t.getLexema();
                i++;
                while (i < tokens.size() && tokens.get(i).getTipo() != TokenType.PC) {
                    Token actual = tokens.get(i);
                    if (actual.getTipo() == TokenType.ID) {
                        tabla.add(new EntradaSimbolo(
                            contador++, actual.getLexema(), tipoActual,
                            valorInicialPorTipo(tipoActual), 300, actual.getLinea()
                        ));
                    }
                    i++;
                }
            }
        }
        return tabla;
    }

    private static String generarArchivoTab(List<EntradaSimbolo> tabla) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-5s | %-20s | %-12s | %-10s | %-6s | %s%n",
            "No.", "VARIABLE", "TIPO", "VALOR INIT", "REF", "LINEA"));
        sb.append("-".repeat(75)).append("\n");
        for (EntradaSimbolo e : tabla) {
            sb.append(String.format("%-5d | %-20s | %-12s | %-10s | %-6d | %d%n",
                e.getNumero(), e.getNombre(), e.getTipo(), e.getValorInicial(), e.getReferencia(), e.getLinea()));
        }
        return sb.toString();
    }

    private static String generarArchivoTok(List<Token> tokens, List<ErrorLexico> errores) {
        StringBuilder sb = new StringBuilder();
        for (Token t : tokens) sb.append(t.toString()).append("\n");
        if (!errores.isEmpty()) {
            sb.append("\nERRORES LEXICOS:\n");
            for (ErrorLexico err : errores) sb.append(err.toString()).append("\n");
        }
        return sb.toString();
    }

    private static String valorInicialPorTipo(String tipo) {
        switch (tipo) {
            case "int": return "0";
            case "cad": return "\"\"";
            case "booleano": return "falso";
            default: return "indefinido";
        }
    }

    public static void imprimirArbol(Nodo nodo, int nivel) {
        for (int i = 0; i < nivel; i++) System.out.print("  ");
        String extra = "";
        if (nodo.getValorEvaluado() != null) {
            extra = " [Evaluado: " + nodo.getValorEvaluado() + "]";
        }
        System.out.println(nodo.getValor() + extra);
        for (Nodo hijo : nodo.getHijos()) imprimirArbol(hijo, nivel + 1);
    }
}
