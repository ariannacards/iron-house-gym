package com.ironhousegym.service;
import com.ironhousegym.validation.*;
import java.util.*;
import org.junit.jupiter.api.Test;import org.junit.jupiter.params.ParameterizedTest;import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
class IndicesSeriesTest {
 @Test void filasRecibidasSinMaximoDeNegocio(){Set<String> names=new HashSet<>();for(int i=0;i<600;i++){names.add("series["+i+"].numero");names.add("series["+i+"].repeticiones");}assertEquals(600,IndicesSeries.limite(names));}
 @Test void variasColumnasNoMultiplicanFilas(){assertEquals(1,IndicesSeries.limite(Set.of("series[0].numero","series[0].peso","fecha")));}
 @Test void sinFilasNoCrece(){assertEquals(1,IndicesSeries.limite(Set.of("fecha")));}
 @ParameterizedTest @ValueSource(strings={"series[256].numero","series[2147483647].numero","series[2147483648].numero","series[-1].numero","series[].numero","series[01].numero","series[x].numero"}) void indicesMalformados(String name){assertThrows(FormularioSeriesInvalidoException.class,()->IndicesSeries.limite(Set.of(name)));}
}
