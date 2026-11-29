package com.ironhousegym.config;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.UsuarioDetailsService;
import com.ironhousegym.dao.UsuarioDAOFalso;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RF03SeguridadTest {
    UsuarioRepository repository;
    Usuario usuario;
    SecurityConfig config;
    com.ironhousegym.service.IntentosAccesoService intentos;
    BCryptPasswordEncoder encoder;
    DaoAuthenticationProvider provider;

    @BeforeEach void preparar() {
        repository=mock(UsuarioRepository.class); config=new SecurityConfig();
        encoder=new BCryptPasswordEncoder(); usuario=new Usuario();
        usuario.setId(1L); usuario.setCorreo("rf03@ejemplo.test"); usuario.setRol(Rol.CLIENTE);
        usuario.setDebeCambiarPassword(false); usuario.setPassword(encoder.encode("ClavePrueba2026!"));
        when(repository.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        when(repository.buscarParaAutenticacion(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        when(repository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        intentos=new com.ironhousegym.service.IntentosAccesoService(repository,java.time.Clock.systemDefaultZone());
        var dao=new UsuarioDAOFalso(); dao.save(usuario);
        provider=new DaoAuthenticationProvider(new UsuarioDetailsService(dao)); provider.setPasswordEncoder(encoder);
    }
    @AfterEach void limpiar(){SecurityContextHolder.clearContext();}
    void fallar() throws Exception {
        var request=new MockHttpServletRequest(); request.setParameter("username",usuario.getCorreo());
        request.setParameter("password","Incorrecta2026!");
        var response=new MockHttpServletResponse();
        config.loginFailureHandler(intentos,new com.ironhousegym.service.PausaLoginService(java.time.Clock.systemUTC())).onAuthenticationFailure(request,response,new BadCredentialsException("invalidas"));
        assertEquals("/login?error",response.getRedirectedUrl());
    }
    @Test void RF03_CP01_fallosUnoYDosNoBloquean() throws Exception {
        for(int i=1;i<=2;i++){fallar(); assertEquals(i,usuario.getIntentosFallidos()); assertNull(usuario.getBloqueadoHasta(),"No bloquear en intento "+i);}
    }
    @Test void RF03_CP02_tercerFalloBloqueaCincoMinutos() throws Exception {
        var antes=LocalDateTime.now(); for(int i=0;i<3;i++)fallar();
        assertEquals(3,usuario.getIntentosFallidos());
        assertNotNull(usuario.getBloqueadoHasta());
        assertFalse(usuario.getBloqueadoHasta().isBefore(antes.plusMinutes(5)));
        assertFalse(usuario.getBloqueadoHasta().isAfter(LocalDateTime.now().plusMinutes(5)));
    }
    @Test void RF03_CP03_claveCorrectaDuranteBloqueoDenegada() throws Exception {
        for(int i=0;i<3;i++)fallar(); var hasta=usuario.getBloqueadoHasta();
        assertThrows(LockedException.class,()->provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClavePrueba2026!")));
        fallar(); assertEquals(hasta,usuario.getBloqueadoHasta(),"No prolongar el bloqueo");
    }
    @Test void RF03_CP04_vencidoPermiteAccesoYReinicia() throws Exception {
        usuario.setIntentosFallidos(3); usuario.setBloqueadoHasta(LocalDateTime.now().minusSeconds(1));
        var auth=provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClavePrueba2026!"));
        config.loginSuccessHandler(intentos,new com.ironhousegym.service.PausaLoginService(java.time.Clock.systemUTC())).onAuthenticationSuccess(new MockHttpServletRequest(),new MockHttpServletResponse(),auth);
        assertEquals(0,usuario.getIntentosFallidos());assertNull(usuario.getBloqueadoHasta());
    }
    @Test void RF03_CP05_exitoAntesDelLimiteReinicia() throws Exception {
        for(int i=0;i<2;i++)fallar();
        var auth=provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClavePrueba2026!"));
        config.loginSuccessHandler(intentos,new com.ironhousegym.service.PausaLoginService(java.time.Clock.systemUTC())).onAuthenticationSuccess(new MockHttpServletRequest(),new MockHttpServletResponse(),auth);
        assertEquals(0,usuario.getIntentosFallidos()); assertNull(usuario.getBloqueadoHasta()); fallar(); assertEquals(1,usuario.getIntentosFallidos());
    }
    @Test void RF03_CP06_inactivaDenegada() {
        usuario.setActivo(false);
        assertThrows(DisabledException.class,()->provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClavePrueba2026!")));
    }
    @Test void sesionDeCuentaDesactivadaSeInvalida() throws Exception {
        usuario.setActivo(false); var request=new MockHttpServletRequest("GET","/perfil");request.setServletPath("/perfil");
        var session=request.getSession(); var response=new MockHttpServletResponse();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),null,java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CLIENTE"))));
        var chain=new MockFilterChain(); new CambioPasswordFilter(repository).doFilter(request,response,chain);
        assertEquals("/login?error",response.getRedirectedUrl()); assertTrue(((MockHttpSession)session).isInvalid());
        assertNull(SecurityContextHolder.getContext().getAuthentication());assertNull(chain.getRequest());
    }
    @Test void RF03_CP07_limiteExactoConRelojControlado() {
        var ahora=java.time.Instant.parse("2026-10-30T12:00:00Z");
        var reloj=java.time.Clock.fixed(ahora,java.time.ZoneOffset.UTC);
        var servicio=new com.ironhousegym.service.IntentosAccesoService(repository,reloj);
        usuario.setIntentosFallidos(2);servicio.registrarFallo(usuario.getCorreo());
        assertEquals(java.time.LocalDateTime.ofInstant(ahora.plusSeconds(300),java.time.ZoneOffset.UTC),usuario.getBloqueadoHasta());
        var anterior=new com.ironhousegym.service.IntentosAccesoService(repository,java.time.Clock.offset(reloj,java.time.Duration.ofSeconds(299)));
        assertTrue(anterior.registrarExito(usuario.getCorreo()).isEmpty());
        var limite=new com.ironhousegym.service.IntentosAccesoService(repository,java.time.Clock.offset(reloj,java.time.Duration.ofSeconds(300)));
        assertTrue(limite.registrarExito(usuario.getCorreo()).isPresent());assertEquals(0,usuario.getIntentosFallidos());
    }
    @Test void falloTrasVencimientoEmpiezaEnUno() {
        usuario.setIntentosFallidos(3);usuario.setBloqueadoHasta(LocalDateTime.now().minusMinutes(1));
        intentos.registrarFallo(usuario.getCorreo());assertEquals(1,usuario.getIntentosFallidos());assertNull(usuario.getBloqueadoHasta());
    }
    @Test void inactivaODesconocidaNoIncrementa() throws Exception {
        usuario.setActivo(false);fallar();assertEquals(0,usuario.getIntentosFallidos());
        intentos.registrarFallo("desconocido@ejemplo.test");verify(repository,never()).save(any());
    }
    @Test void errorDeInfraestructuraNoPenalizaLaCuenta() throws Exception {
        var request=new MockHttpServletRequest();request.setParameter("username",usuario.getCorreo());request.setParameter("password","Prueba2026!");
        var response=new MockHttpServletResponse();
        config.loginFailureHandler(intentos,new com.ironhousegym.service.PausaLoginService(java.time.Clock.systemUTC())).onAuthenticationFailure(request,response,new InternalAuthenticationServiceException("almacenamiento"));
        assertEquals("/login?error",response.getRedirectedUrl());verify(repository,never()).buscarParaAutenticacion(anyString());
    }
    @Test void desactivacionEntreAutenticacionYRespuestaNoConcedeSesion() throws Exception {
        var auth=provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClavePrueba2026!"));
        usuario.setActivo(false);var request=new MockHttpServletRequest();var sesion=(MockHttpSession)request.getSession();
        SecurityContextHolder.getContext().setAuthentication(auth);var response=new MockHttpServletResponse();
        config.loginSuccessHandler(intentos,new com.ironhousegym.service.PausaLoginService(java.time.Clock.systemUTC())).onAuthenticationSuccess(request,response,auth);
        assertEquals("/login?error",response.getRedirectedUrl());assertTrue(sesion.isInvalid());assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

}
