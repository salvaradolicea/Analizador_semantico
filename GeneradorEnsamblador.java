import java.util.*;

public class GeneradorEnsamblador {

    private final Map<String, String> tipos = new HashMap<>();
    private final Map<String, String> literalesCadena = new LinkedHashMap<>();
    private final Set<String> temporales = new LinkedHashSet<>();
    private int contadorCadenas = 1;
    private int contadorInterno = 1;

    /**
     * Genera la librería de macros (libmarco.inc) requerida para el marco,
     * centrado de texto y control de pantalla en ensamblador 8086.
     */
    public String generarLibreriaMacros() {
        StringBuilder sb = new StringBuilder();
        sb.append("; ==========================================================\n");
        sb.append("; LIBRERIA DE MACROS - PRESENTACION Y PANTALLA (8086)\n");
        sb.append("; Compatible con TASM, MASM y emu8086\n");
        sb.append("; ==========================================================\n\n");

        sb.append("LIMPIAR_PANTALLA MACRO attr\n");
        sb.append("    MOV AX, 0600h\n");
        sb.append("    MOV BH, attr\n");
        sb.append("    MOV CX, 0000h\n");
        sb.append("    MOV DX, 184Fh\n");
        sb.append("    INT 10h\n");
        sb.append("    MOV AH, 02h\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV DX, 0000h\n");
        sb.append("    INT 10h\n");
        sb.append("ENDM\n\n");

        sb.append("POSICIONAR_CURSOR MACRO fila, col\n");
        sb.append("    MOV AH, 02h\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV DH, fila\n");
        sb.append("    MOV DL, col\n");
        sb.append("    INT 10h\n");
        sb.append("ENDM\n\n");

        sb.append("DIBUJAR_MARCO MACRO f1, c1, f2, c2, attr\n");
        sb.append("    LOCAL ciclo_vertical\n");
        sb.append("    ; Esquina superior izquierda\n");
        sb.append("    POSICIONAR_CURSOR f1, c1\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 201\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, 1\n");
        sb.append("    INT 10h\n\n");

        sb.append("    ; Borde horizontal superior\n");
        sb.append("    POSICIONAR_CURSOR f1, c1+1\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 205\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, c2-c1-1\n");
        sb.append("    INT 10h\n\n");

        sb.append("    ; Esquina superior derecha\n");
        sb.append("    POSICIONAR_CURSOR f1, c2\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 187\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, 1\n");
        sb.append("    INT 10h\n\n");

        sb.append("    ; Bordes verticales izquierdo y derecho\n");
        sb.append("    MOV DH, f1+1\n");
        sb.append("ciclo_vertical:\n");
        sb.append("    PUSH DX\n");
        sb.append("    MOV AH, 02h\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV DL, c1\n");
        sb.append("    INT 10h\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 186\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, 1\n");
        sb.append("    INT 10h\n\n");

        sb.append("    POP DX\n");
        sb.append("    PUSH DX\n");
        sb.append("    MOV AH, 02h\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV DL, c2\n");
        sb.append("    INT 10h\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 186\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, 1\n");
        sb.append("    INT 10h\n\n");

        sb.append("    POP DX\n");
        sb.append("    INC DH\n");
        sb.append("    CMP DH, f2\n");
        sb.append("    JL ciclo_vertical\n\n");

        sb.append("    ; Esquina inferior izquierda\n");
        sb.append("    POSICIONAR_CURSOR f2, c1\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 200\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, 1\n");
        sb.append("    INT 10h\n\n");

        sb.append("    ; Borde horizontal inferior\n");
        sb.append("    POSICIONAR_CURSOR f2, c1+1\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 205\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, c2-c1-1\n");
        sb.append("    INT 10h\n\n");

        sb.append("    ; Esquina inferior derecha\n");
        sb.append("    POSICIONAR_CURSOR f2, c2\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    MOV AL, 188\n");
        sb.append("    MOV BH, 00h\n");
        sb.append("    MOV BL, attr\n");
        sb.append("    MOV CX, 1\n");
        sb.append("    INT 10h\n");
        sb.append("ENDM\n\n");

        sb.append("CENTRAR_TEXTO MACRO fila, etiqueta_msg, longitud\n");
        sb.append("    POSICIONAR_CURSOR fila, (80-longitud)/2\n");
        sb.append("    MOV AH, 09h\n");
        sb.append("    LEA DX, etiqueta_msg\n");
        sb.append("    INT 21h\n");
        sb.append("ENDM\n\n");

        sb.append("SALTO_LINEA MACRO\n");
        sb.append("    MOV AH, 02h\n");
        sb.append("    MOV DL, 13\n");
        sb.append("    INT 21h\n");
        sb.append("    MOV DL, 10\n");
        sb.append("    INT 21h\n");
        sb.append("ENDM\n\n");

        sb.append("PAUSA MACRO\n");
        sb.append("    MOV AH, 08h\n");
        sb.append("    INT 21h\n");
        sb.append("ENDM\n");

        return sb.toString();
    }
    /**
     * Genera el archivo ensamblador completo (progfte.asm) a partir de los
     * cuádruplos optimizados y la tabla de símbolos.
     */
    public String generarAsm(List<Cuadruplo> cuadruplos, SymbolTable symTable) {
        tipos.clear();
        literalesCadena.clear();
        temporales.clear();
        contadorCadenas = 1;
        contadorInterno = 1;

        // 1. Registrar tipos desde la tabla de símbolos
        if (symTable != null) {
            for (EntradaSimbolo e : symTable.getTabla().values()) {
                tipos.put(e.getNombre(), e.getTipo());
            }
        }

        // 2. Descubrir temporales, tipos inferidos y literales de cadena
        for (Cuadruplo c : cuadruplos) {
            registrarSiCadena(c.arg1);
            registrarSiCadena(c.arg2);

            if (c.res != null && esTemporal(c.res)) {
                temporales.add(c.res);
                if ("==".equals(c.op) || "<".equals(c.op) || ">".equals(c.op)) {
                    tipos.put(c.res, "booleano");
                } else if (":=".equals(c.op)) {
                    tipos.put(c.res, inferirTipo(c.arg1));
                } else {
                    tipos.put(c.res, "int");
                }
            }
        }

        // Textos de la pantalla de presentación (ASCII plano para DOSBox)
        String tInst = "INSTITUTO TECNOLOGICO DE CD. GUZMAN";
        String tMat  = "LENGUAJES Y AUTOMATAS II";
        String tTit  = "COMPILADOR - CODIGO OBJETO EN ENSAMBLADOR";
        String tBien = "BIENVENIDO AL PROGRAMA EJECUTABLE";
        String tCont = "Presione cualquier tecla para iniciar...";

        StringBuilder asm = new StringBuilder();
        asm.append("; ==========================================================\n");
        asm.append("; ARCHIVO GENERADO AUTOMATICAMENTE POR EL COMPILADOR\n");
        asm.append("; ==========================================================\n");
        asm.append(".MODEL SMALL\n");
        asm.append(".STACK 200h\n\n");
        asm.append("INCLUDE libmarco.inc\n\n");

        // -------------------- SEGMENTO DE DATOS --------------------
        asm.append(".DATA\n");
        asm.append("    ; Mensajes de bienvenida y sistema\n");
        asm.append("    msg_inst   DB '").append(tInst).append("', '$'\n");
        asm.append("    msg_mat    DB '").append(tMat).append("', '$'\n");
        asm.append("    msg_tit    DB '").append(tTit).append("', '$'\n");
        asm.append("    msg_bien   DB '").append(tBien).append("', '$'\n");
        asm.append("    msg_cont   DB '").append(tCont).append("', '$'\n");
        asm.append("    msg_exec   DB '=== EJECUCION DEL PROGRAMA COMPILADO ===', 13, 10, '$'\n");
        asm.append("    msg_fin    DB 13, 10, 'Ejecucion finalizada. Presione una tecla para salir...$'\n");
        asm.append("    msg_prompt DB 'Ingrese valor entero: $'\n");
        asm.append("    str_true   DB 'verdadero$'\n");
        asm.append("    str_false  DB 'falso$'\n");
        asm.append("    str_empty  DB '$'\n\n");

        // Literales de cadena del programa fuente
        if (!literalesCadena.isEmpty()) {
            asm.append("    ; Literales de cadena del programa fuente\n");
            for (Map.Entry<String, String> entry : literalesCadena.entrySet()) {
                String limpia = sanitizarCadenaAsm(entry.getKey());
                asm.append("    ").append(entry.getValue())
                   .append(" DB '").append(limpia).append("', '$'\n");
            }
            asm.append("\n");
        }

        // Variables de la tabla de símbolos
        asm.append("    ; Variables de usuario\n");
        if (symTable != null) {
            for (EntradaSimbolo e : symTable.getTabla().values()) {
                String nombreAsm = nombreVariable(e.getNombre());
                if ("cad".equals(e.getTipo())) {
                    asm.append("    ").append(nombreAsm).append(" DW OFFSET str_empty\n");
                } else {
                    asm.append("    ").append(nombreAsm).append(" DW 0\n");
                }
            }
        }

        // Temporales
        if (!temporales.isEmpty()) {
            asm.append("\n    ; Variables temporales\n");
            for (String t : temporales) {
                asm.append("    ").append(nombreVariable(t)).append(" DW 0\n");
            }
        }

        // -------------------- SEGMENTO DE CÓDIGO --------------------
        asm.append("\n.CODE\n");
        asm.append("MAIN PROC\n");
        asm.append("    MOV AX, @DATA\n");
        asm.append("    MOV DS, AX\n\n");

        // Pantalla de bienvenida con macro de marcos y centrado
        asm.append("    ; --- PANTALLA DE PRESENTACION ---\n");
        asm.append("    LIMPIAR_PANTALLA 1Fh\n");
        asm.append("    DIBUJAR_MARCO 2, 5, 21, 74, 1Eh\n");
        asm.append("    CENTRAR_TEXTO 5,  msg_inst, ").append(tInst.length()).append("\n");
        asm.append("    CENTRAR_TEXTO 7,  msg_mat,  ").append(tMat.length()).append("\n");
        asm.append("    CENTRAR_TEXTO 9,  msg_tit,  ").append(tTit.length()).append("\n");
        asm.append("    CENTRAR_TEXTO 13, msg_bien, ").append(tBien.length()).append("\n");
        asm.append("    CENTRAR_TEXTO 18, msg_cont, ").append(tCont.length()).append("\n");
        asm.append("    PAUSA\n\n");

        // Limpiar para la ejecución del programa compilado
        asm.append("    ; --- INICIO DEL PROGRAMA COMPILADO ---\n");
        asm.append("    LIMPIAR_PANTALLA 07h\n");
        asm.append("    MOV AH, 09h\n");
        asm.append("    LEA DX, msg_exec\n");
        asm.append("    INT 21h\n");
        asm.append("    SALTO_LINEA\n\n");

        // Traducción de cuádruplos optimizados
        for (Cuadruplo c : cuadruplos) {
            asm.append("    ; ").append(c.aTresDirecciones()).append("\n");
            traducirCuadruplo(c, asm);
        }

        // Cierre limpio
        asm.append("\n    ; --- FIN DEL PROGRAMA ---\n");
        asm.append("    MOV AH, 09h\n");
        asm.append("    LEA DX, msg_fin\n");
        asm.append("    INT 21h\n");
        asm.append("    PAUSA\n");
        asm.append("    MOV AX, 4C00h\n");
        asm.append("    INT 21h\n");
        asm.append("MAIN ENDP\n\n");

        // Rutinas auxiliares de entrada/salida
        agregarRutinasAuxiliares(asm);

        asm.append("END MAIN\n");
        return asm.toString();
    }

    private void traducirCuadruplo(Cuadruplo c, StringBuilder asm) {
        switch (c.op) {
            case "Label":
                asm.append("ETQ_").append(c.res).append(":\n");
                break;

            case "goto":
                asm.append("    JMP ETQ_").append(c.res).append("\n");
                break;

            case "ifFalse": {
                String skip = "SKIP_" + (contadorInterno++);
                cargarEnRegistro(c.arg1, "AX", asm);
                asm.append("    CMP AX, 0\n");
                asm.append("    JNE ").append(skip).append("\n");
                asm.append("    JMP ETQ_").append(c.res).append("\n");
                asm.append(skip).append(":\n");
                break;
            }

            case ":=":
                cargarEnRegistro(c.arg1, "AX", asm);
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;

            case "uminus":
                cargarEnRegistro(c.arg1, "AX", asm);
                asm.append("    NEG AX\n");
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;

            case "+":
                cargarEnRegistro(c.arg1, "AX", asm);
                cargarEnRegistro(c.arg2, "BX", asm);
                asm.append("    ADD AX, BX\n");
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;

            case "-":
                cargarEnRegistro(c.arg1, "AX", asm);
                cargarEnRegistro(c.arg2, "BX", asm);
                asm.append("    SUB AX, BX\n");
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;

            case "*":
                cargarEnRegistro(c.arg1, "AX", asm);
                cargarEnRegistro(c.arg2, "BX", asm);
                asm.append("    IMUL BX\n");
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;

            case "/":
                cargarEnRegistro(c.arg1, "AX", asm);
                asm.append("    CWD\n");
                cargarEnRegistro(c.arg2, "BX", asm);
                asm.append("    IDIV BX\n");
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;

            case "==":
            case "<":
            case ">": {
                int id = contadorInterno++;
                String lblTrue = "CMP_T_" + id;
                String lblEnd  = "CMP_E_" + id;
                String salto   = "==".equals(c.op) ? "JE" : ("<".equals(c.op) ? "JL" : "JG");

                cargarEnRegistro(c.arg1, "AX", asm);
                cargarEnRegistro(c.arg2, "BX", asm);
                asm.append("    CMP AX, BX\n");
                asm.append("    ").append(salto).append(" ").append(lblTrue).append("\n");
                asm.append("    MOV AX, 0\n");
                asm.append("    JMP ").append(lblEnd).append("\n");
                asm.append(lblTrue).append(":\n");
                asm.append("    MOV AX, 1\n");
                asm.append(lblEnd).append(":\n");
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;
            }

            case "read":
                asm.append("    MOV AH, 09h\n");
                asm.append("    LEA DX, msg_prompt\n");
                asm.append("    INT 21h\n");
                asm.append("    CALL LEER_ENTERO\n");
                asm.append("    MOV ").append(nombreVariable(c.res)).append(", AX\n");
                break;

            case "print": {
                String tipo = inferirTipo(c.arg1);
                if ("cad".equals(tipo)) {
                    if (esCadena(c.arg1)) {
                        asm.append("    LEA DX, ").append(literalesCadena.get(c.arg1)).append("\n");
                    } else {
                        asm.append("    MOV DX, ").append(nombreVariable(c.arg1)).append("\n");
                    }
                    asm.append("    MOV AH, 09h\n");
                    asm.append("    INT 21h\n");
                    asm.append("    SALTO_LINEA\n");
                } else if ("booleano".equals(tipo)) {
                    cargarEnRegistro(c.arg1, "AX", asm);
                    asm.append("    CALL IMPRIMIR_BOOL\n");
                    asm.append("    SALTO_LINEA\n");
                } else {
                    cargarEnRegistro(c.arg1, "AX", asm);
                    asm.append("    CALL IMPRIMIR_ENTERO\n");
                    asm.append("    SALTO_LINEA\n");
                }
                break;
            }
        }
    }

    private void cargarEnRegistro(String operando, String reg, StringBuilder asm) {
        if (esEntero(operando)) {
            asm.append("    MOV ").append(reg).append(", ").append(operando).append("\n");
        } else if ("verdadero".equals(operando)) {
            asm.append("    MOV ").append(reg).append(", 1\n");
        } else if ("falso".equals(operando)) {
            asm.append("    MOV ").append(reg).append(", 0\n");
        } else if (esCadena(operando)) {
            asm.append("    MOV ").append(reg).append(", OFFSET ")
               .append(literalesCadena.get(operando)).append("\n");
        } else {
            asm.append("    MOV ").append(reg).append(", ")
               .append(nombreVariable(operando)).append("\n");
        }
    }

    private void agregarRutinasAuxiliares(StringBuilder asm) {
        asm.append("; ==========================================================\n");
        asm.append("; RUTINAS AUXILIARES DE ENTRADA Y SALIDA\n");
        asm.append("; ==========================================================\n\n");

        // IMPRIMIR_ENTERO (valor con signo en AX)
        asm.append("IMPRIMIR_ENTERO PROC\n");
        asm.append("    PUSH AX\n");
        asm.append("    PUSH BX\n");
        asm.append("    PUSH CX\n");
        asm.append("    PUSH DX\n");
        asm.append("    CMP AX, 0\n");
        asm.append("    JGE imp_positivo\n");
        asm.append("    PUSH AX\n");
        asm.append("    MOV DL, '-'\n");
        asm.append("    MOV AH, 02h\n");
        asm.append("    INT 21h\n");
        asm.append("    POP AX\n");
        asm.append("    NEG AX\n");
        asm.append("imp_positivo:\n");
        asm.append("    XOR CX, CX\n");
        asm.append("    MOV BX, 10\n");
        asm.append("imp_div:\n");
        asm.append("    XOR DX, DX\n");
        asm.append("    DIV BX\n");
        asm.append("    PUSH DX\n");
        asm.append("    INC CX\n");
        asm.append("    CMP AX, 0\n");
        asm.append("    JNE imp_div\n");
        asm.append("imp_mostrar:\n");
        asm.append("    POP DX\n");
        asm.append("    ADD DL, '0'\n");
        asm.append("    MOV AH, 02h\n");
        asm.append("    INT 21h\n");
        asm.append("    LOOP imp_mostrar\n");
        asm.append("    POP DX\n");
        asm.append("    POP CX\n");
        asm.append("    POP BX\n");
        asm.append("    POP AX\n");
        asm.append("    RET\n");
        asm.append("IMPRIMIR_ENTERO ENDP\n\n");

        // IMPRIMIR_BOOL (0 = falso, distinto de 0 = verdadero, en AX)
        asm.append("IMPRIMIR_BOOL PROC\n");
        asm.append("    PUSH DX\n");
        asm.append("    CMP AX, 0\n");
        asm.append("    JE bool_falso\n");
        asm.append("    LEA DX, str_true\n");
        asm.append("    JMP bool_imp\n");
        asm.append("bool_falso:\n");
        asm.append("    LEA DX, str_false\n");
        asm.append("bool_imp:\n");
        asm.append("    MOV AH, 09h\n");
        asm.append("    INT 21h\n");
        asm.append("    POP DX\n");
        asm.append("    RET\n");
        asm.append("IMPRIMIR_BOOL ENDP\n\n");

        // LEER_ENTERO (retorna entero con signo en AX)
        asm.append("LEER_ENTERO PROC\n");
        asm.append("    PUSH BX\n");
        asm.append("    PUSH CX\n");
        asm.append("    PUSH DX\n");
        asm.append("    PUSH SI\n");
        asm.append("    XOR BX, BX\n");
        asm.append("    XOR CX, CX\n");
        asm.append("    XOR SI, SI\n");
        asm.append("leer_ciclo:\n");
        asm.append("    MOV AH, 01h\n");
        asm.append("    INT 21h\n");
        asm.append("    CMP AL, 13\n");
        asm.append("    JE leer_fin\n");
        asm.append("    CMP AL, '-'\n");
        asm.append("    JNE leer_digito\n");
        asm.append("    CMP CX, 0\n");
        asm.append("    JNE leer_ciclo\n");
        asm.append("    MOV SI, 1\n");
        asm.append("    JMP leer_ciclo\n");
        asm.append("leer_digito:\n");
        asm.append("    CMP AL, '0'\n");
        asm.append("    JB leer_ciclo\n");
        asm.append("    CMP AL, '9'\n");
        asm.append("    JA leer_ciclo\n");
        asm.append("    SUB AL, '0'\n");
        asm.append("    XOR AH, AH\n");
        asm.append("    PUSH AX\n");
        asm.append("    MOV AX, BX\n");
        asm.append("    MOV DX, 10\n");
        asm.append("    IMUL DX\n");
        asm.append("    POP DX\n");
        asm.append("    ADD AX, DX\n");
        asm.append("    MOV BX, AX\n");
        asm.append("    INC CX\n");
        asm.append("    JMP leer_ciclo\n");
        asm.append("leer_fin:\n");
        asm.append("    SALTO_LINEA\n");
        asm.append("    MOV AX, BX\n");
        asm.append("    CMP SI, 1\n");
        asm.append("    JNE leer_ok\n");
        asm.append("    NEG AX\n");
        asm.append("leer_ok:\n");
        asm.append("    POP SI\n");
        asm.append("    POP DX\n");
        asm.append("    POP CX\n");
        asm.append("    POP BX\n");
        asm.append("    RET\n");
        asm.append("LEER_ENTERO ENDP\n\n");
    }

    private void registrarSiCadena(String op) {
        if (esCadena(op) && !literalesCadena.containsKey(op)) {
            literalesCadena.put(op, "str_" + (contadorCadenas++));
        }
    }

    private String inferirTipo(String op) {
        if (op == null) return "int";
        if (esCadena(op)) return "cad";
        if ("verdadero".equals(op) || "falso".equals(op)) return "booleano";
        if (esEntero(op)) return "int";
        return tipos.getOrDefault(op, "int");
    }

    private String nombreVariable(String nombre) {
        return esTemporal(nombre) ? "tmp_" + nombre : "v_" + nombre;
    }

    private boolean esTemporal(String s) {
        return s != null && s.matches("t[0-9]+");
    }

    private boolean esEntero(String s) {
        return s != null && s.matches("-?[0-9]+");
    }

    private boolean esCadena(String s) {
        return s != null && s.startsWith("\"") && s.endsWith("\"");
    }

    private String sanitizarCadenaAsm(String literal) {
        String contenido = literal.substring(1, literal.length() - 1);
        return contenido.replace("'", " ").replace("$", "S");
    }
}