
package com.ironhousegym.config;

import com.ironhousegym.entity.Usuario;
import com.ironhousegym.service.UsuarioDetailsService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Clock;
import com.ironhousegym.service.IntentosAccesoService;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
@EnableMethodSecurity
@org.springframework.context.annotation.Import(IntentosAccesoService.class)
public class SecurityConfig {

        @Bean
        public Clock relojSeguridad() { return Clock.systemDefaultZone(); }

        @Bean
        public com.ironhousegym.service.PausaLoginService pausaLoginService(Clock relojSeguridad) {
                return new com.ironhousegym.service.PausaLoginService(relojSeguridad);
        }

        // El filtro debe ejecutarse solo dentro de Spring Security, tras cargar la sesión.
        @Bean
        public org.springframework.boot.web.servlet.FilterRegistrationBean<CambioPasswordFilter> registroFiltroSesion(
                        CambioPasswordFilter filtro) {
                var registro = new org.springframework.boot.web.servlet.FilterRegistrationBean<>(filtro);
                registro.setEnabled(false);
                return registro;
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new PasswordCompatibleEncoder();
        }

        @Bean
        public DaoAuthenticationProvider authenticationProvider(
                        UsuarioDetailsService usuarioDetailsService,
                        PasswordEncoder passwordEncoder) {

                DaoAuthenticationProvider provider = new DaoAuthenticationProvider(usuarioDetailsService);

                provider.setPasswordEncoder(passwordEncoder);
                return provider;
        }

        @Bean
        public AuthenticationFailureHandler loginFailureHandler(
                        IntentosAccesoService intentos, com.ironhousegym.service.PausaLoginService pausas) {

                return (HttpServletRequest request,
                                HttpServletResponse response,
                                AuthenticationException exception) -> {

                        String correo = request.getParameter("username");
                        String errorFormulario = errorFormulario(request);
                        if (errorFormulario != null) {
                                request.getSession().setAttribute("errorFormularioLogin", errorFormulario);
                                response.sendRedirect(request.getContextPath() + "/login?formulario");
                                return;
                        }

                        if (exception instanceof org.springframework.security.authentication.BadCredentialsException) {
                                intentos.registrarFallo(correo);
                        }

                        if (exception instanceof org.springframework.security.authentication.BadCredentialsException
                                || exception instanceof org.springframework.security.authentication.LockedException
                                || exception instanceof org.springframework.security.authentication.DisabledException) {
                                pausas.fallo(request.getSession());
                        }

                        response.sendRedirect(
                                        request.getContextPath() + "/login?error");
                };
        }

        private String errorFormulario(HttpServletRequest request) {
                String error = com.ironhousegym.validation.ValidadorCorreo.error(request.getParameter("username"));
                String password = request.getParameter("password");
                return error == null && (password == null || password.isBlank())
                                ? "Ingresa tu contraseña para iniciar sesión." : error;
        }

        @Bean
        public AuthenticationSuccessHandler loginSuccessHandler(
                        IntentosAccesoService intentos, com.ironhousegym.service.PausaLoginService pausas) {

                return (request, response, authentication) -> {
                        var cuenta = intentos.registrarExito(authentication.getName());
                        if (cuenta.isEmpty()) {
                                new org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler()
                                                .logout(request, response, authentication);
                                response.sendRedirect(request.getContextPath() + "/login?error");
                                return;
                        }
                        Usuario usuario = cuenta.orElseThrow();
                        pausas.exito(request.getSession(false));

                        String destino = usuario.isDebeCambiarPassword()
                                        ? "/cambiar-password"
                                        : "/";

                        response.sendRedirect(
                                        request.getContextPath() + destino);
                };
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http,
                        DaoAuthenticationProvider authenticationProvider,
                        CambioPasswordFilter cambioPasswordFilter,
                        AuthenticationSuccessHandler loginSuccessHandler,
                        AuthenticationFailureHandler loginFailureHandler,
                        com.ironhousegym.service.PausaLoginService pausas, org.springframework.core.env.Environment entorno)
                        throws Exception {

                if (entorno.acceptsProfiles(org.springframework.core.env.Profiles.of("produccion"))) {
                        http.redirectToHttps(Customizer.withDefaults());
                }
                http
                                .exceptionHandling(errores -> errores.accessDeniedHandler((request, response, exception) -> {
                                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                                        response.setHeader("Cache-Control", "no-store");
                                        request.setAttribute(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 403);
                                        request.getRequestDispatcher("/error").forward(request, response);
                                }))
                                .authenticationProvider(authenticationProvider)
                                .addFilterBefore(new PausaLoginFilter(pausas),
                                                org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class)
                                .addFilterBefore(
                                                cambioPasswordFilter,
                                                AuthorizationFilter.class)
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(org.springframework.http.HttpMethod.GET, "/login/espera").permitAll()
                                                // Conservar el estado 403 al renderizar errores de seguridad en Tomcat.
                                                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                                                .requestMatchers(
                                                                "/login",
                                                                "/error",
                                                                "/css/**",
                                                                "/js/**",
                                                                "/images/**",
                                                                "/favicon.ico")
                                                .permitAll()

                                                // Cambio de contraseña para cualquier usuario autenticado
                                                .requestMatchers("/cambiar-password", "/seguridad/validar-password").authenticated()

                                                // Administración de usuarios
                                                .requestMatchers(
                                                                "/usuarios",
                                                                "/usuarios/**")
                                                .hasRole("ADMINISTRADOR")

                                                // Registro y consulta de clientes: acceso por definir según operación
                                                .requestMatchers("/clientes/nuevo")
                                                .hasRole("RECEPCION")
                                                .requestMatchers("/clientes/credenciales")
                                                .hasRole("RECEPCION")

                                                .requestMatchers("/clientes/*/editar").hasRole("RECEPCION")
                                                .requestMatchers("/clientes/*/entrenador").hasAnyRole("ADMINISTRADOR", "RECEPCION")

                                                // Gestión de membresías: Administrador y Recepción
                                                .requestMatchers(
                                                                "/membresias",
                                                                "/membresias/**")
                                                .hasAnyRole("ADMINISTRADOR", "RECEPCION")

                                                // Catálogos y movimientos: solo Administrador
                                                .requestMatchers(
                                                                "/tipos-membresia",
                                                                "/tipos-membresia/**",
                                                                "/movimientos",
                                                                "/movimientos/**")
                                                .hasRole("ADMINISTRADOR")

                                                // La antigua operación genérica no está disponible, tampoco para Administrador.
                                                .requestMatchers("/solicitudes-baja/*/decision", "/solicitudes-baja/*/rechazar").denyAll()
                                                .requestMatchers("/solicitudes-baja/*/aprobar").hasRole("ADMINISTRADOR")

                                                // Funciones de Recepción
                                                .requestMatchers("/solicitudes-baja/**")
                                                .hasAnyRole("ADMINISTRADOR", "RECEPCION")

                                                .requestMatchers("/ejercicios-catalogo", "/ejercicios-catalogo/**").hasRole("ENTRENADOR")

                                                // Entrenador: clientes asignados
                                                .requestMatchers("/mis-clientes", "/mis-clientes/**", "/planificacion/**", "/rutinas", "/rutinas/**", "/seguimiento", "/seguimiento/**")
                                                .hasRole("ENTRENADOR")

                                                // Cliente: sus propios datos
                                                .requestMatchers(
                                                                "/mis-rutinas", "/mis-rutinas/**", "/mi-historial", "/mi-historial/**", "/mi-bitacora", "/mi-bitacora/**",
                                                                "/mi-membresia/**", "/mi-calendario", "/mi-progreso", "/mi-resumen")
                                                .hasRole("CLIENTE")

                                                // Perfil para usuarios autenticados
                                                .requestMatchers("/perfil/**").authenticated()

                                                .anyRequest().authenticated())
                                .formLogin(form -> form
                                                .loginPage("/login")
                                                .successHandler(loginSuccessHandler)
                                                .failureHandler(loginFailureHandler)
                                                .permitAll())
                                .logout(logout -> logout
                                                .logoutSuccessUrl("/login?logout")
                                                .permitAll());

                return http.build();
        }
}
