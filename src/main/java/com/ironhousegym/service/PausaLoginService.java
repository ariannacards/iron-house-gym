package com.ironhousegym.service;

import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Pausa del navegador independiente de la existencia o estado de una cuenta. */
public class PausaLoginService {
    private static final String CLAVE = PausaLoginService.class.getName();
    private final Clock reloj;
    private record Estado(int fallos, Instant hasta) implements java.io.Serializable { }

    public PausaLoginService(Clock reloj) { this.reloj = reloj; }

    public long restantes(HttpSession sesion) {
        if (sesion == null) return 0;
        synchronized (sesion) {
            var estado = estado(sesion);
            if (estado.hasta() == null) return 0;
            long milis = Duration.between(reloj.instant(), estado.hasta()).toMillis();
            if (milis <= 0) { sesion.removeAttribute(CLAVE); return 0; }
            return (milis + 999) / 1000;
        }
    }

    public void fallo(HttpSession sesion) {
        synchronized (sesion) {
            if (restantes(sesion) > 0) return;
            int fallos = estado(sesion).fallos() + 1;
            Instant hasta = fallos >= IntentosAccesoService.MAX_INTENTOS
                    ? reloj.instant().plus(Duration.ofMinutes(IntentosAccesoService.MINUTOS_BLOQUEO)) : null;
            sesion.setAttribute(CLAVE, new Estado(fallos, hasta));
        }
    }

    public void exito(HttpSession sesion) {
        if (sesion != null) synchronized (sesion) { sesion.removeAttribute(CLAVE); }
    }

    private Estado estado(HttpSession sesion) {
        Object valor = sesion.getAttribute(CLAVE);
        return valor instanceof Estado estado ? estado : new Estado(0, null);
    }
}
