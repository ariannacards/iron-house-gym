package com.ironhousegym.config;

import com.ironhousegym.service.PausaLoginService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/** La pausa también se exige al omitir los controles del formulario. */
public class PausaLoginFilter extends OncePerRequestFilter {
    private final PausaLoginService pausas;
    public PausaLoginFilter(PausaLoginService pausas) { this.pausas = pausas; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equals(request.getMethod()) && "/login".equals(request.getServletPath())
                && pausas.restantes(request.getSession(false)) > 0) {
            response.sendRedirect(request.getContextPath() + "/login?error");
            return;
        }
        chain.doFilter(request, response);
    }
}
