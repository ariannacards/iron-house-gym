package com.ironhousegym.controller;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Set;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/** Conserva criterios de consultas conocidas, sin admitir enlaces externos. */
final class RetornoConsulta {
    private RetornoConsulta() { }
    static String seguro(String candidato,String fallback) {
        if(candidato==null||candidato.isBlank())return fallback;
        try {
            URI uri=URI.create(candidato);
            String path=uri.getPath();
            if(uri.isAbsolute()||uri.getRawAuthority()!=null||uri.getFragment()!=null
                    ||!Set.of("/mi-historial","/mi-calendario","/mi-progreso","/seguimiento").contains(path))return fallback;
            var builder=UriComponentsBuilder.fromPath(path);
            var params=UriComponentsBuilder.fromUri(uri).build().getQueryParams();
            for(var entry:params.entrySet()) {
                String key=entry.getKey();
                if(!Set.of("desde","hasta","estado","pagina","tamano","mes","fecha").contains(key)||entry.getValue().size()!=1)return fallback;
                String value=UriUtils.decode(entry.getValue().getFirst()==null?"":entry.getValue().getFirst(),StandardCharsets.UTF_8);
                if(value.isBlank())continue;
                switch(key) {
                    case "desde","hasta","fecha" -> LocalDate.parse(value);
                    case "mes" -> YearMonth.parse(value);
                    case "estado" -> {if(!Set.of("BORRADOR","COMPLETADO").contains(value))return fallback;}
                    case "pagina" -> {int n=Integer.parseInt(value);if(n<0||n>100000)return fallback;}
                    case "tamano" -> {int n=Integer.parseInt(value);if(n<1||n>100)return fallback;}
                    default -> {return fallback;}
                }
                builder.queryParam(key,value);
            }
            return builder.build().encode().toUriString();
        } catch(java.time.DateTimeException | IllegalArgumentException ex) {return fallback;}
    }
}
