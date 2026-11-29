package com.ironhousegym.validation;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.text.Normalizer;
import java.util.*;

/** Política de establecimiento; nunca se aplica a contraseñas históricas durante el login. */
public final class PoliticaPassword {
    public static final int MINIMO = 10;
    public static final int MAX_BYTES = 72;
    private static final Set<String> BLOQUEADAS = cargarLista();
    private PoliticaPassword() { }
    public static String normalizar(String valor) { return Normalizer.normalize(valor, Normalizer.Form.NFC); }
    public static void verificarListaDisponible() {
        if (BLOQUEADAS.size() < 90000) throw new IllegalStateException("Lista de seguridad incompleta.");
    }
    public static String error(String valor) {
        if (valor == null || valor.isEmpty()) return "Ingresa la nueva contraseña.";
        if (valor.length() > 4096) return limite();
        String n = normalizar(valor);
        if (java.util.regex.Pattern.compile("[\\p{IsWhite_Space}\\u200B\\uFEFF]").matcher(n).find()) return "La contraseña no debe contener espacios";
        if (n.codePoints().anyMatch(c -> Character.isISOControl(c) || (c >= 0xD800 && c <= 0xDFFF)))
            return "No uses saltos de línea ni caracteres no visibles.";
        if (n.codePointCount(0, n.length()) < MINIMO) return "La contraseña debe tener al menos 10 caracteres";
        if (n.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) return limite();
        String clave = n.toLowerCase(Locale.ROOT);
        if (BLOQUEADAS.contains(huella(clave)) || repetitiva(clave) || secuencial(clave)
                || clave.matches("(?:iron[ _-]*house[ _-]*gym|irongym|password|contrase[ñn]a|qwerty|admin)[0-9 !@#$%_.-]*"))
            return "Esta contraseña es muy común o fácil de adivinar. Elige una diferente";
        return null;
    }
    public static void validar(String valor) {
        String error = error(valor);
        if (error != null) throw new IllegalArgumentException(error);
    }
    private static String limite() { return "La contraseña es demasiado larga. Usa una más corta."; }
    private static boolean repetitiva(String s) {
        int[] puntos=s.codePoints().toArray();
        for (int periodo=1;periodo<=4;periodo++) {
            boolean igual=true;
            for(int i=periodo;i<puntos.length;i++)if(puntos[i]!=puntos[i%periodo]){igual=false;break;}
            if(igual)return true;
        }
        return false;
    }
    private static boolean secuencial(String s) {
        for(String base:List.of("0123456789","abcdefghijklmnopqrstuvwxyz","qwertyuiopasdfghjklzxcvbnm")) {
            for(String orden:List.of(base,new StringBuilder(base).reverse().toString())) {
                for(int inicio=0;inicio<orden.length();inicio++) {
                    boolean igual=true;
                    for(int i=0;i<s.length();i++)if(s.charAt(i)!=orden.charAt((inicio+i)%orden.length())){igual=false;break;}
                    if(igual)return true;
                }
            }
        }
        return false;
    }
    private static String huella(String valor) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException ex){throw new IllegalStateException("SHA-256 no disponible.",ex);}
    }
    private static Set<String> cargarLista() {
        try(InputStream in=PoliticaPassword.class.getResourceAsStream("/seguridad/bloqueadas.sha256")) {
            if(in==null)throw new IllegalStateException("Falta la lista de seguridad.");
            var lineas=new BufferedReader(new InputStreamReader(in,StandardCharsets.US_ASCII)).lines().toList();
            if(lineas.size()<90000 || lineas.stream().anyMatch(s->!s.matches("[a-f0-9]{64}")))throw new IllegalStateException("Lista de seguridad inválida.");
            return Set.copyOf(lineas);
        }catch(IOException ex){throw new IllegalStateException("No se pudo leer la lista de seguridad.",ex);}
    }
}
