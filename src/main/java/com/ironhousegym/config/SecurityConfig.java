
package com.ironhousegym.config;

import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.UsuarioDetailsService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.LocalDateTime;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

        private static final int MAX_INTENTOS = 3;
        private static final int MINUTOS_BLOQUEO = 15;

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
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
                        UsuarioRepository usuarioRepository) {

                return (HttpServletRequest request,
                                HttpServletResponse response,
                                AuthenticationException exception) -> {

                        String correo = request.getParameter("username");
                        String errorFormulario = com.ironhousegym.validation.ValidadorCorreo.error(correo);
                        String password = request.getParameter("password");
                        if(errorFormulario==null && (password==null || password.isBlank()))
                            errorFormulario="Ingresa tu contraseña para iniciar sesión.";
                        if(errorFormulario!=null){
                            request.getSession().setAttribute("errorFormularioLogin",errorFormulario);
                            response.sendRedirect(request.getContextPath()+"/login?formulario");return;
                        }


                        if (correo != null && !correo.isBlank()) {
                                usuarioRepository.findByCorreo(
                                                correo.trim().toLowerCase(java.util.Locale.ROOT)).ifPresent(usuario -> {
                                                        if (!usuario.isActivo()) {
                                                                return;
                                                        }

                                                        LocalDateTime ahora = LocalDateTime.now();

                                                        if (usuario.getBloqueadoHasta() != null
                                                                        && usuario.getBloqueadoHasta().isAfter(ahora)) {
                                                                return;
                                                        }

                                                        usuario.setIntentosFallidos(
                                                                        usuario.getIntentosFallidos() + 1);

                                                        if (usuario.getIntentosFallidos() >= MAX_INTENTOS) {
                                                                usuario.setBloqueadoHasta(
                                                                                ahora.plusMinutes(MINUTOS_BLOQUEO));
                                                        }

                                                        usuarioRepository.save(usuario);
                                                });
                        }

                        response.sendRedirect(
                                        request.getContextPath() + "/login?error");
                };
        }

        @Bean
        public AuthenticationSuccessHandler loginSuccessHandler(
                        UsuarioRepository usuarioRepository) {

                return (request, response, authentication) -> {
                        Usuario usuario = usuarioRepository
                                        .findByCorreo(authentication.getName())
                                        .orElseThrow();

                        usuario.setIntentosFallidos(0);
                        usuario.setBloqueadoHasta(null);
                        usuarioRepository.save(usuario);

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
                        AuthenticationFailureHandler loginFailureHandler)
                        throws Exception {

                http
                                .authenticationProvider(authenticationProvider)
                                .addFilterBefore(
                                                cambioPasswordFilter,
                                                AuthorizationFilter.class)
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(
                                                                "/login",
                                                                "/css/**",
                                                                "/js/**",
                                                                "/images/**",
                                                                "/favicon.ico")
                                                .permitAll()

                                                // Cambio de contraseña para cualquier usuario autenticado
                                                .requestMatchers("/cambiar-password").authenticated()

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

                                                // Funciones de Recepción
                                                .requestMatchers("/solicitudes-baja/**")
                                                .hasAnyRole("ADMINISTRADOR", "RECEPCION")

                                                // Entrenador: clientes asignados
                                                .requestMatchers("/mis-clientes", "/mis-clientes/**", "/planificacion/**", "/rutinas", "/rutinas/**", "/seguimiento", "/seguimiento/**")
                                                .hasRole("ENTRENADOR")

                                                // Cliente: sus propios datos
                                                .requestMatchers(
                                                                "/mis-rutinas", "/mis-rutinas/**", "/mi-historial", "/mi-historial/**", "/mi-bitacora", "/mi-bitacora/**",
                                                                "/mi-membresia/**")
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
