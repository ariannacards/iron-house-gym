
package com.ironhousegym.config;

import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class CambioPasswordFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarioRepository;

    public CambioPasswordFilter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getServletPath();

        return ruta.equals("/login")
                || ruta.equals("/cambiar-password")
                || ruta.equals("/logout")
                || ruta.startsWith("/css/")
                || ruta.startsWith("/js/")
                || ruta.startsWith("/images/")
                || ruta.equals("/favicon.ico");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        Authentication autenticacion =
                SecurityContextHolder.getContext().getAuthentication();

        if (autenticacion != null
                && autenticacion.isAuthenticated()
                && !autenticacion.getName().equals("anonymousUser")) {

            Usuario usuario = usuarioRepository
                    .findByCorreo(autenticacion.getName())
                    .orElse(null);

            if (usuario != null && usuario.isDebeCambiarPassword()) {
                response.sendRedirect(
                        request.getContextPath() + "/cambiar-password");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
