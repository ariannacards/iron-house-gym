package com.ironhousegym.config;

import com.ironhousegym.service.PausaLoginService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PausaLoginFilterTest {
 @Test void postDirectoDurantePausaNoLlegaAValidarCredenciales() throws Exception {
  var servicio=mock(PausaLoginService.class);var filtro=new PausaLoginFilter(servicio);
  var request=new MockHttpServletRequest("POST","/login");request.setServletPath("/login");var session=request.getSession();
  when(servicio.restantes(session)).thenReturn(42L);var response=new MockHttpServletResponse();var chain=new MockFilterChain();
  filtro.doFilter(request,response,chain);assertEquals("/login?error",response.getRedirectedUrl());assertNull(chain.getRequest());
 }
 @Test void vencidaContinuaElFlujoNormal() throws Exception {
  var filtro=new PausaLoginFilter(mock(PausaLoginService.class));var request=new MockHttpServletRequest("POST","/login");request.setServletPath("/login");
  var chain=new MockFilterChain();filtro.doFilter(request,new MockHttpServletResponse(),chain);assertSame(request,chain.getRequest());
 }
}
