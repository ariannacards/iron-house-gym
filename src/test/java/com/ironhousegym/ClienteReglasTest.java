package com.ironhousegym;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.ResumenClienteService;
import com.ironhousegym.soporte.RecepcionDatosPrueba;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class ClienteReglasTest {
 @Autowired MockMvc mvc;
 @Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;@Autowired ResumenClienteService resumen;
 RecepcionDatosPrueba d;
 @BeforeEach void datos(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
 @Test void calendarioRestringidoACliente()throws Exception{mvc.perform(get("/mi-calendario").with(user(d.recepcion().getCorreo()).roles("RECEPCION"))).andExpect(status().isForbidden());}
 @Test void resumenRestringidoACliente()throws Exception{mvc.perform(get("/mi-progreso").with(user(d.entrenador().getCorreo()).roles("ENTRENADOR"))).andExpect(status().isForbidden());}
 @Test void resumenNoAdmiteClienteInactivo(){d.cliente().setActivo(false);usuarios.saveAndFlush(d.cliente());assertThrows(AccessDeniedException.class,()->resumen.calcular(d.cliente(),LocalDate.now(),LocalDate.now()));}
 @Test void resumenNoAdmiteActorDeOtroRol(){assertThrows(AccessDeniedException.class,()->resumen.calcular(d.recepcion(),LocalDate.now(),LocalDate.now()));}
}
