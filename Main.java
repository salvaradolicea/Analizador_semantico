import java.util.*;

public class Main {

    public static void main(String[] args) {
        try {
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

            List<EntradaSimbolo> tablaSimbolos = construirTablaSimbolos(tokens);
            SymbolTable symTable = new SymbolTable();
            
            try {
                for (EntradaSimbolo e : tablaSimbolos) {
                    symTable.agregar(e.getNombre(), e);
                }
            } catch (RuntimeException ex) {
                System.out.println(ex.getMessage());
                return; 
            }

            String contenidoTab = generarArchivoTab(tablaSimbolos);
            FileManager.escribirArchivo("progfte.tab", Arrays.asList(contenidoTab.split("\n")));
            String contenidoTok = generarArchivoTok(tokens, lexer.getErrores());
            FileManager.escribirArchivo("progfte.tok", Arrays.asList(contenidoTok.split("\n")));

            Parser parser = new Parser(tokens, symTable);
            try {
                Nodo arbol = parser.parse();
                System.out.println("Análisis completado. Iniciando programa...\n");
                
                // --- INTEGRACIÓN DE CÓDIGO INTERMEDIO ---
               // --- CÓDIGO INTERMEDIO ORIGINAL ---
                GeneradorCodigoIntermedio generador = new GeneradorCodigoIntermedio();
                generador.generar(arbol);
                List<Cuadruplo> cuadOriginales = generador.getCuadruplos();

                GeneradorCodigoIntermedio.imprimirCodigoTresDirecciones("CÓDIGO DE TRES DIRECCIONES (ORIGINAL)", cuadOriginales);
                GeneradorCodigoIntermedio.imprimirCuadruplos("CUÁDRUPLOS (ORIGINAL)", cuadOriginales);

                GrafoFlujo cfgOriginal = new GrafoFlujo(cuadOriginales);
                cfgOriginal.imprimirGrafo("GRAFO DE FLUJO (ORIGINAL)");

                // --- OPTIMIZACIÓN DE CÓDIGO ---
                Optimizador optimizador = new Optimizador();
                List<Cuadruplo> cuadOptimizados = optimizador.optimizar(cuadOriginales);

                GeneradorCodigoIntermedio.imprimirCodigoTresDirecciones("CÓDIGO DE TRES DIRECCIONES (OPTIMIZADO)", cuadOptimizados);
                GeneradorCodigoIntermedio.imprimirCuadruplos("CUÁDRUPLOS (OPTIMIZADO)", cuadOptimizados);

                GrafoFlujo cfgOptimizado = new GrafoFlujo(cuadOptimizados);
                cfgOptimizado.imprimirGrafo("GRAFO DE FLUJO (OPTIMIZADO)");

                // --- VERIFICACIÓN CON INTÉRPRETE DE CUÁDRUPLOS ---
                Scanner scCuad = new Scanner(System.in);
                InterpreteCuadruplos interpCuad = new InterpreteCuadruplos();
                InterpreteCuadruplos.ResultadoEjecucion resOrig =
                        interpCuad.ejecutar(cuadOriginales, symTable, null, scCuad);
                InterpreteCuadruplos.ResultadoEjecucion resOpt =
                        interpCuad.ejecutar(cuadOptimizados, symTable, resOrig.entradasUsadas, scCuad);

                InterpreteCuadruplos.imprimirReporteComparativo(
                        cuadOriginales, cuadOptimizados, cfgOriginal, cfgOptimizado, resOrig, resOpt);
                // ----------------------------------------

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
                System.out.println(e.getMessage());
            }

        } catch (Exception e) {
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