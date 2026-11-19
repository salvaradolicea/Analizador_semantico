public class Cuadruplo {
    public String op;
    public String arg1;
    public String arg2;
    public String res;

    public Cuadruplo(String op, String arg1, String arg2, String res) {
        this.op = op;
        this.arg1 = arg1;
        this.arg2 = arg2;
        this.res = res;
    }

    @Override
    public String toString() {
        return String.format("%-10s | %-10s | %-10s | %-10s", 
                op, 
                arg1 == null ? "-" : arg1, 
                arg2 == null ? "-" : arg2, 
                res == null ? "-" : res);
    }
    public Cuadruplo copiar() {
        return new Cuadruplo(op, arg1, arg2, res);
    }

    public String aTresDirecciones() {
        switch (op) {
            case "Label":   return res + ":";
            case "goto":    return "goto " + res;
            case "ifFalse": return "ifFalse " + arg1 + " goto " + res;
            case ":=":      return res + " = " + arg1;
            case "uminus":  return res + " = -" + arg1;
            case "print":   return "print " + arg1;
            case "read":    return "read " + res;
            default:        return res + " = " + arg1 + " " + op + " " + arg2;
        }
    }
}