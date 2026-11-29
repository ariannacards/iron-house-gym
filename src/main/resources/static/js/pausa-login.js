(function (root) {
    'use strict';
    function formato(segundos) {
        const valor = Math.max(0, Math.ceil(Number(segundos) || 0));
        return String(Math.floor(valor / 60)).padStart(2, '0') + ':' + String(valor % 60).padStart(2, '0');
    }
    if (typeof module !== 'undefined' && module.exports) module.exports = { formato };
    if (!root.document) return;
    const panel = root.document.getElementById('pausa-login');
    const boton = root.document.getElementById('ingresar');
    const reloj = root.document.getElementById('pausa-tiempo');
    const mensaje = root.document.getElementById('pausa-mensaje');
    if (!panel || !boton || !reloj) return;
    let restantes = Number(panel.dataset.restantes) || 0;
    let recibido = root.performance.now();
    let pendiente = false;
    let bloqueado = restantes > 0;
    function actualizarEstado() {
        panel.hidden = !bloqueado;
        boton.disabled = bloqueado;
        if (bloqueado) boton.setAttribute('aria-describedby', 'pausa-mensaje');
        else boton.removeAttribute('aria-describedby');
    }
    function pintar() {
        const actual = Math.max(0, restantes - (root.performance.now() - recibido) / 1000);
        actualizarEstado();
        reloj.textContent = formato(actual);
        if (bloqueado && actual <= 0 && !pendiente) sincronizar();
    }
    async function sincronizar() {
        if (pendiente) return;
        pendiente = true;
        try {
            const respuesta = await root.fetch('/login/espera', { cache: 'no-store', credentials: 'same-origin', headers: { Accept: 'application/json' } });
            if (!respuesta.ok) throw new Error('No se pudo comprobar el plazo');
            const datos = await respuesta.json();
            if (!Number.isFinite(datos.segundosRestantes) || datos.segundosRestantes < 0) throw new Error('Plazo inválido');
            restantes = datos.segundosRestantes;
            recibido = root.performance.now();
            bloqueado = restantes > 0;
            if (mensaje) mensaje.textContent = bloqueado ? 'Espera para volver a intentar:' : 'Ya puedes volver a intentar.';
        } catch (_) {
            if (bloqueado && mensaje) mensaje.textContent = 'No se pudo comprobar el plazo. Actualiza la página.';
        } finally {
            pendiente = false;
            // El servidor confirma el fin; llegar a cero en el navegador no habilita el envío.
            actualizarEstado();
            reloj.textContent = formato(restantes);
        }
    }
    root.setInterval(pintar, 1000);
    root.setInterval(sincronizar, 5000);
    root.document.addEventListener('visibilitychange', () => { if (!root.document.hidden) sincronizar(); });
    pintar();
    sincronizar();
})(typeof window !== 'undefined' ? window : globalThis);
