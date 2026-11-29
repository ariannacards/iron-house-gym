package com.ironhousegym.controller;

import com.ironhousegym.validation.FormularioSeriesInvalidoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.InvalidPropertyException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class ErroresControllerAdvice {
    private static final Logger LOG = LoggerFactory.getLogger(ErroresControllerAdvice.class);

    @ExceptionHandler(FormularioSeriesInvalidoException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String indicesSeries(FormularioSeriesInvalidoException ex, Model model) {
        return mensaje(model, 400, ex.getMessage());
    }

    @ExceptionHandler(InvalidPropertyException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String camposDeColeccion(Model model) {
        return mensaje(model, 400, "No pudimos leer los campos de las series. Vuelve a abrir el formulario y revisa las filas antes de enviarlo.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String acceso(Model model) {
        return mensaje(model, 403, "No tienes permiso para consultar o modificar este registro. Regresa a tu área de trabajo.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String duplicado(DataIntegrityViolationException ex, Model model) {
        LOG.warn("Conflicto al guardar un registro: {}", ex.getClass().getSimpleName());
        return mensaje(model, 409, "No se pudo guardar el registro porque sus datos coinciden con otro registro o cambiaron mientras lo editabas. Revisa el correo, documento y código e inténtalo otra vez.");
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public String base(DataAccessException ex, Model model) {
        LOG.error("No se pudo completar la operación en la base de datos: {}", ex.getClass().getSimpleName());
        return mensaje(model, 503, "No pudimos completar la operación con la base de datos. Espera unos segundos y vuelve a intentarlo. Si continúa, contacta al administrador.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String formato(Model model) {
        return mensaje(model, 400, "El enlace o dato enviado no tiene el formato esperado. Regresa al listado y selecciona nuevamente el registro.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ModelAndView registro(ResponseStatusException ex) {
        var vista = new ModelAndView("error-operacion");
        vista.setStatus(ex.getStatusCode());
        vista.addObject("codigo", ex.getStatusCode().value());
        vista.addObject("mensaje", ErroresPublicos.mensaje(ex.getStatusCode().value()));
        return vista;
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView imprevisto(Exception ex) {
        int estado = ex instanceof org.springframework.web.ErrorResponse error ? error.getStatusCode().value() : 500;
        LOG.error("Operación no completada ({}): {}", estado, ex.getClass().getSimpleName());
        var vista = new ModelAndView("error-operacion");
        vista.setStatus(org.springframework.http.HttpStatusCode.valueOf(estado));
        vista.addObject("codigo", estado);
        vista.addObject("mensaje", ErroresPublicos.mensaje(estado));
        return vista;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String validacion(Model model) {
        return mensaje(model, 400, "No se pudo completar la operación. Revisa los datos del formulario y vuelve a intentarlo.");
    }

    private String mensaje(Model model, int codigo, String texto) {
        model.addAttribute("codigo", codigo);
        model.addAttribute("mensaje", texto);
        return "error-operacion";
    }
}
