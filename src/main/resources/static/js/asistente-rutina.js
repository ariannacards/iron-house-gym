(function (global, factory) {
    'use strict';
    const api = factory();
    if (typeof module === 'object' && module.exports) module.exports = api;
    if (typeof document !== 'undefined') document.addEventListener('DOMContentLoaded', () => api.iniciar(document));
}(typeof window !== 'undefined' ? window : globalThis, function () {
    'use strict';
    let siguienteId = 0;

    function serializarSesiones(filas) {
        return Array.from(filas).map(fila => {
            const original = String(fila.original == null ? '' : fila.original);
            const indice = original === '' ? null : Number(original);
            if (indice !== null && (!Number.isSafeInteger(indice) || indice < 0)) throw new Error('La sesión no tiene una referencia válida.');
            return { indiceOriginal: indice, nombre: String(fila.nombre == null ? '' : fila.nombre) };
        });
    }

    function moverElemento(lista, desde, direccion) {
        const resultado = Array.from(lista);
        const destino = direccion === 'arriba' ? desde - 1 : direccion === 'abajo' ? desde + 1 : desde;
        if (!Number.isInteger(desde) || desde < 0 || desde >= resultado.length || destino < 0 || destino >= resultado.length) return resultado;
        const elemento = resultado.splice(desde, 1)[0];
        resultado.splice(destino, 0, elemento);
        return resultado;
    }

    function iniciar(doc) {
        const form = doc.querySelector('[data-asistente-form]');
        if (!form || form.dataset.asistenteListo) return;
        form.dataset.asistenteListo = 'true';
        const sesiones = form.querySelector('[data-lista-sesiones]');
        const ejercicios = form.querySelector('[data-lista-ejercicios]');
        const status = form.querySelector('[data-asistente-status]');
        const avisar = texto => { if (status) status.textContent = texto; };

        function botonesOrden(filas, atributo) {
            filas.forEach((fila, index) => {
                const arriba = fila.querySelector('[' + atributo + '="arriba"]');
                const abajo = fila.querySelector('[' + atributo + '="abajo"]');
                if (arriba) { arriba.value = index + ':arriba'; arriba.disabled = index === 0; }
                if (abajo) { abajo.value = index + ':abajo'; abajo.disabled = index === filas.length - 1; }
            });
        }

        function renumerarSesiones() {
            if (!sesiones) return;
            const filas = Array.from(sesiones.querySelectorAll('.asistente-sesion-fila'));
            filas.forEach((fila, index) => {
                const input = fila.querySelector('[data-nombre-sesion]');
                const label = fila.querySelector('[data-etiqueta-sesion]');
                input.name = 'sesiones[' + index + '].nombre';
                if (!input.id) input.id = 'asistente-sesion-' + (++siguienteId);
                label.htmlFor = input.id;
                label.textContent = 'Sesión ' + (index + 1);
                const quitar = fila.querySelector('[data-quitar-sesion]');
                if (quitar) quitar.value = String(index);
            });
            botonesOrden(filas, 'data-mover-sesion');
            const vacio = form.querySelector('[data-sesiones-vacio]');
            if (vacio) vacio.hidden = filas.length > 0;
            const agregar = form.querySelector('[data-agregar-sesion]');
            if (agregar) agregar.disabled = filas.length >= 50;
        }

        function renumerarEjercicios() {
            if (!ejercicios) return;
            const filas = Array.from(ejercicios.querySelectorAll('.asistente-ejercicio'));
            filas.forEach((fila, index) => {
                const numero = fila.querySelector('[data-etiqueta-ejercicio]');
                if (numero) numero.textContent = 'Ejercicio ' + (index + 1);
                fila.querySelectorAll('[data-ejercicio-campo]').forEach(input => {
                    const campo = input.dataset.ejercicioCampo;
                    input.name = 'ejercicios[' + index + '].' + campo;
                    if (!input.id) input.id = 'asistente-campo-' + (++siguienteId);
                    const label = fila.querySelector('[data-label-campo="' + campo + '"]');
                    if (label) label.htmlFor = input.id;
                });
                const quitar = fila.querySelector('[data-quitar-ejercicio]');
                if (quitar) quitar.value = String(index);
            });
            botonesOrden(filas, 'data-mover-ejercicio');
            const vacio = form.querySelector('[data-ejercicios-vacio]');
            if (vacio) vacio.hidden = filas.length > 0;
            const agregar = form.querySelector('[data-agregar-ejercicio]');
            if (agregar) agregar.disabled = filas.length >= 200;
        }

        function moverFila(fila, contenedor, direccion) {
            const filas = Array.from(contenedor.children);
            const ordenadas = moverElemento(filas, filas.indexOf(fila), direccion);
            ordenadas.forEach(elemento => contenedor.appendChild(elemento));
        }

        form.addEventListener('click', event => {
            const boton = event.target.closest('button');
            if (!boton) return;
            if (boton.hasAttribute('data-agregar-sesion') && sesiones) {
                event.preventDefault();
                if (sesiones.children.length >= 50) return;
                const copia = doc.getElementById('asistente-sesion').content.cloneNode(true);
                sesiones.appendChild(copia); renumerarSesiones();
                sesiones.lastElementChild.querySelector('input').focus(); avisar('Sesión agregada.');
            } else if (boton.hasAttribute('data-quitar-sesion') && sesiones) {
                event.preventDefault(); boton.closest('.asistente-sesion-fila').remove(); renumerarSesiones(); avisar('Sesión retirada de esta planificación.');
            } else if (boton.dataset.moverSesion && sesiones) {
                event.preventDefault(); moverFila(boton.closest('.asistente-sesion-fila'), sesiones, boton.dataset.moverSesion); renumerarSesiones(); boton.focus();
            } else if (boton.hasAttribute('data-agregar-ejercicio') && ejercicios) {
                event.preventDefault();
                if (ejercicios.children.length >= 200) return;
                ejercicios.appendChild(doc.getElementById('asistente-ejercicio').content.cloneNode(true)); renumerarEjercicios();
                const nueva = ejercicios.lastElementChild;
                if (globalThis.IhgConsulta) globalThis.IhgConsulta.inicializarSelectores(nueva);
                nueva.querySelector('select').focus(); avisar('Ejercicio agregado.');
            } else if (boton.hasAttribute('data-quitar-ejercicio') && ejercicios) {
                event.preventDefault(); boton.closest('.asistente-ejercicio').remove(); renumerarEjercicios(); avisar('Ejercicio retirado de esta sesión.');
            } else if (boton.dataset.moverEjercicio && ejercicios) {
                event.preventDefault(); moverFila(boton.closest('.asistente-ejercicio'), ejercicios, boton.dataset.moverEjercicio); renumerarEjercicios(); boton.focus();
            }
        });
        form.addEventListener('change', event => {
            const select = event.target;
            if (!select.matches('[data-ejercicio-campo="catalogoId"]')) return;
            const summary = select.closest('.asistente-ejercicio').querySelector('summary');
            let nombre = summary.querySelector('strong');
            if (!nombre) { nombre = doc.createElement('strong'); summary.appendChild(nombre); }
            nombre.textContent = select.value ? select.options[select.selectedIndex].textContent : '';
        });
        form.addEventListener('invalid', event => {
            const grupo = event.target.closest('details');
            if (grupo) grupo.open = true;
        }, true);
        form.addEventListener('submit', () => {
            renumerarSesiones();renumerarEjercicios();
            const hidden = form.querySelector('[data-sesiones-json]');
            if (sesiones && hidden) hidden.value = JSON.stringify(serializarSesiones(Array.from(sesiones.children).map(fila => ({original: fila.dataset.original, nombre: fila.querySelector('[data-nombre-sesion]').value}))));
        });
        renumerarSesiones();renumerarEjercicios();
        form.querySelectorAll('.asistente-error').forEach(error => {
            const field = error.closest('.field');
            if (!field) return;
            const input = field.querySelector('input,select,textarea');
            if (input) { error.id = error.id || 'asistente-error-' + (++siguienteId); input.setAttribute('aria-invalid', 'true');input.setAttribute('aria-describedby', error.id); }
        });
    }
    return {serializarSesiones, moverElemento, iniciar};
}));
