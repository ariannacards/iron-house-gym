package com.ironhousegym.controller;
import com.ironhousegym.dto.SesionForm;
import com.ironhousegym.service.EntrenamientoService;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AjustesConsultaTest {
 @Test void volverConservaFiltrosYPagina(){
  assertEquals("/mi-historial?desde=2026-11-01&hasta=2026-11-21&estado=COMPLETADO&pagina=2&tamano=1",RetornoConsulta.seguro("/mi-historial?desde=2026-11-01&hasta=2026-11-21&estado=COMPLETADO&pagina=2&tamano=1","/mi-historial"));
  assertEquals("/mi-calendario?mes=2026-11&fecha=2026-11-20",RetornoConsulta.seguro("/mi-calendario?mes=2026-11&fecha=2026-11-20","/mi-historial"));
 }
 @ParameterizedTest @ValueSource(strings={"https://otro.test/mi-historial","//otro.test/mi-historial","/mi-historial?desde=mal","/mi-historial?estado=ADMINISTRADOR","/mi-historial?pagina=-1","/mi-historial?volver=https://otro.test","/mi-historial#seccion","javascript:alert(1)"})
 void retornoNoAceptaDestinosExternosNiCriteriosInvalidos(String valor){assertEquals("/mi-historial",RetornoConsulta.seguro(valor,"/mi-historial"));}
 @ParameterizedTest @CsvSource({"5.000,5","5.500,5.5","20.125,20.125","1000.000,1000","9999999999999999.125,9999999999999999.125"})
 void formatoDePesoNoRedondeaNiPierdeDecimalesSignificativos(String valor,String esperado){
  var fila=new com.ironhousegym.dto.SerieRealForm();fila.setPeso(new BigDecimal(valor));
  assertEquals(esperado,fila.getPeso().toPlainString());
  assertEquals(0,new BigDecimal(valor).compareTo(fila.getPeso()));
 }
 @Test void rutaAlternativaDePublicacionExigeConfirmacion(){
  var servicio=mock(EntrenamientoService.class);var c=new EntrenamientoController(servicio,null,null,null,null,null);
  var flash=new RedirectAttributesModelMap();
  assertEquals("redirect:/rutinas",c.publicar(77L,false,null,flash));
  assertEquals("Confirma la publicación de la rutina.",flash.getFlashAttributes().get("error"));verifyNoInteractions(servicio);
 }
}
