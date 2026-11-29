package com.ironhousegym;
import com.ironhousegym.dto.RutinaForm;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.EntrenamientoService;
import com.ironhousegym.soporte.RecepcionDatosPrueba;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @Transactional
class EntrenadorReglasTest {
 @Autowired UsuarioRepository usuarios; @Autowired MembresiaRepository membresias;
 @Autowired TipoMembresiaCatalogoRepository tipos; @Autowired PasswordEncoder encoder;
 @Autowired EntrenamientoService servicio; @Autowired RutinaRepository rutinas;
 @Autowired EjercicioRutinaRepository ejercicios;
 RecepcionDatosPrueba d;
 @BeforeEach void preparar(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
 RutinaForm formulario(){var f=new RutinaForm();f.setTitulo("Fuerza inicial");f.setObjetivo("Mejorar fuerza");f.setEvaluacion("Principiante");f.setPrograma("Build");f.setEjercicios("Sentadilla|3|12|60");f.setPublicar(false);return f;}
 @Test void programaArbitrarioNoSeGuarda(){var f=formulario();f.setPrograma("Inventado");var e=assertThrows(IllegalArgumentException.class,()->servicio.guardarRutina(d.entrenador(),d.cliente().getId(),f));assertTrue(e.getMessage().toLowerCase().contains("programa"));}
 @Test void noSeCreaDirectamentePublicada(){var f=formulario();f.setPublicar(true);var e=assertThrows(IllegalArgumentException.class,()->servicio.guardarRutina(d.entrenador(),d.cliente().getId(),f));assertTrue(e.getMessage().contains("Borrador"));}
 @Test void publicarRequiereEvaluacionPropia(){var r=new Rutina();r.setCliente(d.cliente());r.setEntrenador(d.entrenador());r.setTitulo("Legado de prueba");r.setObjetivo("Fuerza");r.setPrograma("Build");r.setEstado("BORRADOR");r.setFechaCreacion(LocalDateTime.now());rutinas.saveAndFlush(r);var e=new EjercicioRutina();e.setRutina(r);e.setNombre("Sentadilla");e.setSeries(3);e.setRepeticiones("12");e.setDescansoSegundos(60);ejercicios.saveAndFlush(e);var ex=assertThrows(IllegalArgumentException.class,()->servicio.publicar(d.entrenador(),r.getId()));assertTrue(ex.getMessage().contains("evaluación"));}
}
