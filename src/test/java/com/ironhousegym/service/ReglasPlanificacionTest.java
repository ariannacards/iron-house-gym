package com.ironhousegym.service;
import com.ironhousegym.entity.ProgramaBExperience;
import com.ironhousegym.validation.DatosEntrenamiento;
import org.junit.jupiter.api.Test;import org.junit.jupiter.params.ParameterizedTest;import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;
class ReglasPlanificacionTest {
 @ParameterizedTest @EnumSource(ProgramaBExperience.class) void cuatroProgramasCanonicos(ProgramaBExperience p){assertEquals(p,ProgramaBExperience.validar(p.getEtiqueta()));}
 @ParameterizedTest @ValueSource(strings={"Inventado","","Programa mensual"}) void programaInvalido(String valor){assertThrows(IllegalArgumentException.class,()->ProgramaBExperience.validar(valor));}
 @Test void nombresEquivalentesNormalizados(){assertEquals(DatosEntrenamiento.clave("Prèss - BÁNCA"),DatosEntrenamiento.clave(" press banca "));}
 @ParameterizedTest @ValueSource(ints={-1,0,51}) void seriesFueraDeRango(int n){assertThrows(IllegalArgumentException.class,()->DatosEntrenamiento.numero(n,1,50,"Series"));}
 @ParameterizedTest @ValueSource(strings={"javascript:alert(1)","http://ejemplo.test/a.png","data:image/png;base64,AAA"}) void imagenInvalida(String valor){assertThrows(IllegalArgumentException.class,()->DatosEntrenamiento.imagen(valor));}
 @Test void imagenOpcional(){assertNull(DatosEntrenamiento.imagen(" "));}
 @Test void imagenHttps(){assertEquals("https://ejemplo.test/a.png",DatosEntrenamiento.imagen("https://ejemplo.test/a.png"));}
 @Test void campoObligatorio(){assertThrows(IllegalArgumentException.class,()->DatosEntrenamiento.texto(" ",100,true,"nombre"));}
}
