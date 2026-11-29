package com.ironhousegym.config;

import com.ironhousegym.validation.PoliticaPassword;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.nio.charset.StandardCharsets;

/** BCrypt directo, sin prehash ni truncamiento. La etiqueta distingue NFC de hashes heredados. */
public final class PasswordCompatibleEncoder implements PasswordEncoder {
    public static final String PREFIJO="{bcrypt-nfc}";
    private final BCryptPasswordEncoder bcrypt=new BCryptPasswordEncoder(12);
    public PasswordCompatibleEncoder(){PoliticaPassword.verificarListaDisponible();}
    @Override public String encode(CharSequence raw){
        String n=PoliticaPassword.normalizar(raw.toString());
        if(n.getBytes(StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("La contraseña es demasiado larga. Usa una más corta.");
        return PREFIJO+bcrypt.encode(n);
    }
    @Override public boolean matches(CharSequence raw,String encoded){
        if(raw==null || encoded==null || raw.length()>4096)return false;
        boolean nueva=encoded.startsWith(PREFIJO);
        String valor=nueva?PoliticaPassword.normalizar(raw.toString()):raw.toString();
        if(valor.getBytes(StandardCharsets.UTF_8).length>72)return false;
        try{return bcrypt.matches(valor,nueva?encoded.substring(PREFIJO.length()):encoded);}
        catch(IllegalArgumentException ex){return false;}
    }
    @Override public boolean upgradeEncoding(String encoded){return false;}
}
