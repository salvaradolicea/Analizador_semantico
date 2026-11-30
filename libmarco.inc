; ==========================================================
; LIBRERIA DE MACROS - PRESENTACION Y PANTALLA (8086)
; Compatible con TASM, MASM y emu8086
; ==========================================================

LIMPIAR_PANTALLA MACRO attr
    MOV AX, 0600h
    MOV BH, attr
    MOV CX, 0000h
    MOV DX, 184Fh
    INT 10h
    MOV AH, 02h
    MOV BH, 00h
    MOV DX, 0000h
    INT 10h
ENDM

POSICIONAR_CURSOR MACRO fila, col
    MOV AH, 02h
    MOV BH, 00h
    MOV DH, fila
    MOV DL, col
    INT 10h
ENDM

DIBUJAR_MARCO MACRO f1, c1, f2, c2, attr
    LOCAL ciclo_vertical
    ; Esquina superior izquierda
    POSICIONAR_CURSOR f1, c1
    MOV AH, 09h
    MOV AL, 201
    MOV BH, 00h
    MOV BL, attr
    MOV CX, 1
    INT 10h

    ; Borde horizontal superior
    POSICIONAR_CURSOR f1, c1+1
    MOV AH, 09h
    MOV AL, 205
    MOV BH, 00h
    MOV BL, attr
    MOV CX, c2-c1-1
    INT 10h

    ; Esquina superior derecha
    POSICIONAR_CURSOR f1, c2
    MOV AH, 09h
    MOV AL, 187
    MOV BH, 00h
    MOV BL, attr
    MOV CX, 1
    INT 10h

    ; Bordes verticales izquierdo y derecho
    MOV DH, f1+1
ciclo_vertical:
    PUSH DX
    MOV AH, 02h
    MOV BH, 00h
    MOV DL, c1
    INT 10h
    MOV AH, 09h
    MOV AL, 186
    MOV BH, 00h
    MOV BL, attr
    MOV CX, 1
    INT 10h

    POP DX
    PUSH DX
    MOV AH, 02h
    MOV BH, 00h
    MOV DL, c2
    INT 10h
    MOV AH, 09h
    MOV AL, 186
    MOV BH, 00h
    MOV BL, attr
    MOV CX, 1
    INT 10h

    POP DX
    INC DH
    CMP DH, f2
    JL ciclo_vertical

    ; Esquina inferior izquierda
    POSICIONAR_CURSOR f2, c1
    MOV AH, 09h
    MOV AL, 200
    MOV BH, 00h
    MOV BL, attr
    MOV CX, 1
    INT 10h

    ; Borde horizontal inferior
    POSICIONAR_CURSOR f2, c1+1
    MOV AH, 09h
    MOV AL, 205
    MOV BH, 00h
    MOV BL, attr
    MOV CX, c2-c1-1
    INT 10h

    ; Esquina inferior derecha
    POSICIONAR_CURSOR f2, c2
    MOV AH, 09h
    MOV AL, 188
    MOV BH, 00h
    MOV BL, attr
    MOV CX, 1
    INT 10h
ENDM

CENTRAR_TEXTO MACRO fila, etiqueta_msg, longitud
    POSICIONAR_CURSOR fila, (80-longitud)/2
    MOV AH, 09h
    LEA DX, etiqueta_msg
    INT 21h
ENDM

SALTO_LINEA MACRO
    MOV AH, 02h
    MOV DL, 13
    INT 21h
    MOV DL, 10
    INT 21h
ENDM

PAUSA MACRO
    MOV AH, 08h
    INT 21h
ENDM

