package com.ironhousegym.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

/** Cubre errores del contenedor y filtros, además de los manejados por MVC. */
@Controller
public class ErrorInstitucionalController implements ErrorController {
    @RequestMapping("/error")
    public ModelAndView error(HttpServletRequest request, HttpServletResponse response) {
        Object atributo = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int codigo = atributo instanceof Number numero ? numero.intValue() : response.getStatus();
        if (codigo < 400 || codigo > 599) codigo = 500;
        response.setHeader("Cache-Control", "no-store");
        var vista = new ModelAndView("error-operacion");
        vista.setStatus(org.springframework.http.HttpStatusCode.valueOf(codigo));
        vista.addObject("codigo", codigo);
        vista.addObject("mensaje", ErroresPublicos.mensaje(codigo));
        return vista;
    }
}
