package com.ironhousegym.service;

import com.ironhousegym.dto.CambiarPasswordDTO;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PoliticaPasswordServiceTest {
 private UsuarioService servicio(){
  var repo=mock(UsuarioRepository.class);var encoder=mock(PasswordEncoder.class);
  var usuario=new Usuario();usuario.setPassword("hash-de-fixture");
  when(repo.findByCorreo("fixture@ironhouse.test")).thenReturn(Optional.of(usuario));
  when(encoder.matches("actual", "hash-de-fixture")).thenReturn(true);
  when(encoder.encode(anyString())).thenReturn("hash-nuevo-de-fixture");
  return new UsuarioService(repo,encoder);
 }
 private CambiarPasswordDTO datos(String nueva){var d=new CambiarPasswordDTO();d.setPasswordActual("actual");d.setPasswordNueva(nueva);d.setConfirmarPassword(nueva);return d;}
 @Test void rechazaNueveCaracteres(){assertThrows(IllegalArgumentException.class,()->servicio().cambiarPassword("fixture@ironhouse.test",datos("Nubeazul!")));}
 @Test void rechazaRepeticionLarga(){assertThrows(IllegalArgumentException.class,()->servicio().cambiarPassword("fixture@ironhouse.test",datos("111111111111111")));}
 @Test void rechazaComunLarga(){assertThrows(IllegalArgumentException.class,()->servicio().cambiarPassword("fixture@ironhouse.test",datos("password123456789")));}
 @Test void permiteFraseDeQuinceCaracteres(){assertDoesNotThrow(()->servicio().cambiarPassword("fixture@ironhouse.test",datos("Nubesdeotoño!")));}
}
