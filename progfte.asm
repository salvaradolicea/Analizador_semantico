; ==========================================================
; ARCHIVO GENERADO AUTOMATICAMENTE POR EL COMPILADOR
; ==========================================================
.MODEL SMALL
.STACK 200h

INCLUDE libmarco.inc

.DATA
    ; Mensajes de bienvenida y sistema
    msg_inst   DB 'INSTITUTO TECNOLOGICO DE CD. GUZMAN', '$'
    msg_mat    DB 'LENGUAJES Y AUTOMATAS II', '$'
    msg_tit    DB 'COMPILADOR - CODIGO OBJETO EN ENSAMBLADOR', '$'
    msg_bien   DB 'BIENVENIDO AL PROGRAMA EJECUTABLE', '$'
    msg_cont   DB 'Presione cualquier tecla para iniciar...', '$'
    msg_exec   DB '=== EJECUCION DEL PROGRAMA COMPILADO ===', 13, 10, '$'
    msg_fin    DB 13, 10, 'Ejecucion finalizada. Presione una tecla para salir...$'
    msg_prompt DB 'Ingrese valor entero: $'
    str_true   DB 'verdadero$'
    str_false  DB 'falso$'
    str_empty  DB '$'

    ; Literales de cadena del programa fuente
    str_1 DB 'Calculadora de Promedio Simple', '$'
    str_2 DB 'Cuantas calificaciones deseas promediar', '$'
    str_3 DB 'Ingresa una calificacion', '$'
    str_4 DB 'El promedio es', '$'

    ; Variables de usuario
    v_suma DW 0
    v_prom DW 0
    v_i DW 0
    v_calif DW 0
    v_n DW 0

    ; Variables temporales
    tmp_t1 DW 0
    tmp_t2 DW 0
    tmp_t3 DW 0
    tmp_t4 DW 0
    tmp_t5 DW 0

.CODE
MAIN PROC
    MOV AX, @DATA
    MOV DS, AX

    ; --- PANTALLA DE PRESENTACION ---
    LIMPIAR_PANTALLA 1Fh
    DIBUJAR_MARCO 2, 5, 21, 74, 1Eh
    CENTRAR_TEXTO 5,  msg_inst, 35
    CENTRAR_TEXTO 7,  msg_mat,  24
    CENTRAR_TEXTO 9,  msg_tit,  41
    CENTRAR_TEXTO 13, msg_bien, 33
    CENTRAR_TEXTO 18, msg_cont, 40
    PAUSA

    ; --- INICIO DEL PROGRAMA COMPILADO ---
    LIMPIAR_PANTALLA 07h
    MOV AH, 09h
    LEA DX, msg_exec
    INT 21h
    SALTO_LINEA

    ; print "Calculadora de Promedio Simple"
    LEA DX, str_1
    MOV AH, 09h
    INT 21h
    SALTO_LINEA
    ; print "Cuantas calificaciones deseas promediar"
    LEA DX, str_2
    MOV AH, 09h
    INT 21h
    SALTO_LINEA
    ; read n
    MOV AH, 09h
    LEA DX, msg_prompt
    INT 21h
    CALL LEER_ENTERO
    MOV v_n, AX
    ; suma = 0
    MOV AX, 0
    MOV v_suma, AX
    ; i = 0
    MOV AX, 0
    MOV v_i, AX
    ; t1 = n > 0
    MOV AX, v_n
    MOV BX, 0
    CMP AX, BX
    JG CMP_T_1
    MOV AX, 0
    JMP CMP_E_1
CMP_T_1:
    MOV AX, 1
CMP_E_1:
    MOV tmp_t1, AX
    ; ifFalse t1 goto L1
    MOV AX, tmp_t1
    CMP AX, 0
    JNE SKIP_2
    JMP ETQ_L1
SKIP_2:
    ; L2:
ETQ_L2:
    ; t2 = i < n
    MOV AX, v_i
    MOV BX, v_n
    CMP AX, BX
    JL CMP_T_3
    MOV AX, 0
    JMP CMP_E_3
CMP_T_3:
    MOV AX, 1
CMP_E_3:
    MOV tmp_t2, AX
    ; ifFalse t2 goto L3
    MOV AX, tmp_t2
    CMP AX, 0
    JNE SKIP_4
    JMP ETQ_L3
SKIP_4:
    ; print "Ingresa una calificacion"
    LEA DX, str_3
    MOV AH, 09h
    INT 21h
    SALTO_LINEA
    ; read calif
    MOV AH, 09h
    LEA DX, msg_prompt
    INT 21h
    CALL LEER_ENTERO
    MOV v_calif, AX
    ; t3 = suma + calif
    MOV AX, v_suma
    MOV BX, v_calif
    ADD AX, BX
    MOV tmp_t3, AX
    ; suma = t3
    MOV AX, tmp_t3
    MOV v_suma, AX
    ; t4 = i + 1
    MOV AX, v_i
    MOV BX, 1
    ADD AX, BX
    MOV tmp_t4, AX
    ; i = t4
    MOV AX, tmp_t4
    MOV v_i, AX
    ; goto L2
    JMP ETQ_L2
    ; L3:
ETQ_L3:
    ; t5 = suma * n
    MOV AX, v_suma
    MOV BX, v_n
    IMUL BX
    MOV tmp_t5, AX
    ; print "El promedio es"
    LEA DX, str_4
    MOV AH, 09h
    INT 21h
    SALTO_LINEA
    ; print t5
    MOV AX, tmp_t5
    CALL IMPRIMIR_ENTERO
    SALTO_LINEA
    ; L1:
ETQ_L1:

    ; --- FIN DEL PROGRAMA ---
    MOV AH, 09h
    LEA DX, msg_fin
    INT 21h
    PAUSA
    MOV AX, 4C00h
    INT 21h
MAIN ENDP

; ==========================================================
; RUTINAS AUXILIARES DE ENTRADA Y SALIDA
; ==========================================================

IMPRIMIR_ENTERO PROC
    PUSH AX
    PUSH BX
    PUSH CX
    PUSH DX
    CMP AX, 0
    JGE imp_positivo
    PUSH AX
    MOV DL, '-'
    MOV AH, 02h
    INT 21h
    POP AX
    NEG AX
imp_positivo:
    XOR CX, CX
    MOV BX, 10
imp_div:
    XOR DX, DX
    DIV BX
    PUSH DX
    INC CX
    CMP AX, 0
    JNE imp_div
imp_mostrar:
    POP DX
    ADD DL, '0'
    MOV AH, 02h
    INT 21h
    LOOP imp_mostrar
    POP DX
    POP CX
    POP BX
    POP AX
    RET
IMPRIMIR_ENTERO ENDP

IMPRIMIR_BOOL PROC
    PUSH DX
    CMP AX, 0
    JE bool_falso
    LEA DX, str_true
    JMP bool_imp
bool_falso:
    LEA DX, str_false
bool_imp:
    MOV AH, 09h
    INT 21h
    POP DX
    RET
IMPRIMIR_BOOL ENDP

LEER_ENTERO PROC
    PUSH BX
    PUSH CX
    PUSH DX
    PUSH SI
    XOR BX, BX
    XOR CX, CX
    XOR SI, SI
leer_ciclo:
    MOV AH, 01h
    INT 21h
    CMP AL, 13
    JE leer_fin
    CMP AL, '-'
    JNE leer_digito
    CMP CX, 0
    JNE leer_ciclo
    MOV SI, 1
    JMP leer_ciclo
leer_digito:
    CMP AL, '0'
    JB leer_ciclo
    CMP AL, '9'
    JA leer_ciclo
    SUB AL, '0'
    XOR AH, AH
    PUSH AX
    MOV AX, BX
    MOV DX, 10
    IMUL DX
    POP DX
    ADD AX, DX
    MOV BX, AX
    INC CX
    JMP leer_ciclo
leer_fin:
    SALTO_LINEA
    MOV AX, BX
    CMP SI, 1
    JNE leer_ok
    NEG AX
leer_ok:
    POP SI
    POP DX
    POP CX
    POP BX
    RET
LEER_ENTERO ENDP

END MAIN

