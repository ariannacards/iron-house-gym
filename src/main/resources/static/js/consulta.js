(function (global, factory) {
    'use strict';
    const api = factory();
    if (typeof module === 'object' && module.exports) module.exports = api;
    global.IhgConsulta = api;
    if (typeof document !== 'undefined') {
        document.addEventListener('DOMContentLoaded', () => api.iniciar(document));
    }
}(typeof window !== 'undefined' ? window : globalThis, function () {
    'use strict';
    const listas = new Set([
        '/usuarios', '/clientes', '/membresias', '/solicitudes-baja', '/tipos-membresia',
        '/movimientos', '/mis-clientes', '/rutinas', '/seguimiento', '/mi-historial',
        '/ejercicios-catalogo', '/comunicados'
    ]);
    const prefijo = 'ihg:retorno:';
    let identificador = 0;

    function normalizar(valor) {
        return String(valor || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();
    }

    function retornoSeguro(valor, ruta, origen) {
        try {
            const url = new URL(valor, origen);
            if (url.origin !== origen || url.username || url.password || url.pathname !== ruta || !listas.has(ruta)) return null;
            return url.pathname + url.search;
        } catch (_) {
            return null;
        }
    }

    function filtrarOpciones(select, consulta) {
        const seleccion = select.value;
        const termino = normalizar(consulta);
        let coincidencias = 0;
        Array.from(select.options).forEach(opcion => {
            const coincide = !opcion.disabled && (!termino || normalizar(opcion.textContent).includes(termino));
            opcion.hidden = Boolean(opcion.value) && !coincide && opcion.value !== seleccion;
            if (opcion.value && coincide) coincidencias++;
        });
        select.value = seleccion;
        return coincidencias;
    }

    function inicializarSelectores(contenedor) {
        const elementos = contenedor.matches && contenedor.matches('select')
            ? [contenedor] : Array.from(contenedor.querySelectorAll('select'));
        elementos.forEach(select => {
            if (select.dataset.consultaSelector || select.multiple || (select.options.length <= 12 && !select.hasAttribute('data-buscable'))) return;
            select.dataset.consultaSelector = 'true';
            const doc = select.ownerDocument;
            const bloque = doc.createElement('div');
            const etiqueta = doc.createElement('label');
            const entrada = doc.createElement('input');
            const ayuda = doc.createElement('small');
            bloque.className = 'consulta-selector';
            entrada.type = 'search';
            entrada.autocomplete = 'off';
            entrada.id = 'ihg-buscar-selector-' + (++identificador);
            entrada.placeholder = 'Escribe un nombre o código';
            etiqueta.htmlFor = entrada.id;
            const fuente = select.labels && select.labels[0];
            const nombre = (fuente
                ? Array.from(fuente.childNodes).filter(n => n.nodeType === 3).map(n => n.textContent).join(' ')
                : select.getAttribute('aria-label')) || 'opciones';
            etiqueta.textContent = 'Buscar en ' + nombre.replace(/\*/g, '').trim();
            ayuda.id = entrada.id + '-ayuda';
            ayuda.setAttribute('role', 'status');
            entrada.setAttribute('aria-describedby', ayuda.id);
            entrada.disabled = select.disabled;
            select.dataset.consultaBusqueda = entrada.id;
            function filtrar() {
                const cantidad = filtrarOpciones(select, entrada.value);
                ayuda.textContent = cantidad + ' coincidencia(s). La selección actual se conserva.';
            }
            entrada.addEventListener('input', filtrar);
            bloque.append(etiqueta, entrada, ayuda);
            const labelContenedor = select.closest('label');
            if (labelContenedor) {
                const grupo = doc.createElement('div');
                grupo.className = labelContenedor.className + ' consulta-combo';
                labelContenedor.before(grupo);
                grupo.append(bloque, labelContenedor);
            } else {
                select.before(bloque);
            }
            if (select.form) select.form.addEventListener('reset', () => {
                entrada.value = '';
                filtrarOpciones(select, '');
            });
            filtrar();
        });
    }

    function iniciarListas(doc) {
        doc.querySelectorAll('[data-listado-completo]').forEach(lista => {
            if (lista.dataset.paginadoServidor === 'true') return;
            const entrada = lista.querySelector('[data-buscar-listado]');
            if (!entrada) return;
            const filas = Array.from(lista.querySelectorAll('[data-fila-listado]'));
            const limpiar = lista.querySelector('[data-limpiar-listado]');
            const vacio = lista.querySelector('[data-sin-resultados-listado]');
            const contador = lista.querySelector('[data-contador-listado]');
            function filtrar() {
                const termino = normalizar(entrada.value);
                let visibles = 0;
                filas.forEach(fila => {
                    fila.hidden = !normalizar(fila.dataset.busqueda || fila.textContent).includes(termino);
                    if (!fila.hidden) visibles++;
                });
                if (vacio) vacio.hidden = visibles !== 0;
                if (contador) contador.textContent = visibles + ' resultado(s)';
            }
            entrada.addEventListener('input', filtrar);
            if (limpiar) limpiar.addEventListener('click', () => {
                entrada.value = '';
                filtrar();
                entrada.focus();
            });
            filtrar();
        });
    }

    function iniciarRetornos(doc) {
        const origen = location.origin;
        try {
            doc.querySelectorAll('a[href]').forEach(enlace => {
                const destino = new URL(enlace.href, origen);
                if (destino.origin !== origen || !listas.has(destino.pathname) || !/volver|cancelar|regresar/i.test(enlace.textContent)) return;
                const guardado = retornoSeguro(sessionStorage.getItem(prefijo + destino.pathname), destino.pathname, origen);
                if (guardado) enlace.setAttribute('href', guardado);
            });
        } catch (_) {
            // El retorno fijo sigue funcionando si el almacenamiento no está disponible.
        }
        doc.addEventListener('click', event => {
            const enlace = event.target.closest && event.target.closest('a[href]');
            if (!enlace || !listas.has(location.pathname)) return;
            try {
                const destino = new URL(enlace.href, origen);
                if (destino.origin === origen && destino.pathname.startsWith(location.pathname + '/')) {
                    sessionStorage.setItem(prefijo + location.pathname, location.pathname + location.search);
                }
            } catch (_) {
                // La navegación no depende de guardar los filtros.
            }
        });
        doc.addEventListener('submit', event => {
            try {
                if (new URL(event.target.action, origen).pathname !== '/logout') return;
                for (const key of Object.keys(sessionStorage)) if (key.startsWith(prefijo)) sessionStorage.removeItem(key);
            } catch (_) {
                // Spring Security mantiene el control del cierre de sesión.
            }
        });
    }

    function iniciar(doc) {
        inicializarSelectores(doc);
        iniciarListas(doc);
        iniciarRetornos(doc);
        if (typeof MutationObserver === 'undefined') return;
        new MutationObserver(cambios => cambios.forEach(cambio => {
            if (cambio.type === 'attributes' && cambio.target.tagName === 'SELECT') {
                const entrada = doc.getElementById(cambio.target.dataset.consultaBusqueda);
                if (entrada && entrada.disabled !== cambio.target.disabled) entrada.disabled = cambio.target.disabled;
            }
            cambio.addedNodes.forEach(nodo => {
                if (nodo.nodeType === 1) inicializarSelectores(nodo);
            });
        })).observe(doc.body, {childList: true, subtree: true, attributes: true, attributeFilter: ['disabled']});
    }
    return {normalizar, retornoSeguro, filtrarOpciones, inicializarSelectores, iniciar};
}));
