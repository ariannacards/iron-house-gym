package com.ironhousegym.controller;

/** Mensajes públicos sin información de excepciones o infraestructura. */
final class ErroresPublicos {
    private ErroresPublicos() { }
    static String mensaje(int estado) {
        return switch (estado) {
            case 400 -> "Revisa los datos o el enlace e inténtalo nuevamente.";
            case 403 -> "No tienes permiso para consultar o modificar este registro. Regresa a tu área de trabajo.";
            case 404 -> "No encontramos la página o el registro solicitado. Regresa a tu inicio para continuar.";
            case 405 -> "Esta acción no está disponible desde ese enlace. Regresa al formulario correspondiente.";
            case 409 -> "El registro cambió o la operación ya se realizó. Actualiza la página y revisa su estado.";
            case 503 -> "El servicio no está disponible en este momento. Espera unos segundos y vuelve a intentarlo.";
            default -> "No pudimos completar la operación. Inténtalo nuevamente; si continúa, contacta al Administrador.";
        };
    }
}
