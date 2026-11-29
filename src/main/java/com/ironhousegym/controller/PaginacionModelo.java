package com.ironhousegym.controller;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.ui.Model;
import org.springframework.web.util.UriComponentsBuilder;

/** Enlaces relativos de rutas conocidas, con criterios preservados y sin redirecciones externas. */
final class PaginacionModelo {
    private PaginacionModelo() { }
    private static final Set<String> PARAMETROS=Set.of("buscar","rolFiltro","estadoFiltro","estado","desde","hasta","tipoId","tipo","tamano","ambito","operacion");
    static void preparar(Model model, Page<?> page, String ruta, HttpServletRequest request) {
        model.addAttribute("paginaResultados",page);
        model.addAttribute("paginaAnterior",page.hasPrevious()?url(ruta,request,page.getNumber()-1):null);
        model.addAttribute("paginaPrimera",page.hasPrevious()?url(ruta,request,0):null);
        model.addAttribute("paginaSiguiente",page.hasNext()?url(ruta,request,page.getNumber()+1):null);
        model.addAttribute("paginaUltima",page.hasNext()?url(ruta,request,page.getTotalPages()-1):null);
    }
    private static String url(String ruta,HttpServletRequest request,int pagina) {
        var builder=UriComponentsBuilder.fromPath(ruta);
        for(var name:PARAMETROS){String value=request.getParameter(name);if(value!=null&&!value.isBlank())builder.queryParam(name,value);}
        return builder.queryParam("pagina",pagina).build().encode().toUriString();
    }
    static String actual(String ruta,HttpServletRequest request,int pagina) {return url(ruta,request,pagina);}
}
