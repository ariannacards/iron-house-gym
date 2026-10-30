package com.ironhousegym;
import com.ironhousegym.validation.ValidadorCorreo;
import com.ironhousegym.dto.RegistroUsuarioDTO;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ValidacionCamposTest {
 @Test void correoVacio(){assertEquals("Ingresa tu correo electrónico.",ValidadorCorreo.error("  "));}
 @Test void correoSinArroba(){assertTrue(ValidadorCorreo.error("anagmail.com").contains("@"));}
 @Test void correoSinUsuario(){assertTrue(ValidadorCorreo.error("@gmail.com").contains("antes"));}
 @Test void correoSinDominio(){assertTrue(ValidadorCorreo.error("ana@").contains("dominio"));}
 @Test void correoSinExtension(){assertTrue(ValidadorCorreo.error("ana@gmail").contains(".com"));}
 @Test void correoConPuntoFinal(){assertTrue(ValidadorCorreo.error("ana@gmail.").contains("extensión"));}
 @Test void correoConEspacios(){assertTrue(ValidadorCorreo.error("ana lopez@gmail.com").contains("espacios"));}
 @Test void correoConDosArrobas(){assertTrue(ValidadorCorreo.error("ana@@gmail.com").contains("una sola"));}
 @Test void dominioMalEscrito(){assertNotNull(ValidadorCorreo.error("ana@-correo.com"));}
 @Test void admiteDistintasExtensiones(){
  for(String correo:new String[]{"ana@gmail.com","ana@correo.pe","ana+gym@instituto.edu.pe","admin@ironhousegym.local","ANA@CORREO.ORG"})
   assertNull(ValidadorCorreo.error(correo),correo);
 }
 @Test void anotacionDtoExplicaCampo(){
  try(var factory=Validation.buildDefaultValidatorFactory()){
   var datos=new RegistroUsuarioDTO();datos.setNombre("Ana López");datos.setCorreo("anagmail.com");datos.setRol(com.ironhousegym.entity.Rol.ENTRENADOR);
   var errores=factory.getValidator().validate(datos);
   assertTrue(errores.stream().anyMatch(e->e.getPropertyPath().toString().equals("correo") && e.getMessage().contains("@")));
  }
 }
}

