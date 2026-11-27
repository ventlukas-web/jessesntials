package dev.jessentials.tools;

import java.util.Locale;

/**
 * Kleiner Rechner fuer Ausdruecke: + - * / % ^, Klammern, Kommazahlen und Kuerzel k/m/b (Tausend/Million/Milliarde).
 * Eigener rekursiver Parser.
 */
public final class Calc {
    private final String s;
    private int p;

    private Calc(String s) { this.s = s.replace(" ", "").replace(",", ".").replace("×", "*").replace("÷", "/"); }

    /** Ergebnis oder NaN bei Fehler. */
    public static double eval(String expr) {
        try {
            Calc c = new Calc(expr);
            double v = c.sum();
            return c.p == c.s.length() ? v : Double.NaN;
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    public static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "Fehler";
        if (v == Math.rint(v) && Math.abs(v) < 1e15) return String.format(Locale.ROOT, "%,d", (long) v).replace(',', '.');
        String t = String.format(Locale.ROOT, "%.6f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
        return t.replace('.', ',');
    }

    private boolean eat(char c) {
        if (p < s.length() && s.charAt(p) == c) { p++; return true; }
        return false;
    }

    private double sum() {
        double v = product();
        while (true) {
            if (eat('+')) v += product();
            else if (eat('-')) v -= product();
            else return v;
        }
    }

    private double product() {
        double v = power();
        while (true) {
            if (eat('*')) v *= power();
            else if (eat('/')) v /= power();
            else if (eat('%')) v %= power();
            else return v;
        }
    }

    private double power() {
        double b = unary();
        if (eat('^')) return Math.pow(b, power());
        return b;
    }

    private double unary() {
        if (eat('-')) return -unary();
        if (eat('+')) return unary();
        return atom();
    }

    private double atom() {
        double v;
        if (eat('(')) { v = sum(); eat(')'); }
        else if (s.startsWith("sqrt", p)) { p += 4; eat('('); v = Math.sqrt(sum()); eat(')'); }
        else {
            int st = p;
            while (p < s.length() && (Character.isDigit(s.charAt(p)) || s.charAt(p) == '.')) p++;
            if (st == p) throw new IllegalArgumentException("Zahl erwartet");
            v = Double.parseDouble(s.substring(st, p));
        }
        if (p < s.length()) {
            char c = Character.toLowerCase(s.charAt(p));
            if (c == 'k') { v *= 1e3; p++; } else if (c == 'm') { v *= 1e6; p++; } else if (c == 'b') { v *= 1e9; p++; }
        }
        return v;
    }
}
