package com.ironhousegym.service;

import java.security.SecureRandom;

/** Generación compartida por el alta y el restablecimiento de cuentas. */
final class GeneradorContrasenaTemporal {
    private static final String CARACTERES =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";
    private static final int LONGITUD = 20;
    private static final SecureRandom RANDOM = new SecureRandom();

    private GeneradorContrasenaTemporal() {
    }

    static String generar() {
        StringBuilder password = new StringBuilder(LONGITUD);
        for (int i = 0; i < LONGITUD; i++) {
            password.append(CARACTERES.charAt(RANDOM.nextInt(CARACTERES.length())));
        }
        String temporal=password.toString();
        return com.ironhousegym.validation.PoliticaPassword.error(temporal)==null ? temporal : generar();
    }
}
