package com.ironhousegym.controller;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;

class ErrorInstitucionalControllerTest {
    @ParameterizedTest @ValueSource(ints={400,403,404,405,409,500,503})
    void conservaEstadoSinDivulgarExcepcion(int estado) {
        var request=new MockHttpServletRequest();var response=new MockHttpServletResponse();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE,estado);
        request.setAttribute(RequestDispatcher.ERROR_MESSAGE,"SELECT password FROM usuarios C:/privado");
        request.setAttribute(RequestDispatcher.ERROR_EXCEPTION,new IllegalStateException("clave-no-publica"));
        var vista=new ErrorInstitucionalController().error(request,response);
        assertEquals(estado,vista.getStatus().value());assertEquals("error-operacion",vista.getViewName());
        assertEquals("no-store",response.getHeader("Cache-Control"));
        String publico=vista.getModel().toString();assertFalse(publico.contains("SELECT"));assertFalse(publico.contains("clave-no-publica"));assertFalse(publico.contains("C:/"));
    }
    @ParameterizedTest @ValueSource(ints={0,200,999})
    void accesoDirectoNoAceptaCodigoArbitrario(int codigo) {
        var request=new MockHttpServletRequest();var response=new MockHttpServletResponse();
        request.setParameter("codigo","403");request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE,codigo);
        assertEquals(500,new ErrorInstitucionalController().error(request,response).getStatus().value());
    }
}
