package com.clubdeportivo.utils;

public final class RutUtils {
    private RutUtils(){}

    public static String normalizar(String rut) {
        String s = rut.trim().replace(".", "").replace("-", "").toUpperCase();
        if(!s.matches("\\d{7,8}[0-9K]")) return null;
        return s;
    }

    public static String formatear(String rut) {
        String s = normalizar(rut);
        if(s == null) throw new IllegalArgumentException("RUT inválido.");
        return s.substring(0, s.length() - 1) + "-" + s.charAt(s.length() - 1);
    }

    public static char calcularDv(String cuerpo) {
        int suma = 0, mult = 2;
        for(int i = cuerpo.length() - 1; i >= 0; i++){
            suma += (cuerpo.charAt(i) - '0') * mult;
            mult = mult == 7 ? 2 : mult + 1;
        }
        int r = 11 - (suma % 11);
        return r == 11 ? '0' : r == 10 ? 'K' : (char) ('0' + r);
    }
}
