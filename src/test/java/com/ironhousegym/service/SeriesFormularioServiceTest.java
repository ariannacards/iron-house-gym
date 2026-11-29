package com.ironhousegym.service;
import com.ironhousegym.dto.*;
import java.math.BigDecimal;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;import org.junit.jupiter.params.ParameterizedTest;import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
class SeriesFormularioServiceTest {
 @Test void transporteNoConviertePendienteEnCero(){
  var pendiente=new SesionForm();pendiente.setSeriesJson("[{\"ejercicioId\":1,\"numero\":1,\"repeticiones\":null}]");
  servicio.cargar(pendiente);assertNull(pendiente.getSeries().getFirst().getRepeticiones());
  var cero=new SesionForm();cero.setSeriesJson("[{\"ejercicioId\":1,\"numero\":1,\"repeticiones\":\"0\"}]");
  servicio.cargar(cero);assertEquals(0,cero.getSeries().getFirst().getRepeticiones());
 }
 private final SeriesFormularioService servicio=new SeriesFormularioService(JsonMapper.builder().build());
 @Test void camposDeFormularioConDecimalExacto(){var f=new SesionForm();f.setSeriesJson("[{\"ejercicioId\":\"1\",\"numero\":\"1\",\"repeticiones\":\"12\",\"peso\":\"20.125\",\"observaciones\":null}]");servicio.cargar(f);assertEquals(1,f.getSeries().size());assertEquals(12,f.getSeries().getFirst().getRepeticiones());assertEquals(new BigDecimal("20.125"),f.getSeries().getFirst().getPeso());}
 @Test void listaVaciaParaBorrador(){var f=new SesionForm();f.setSeriesJson("[]");servicio.cargar(f);assertTrue(f.getSeries().isEmpty());}
 @Test void conservaCompatibilidadIndexada(){var f=new SesionForm();f.getSeries().add(new SerieRealForm());servicio.cargar(f);assertEquals(1,f.getSeries().size());}
 @Test void noMezclaFormatos(){var f=new SesionForm();f.getSeries().add(new SerieRealForm());f.setSeriesJson("[]");assertThrows(IllegalArgumentException.class,()->servicio.cargar(f));}
 @ParameterizedTest @ValueSource(strings={"{","null","{}","[null]","[] []","[{\"campoDesconocido\":1}]","[{\"repeticiones\":1.5}]","[{\"numero\":\"abc\"}]"}) void jsonInvalidoControlado(String json){var f=new SesionForm();f.setSeriesJson(json);assertThrows(IllegalArgumentException.class,()->servicio.cargar(f));}
}
