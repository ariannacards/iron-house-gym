package com.ironhousegym.validation;
import java.text.Normalizer;import java.util.Locale;import java.net.URI;
public final class DatosEntrenamiento {
 private DatosEntrenamiento(){}
 public static String texto(String v,int max,boolean obligatorio,String campo){String s=v==null?"":v.trim();if((obligatorio&&s.isBlank())||s.length()>max)throw new IllegalArgumentException("Revisa "+campo+": "+(obligatorio?"es obligatorio y ":"")+"admite hasta "+max+" caracteres.");return s;}
 public static String clave(String v){return Normalizer.normalize(v,Normalizer.Form.NFKD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
 public static int numero(Integer v,int min,int max,String campo){if(v==null||v<min||v>max)throw new IllegalArgumentException(campo+" debe ser un entero entre "+min+" y "+max+".");return v;}
 public static String imagen(String v){String s=texto(v,500,false,"imagen");if(s.isEmpty())return null;try{URI u=URI.create(s);if("https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null)return s;}catch(IllegalArgumentException ignored){}throw new IllegalArgumentException("La imagen opcional debe ser una URL HTTPS válida.");}
}
