document.addEventListener('DOMContentLoaded', function () {
 'use strict';
 const almacen = document.getElementById('ejercicios');
 const lista = document.getElementById('filasEjercicios');
 const agregar = document.getElementById('agregarEjercicio');
 const vacio = document.getElementById('ejerciciosVacios');
 const estado = document.getElementById('ejerciciosEstado');
 if (!almacen || !lista || !agregar) return;
 const form = almacen.closest('form');
 let siguienteId = 0;
 function serializar() {
  almacen.value = Array.from(lista.children).map(function (fila) {
   return Array.from(fila.querySelectorAll('input')).map(function (input) { return input.value.trim(); }).join('|');
  }).join('\n');
 }
 function actualizar() {
  const filas = Array.from(lista.children);
  filas.forEach(function (fila, indice) {
   fila.querySelector('legend').textContent = 'Ejercicio ' + (indice + 1);
   fila.querySelector('button').setAttribute('aria-label', 'Quitar ejercicio ' + (indice + 1));
  });
  vacio.hidden = filas.length > 0;
  agregar.disabled = filas.length >= 30;
  estado.textContent = filas.length === 0 ? '' : filas.length + (filas.length === 1 ? ' ejercicio agregado.' : ' ejercicios agregados.') + (filas.length >= 30 ? ' Alcanzaste el máximo de 30 ejercicios.' : '');
  serializar();
 }
 function crear(valores, enfocar) {
  if (lista.children.length >= 30) return;
  const id = ++siguienteId;
  const fila = document.createElement('fieldset');
  fila.className = 'exercise-row';
  fila.innerHTML = '<legend></legend><div class="exercise-row-fields"><div class="field"><label>Nombre del ejercicio</label><input type="text" data-campo="nombre" required maxlength="100" placeholder="Ejemplo: Sentadilla"></div><div class="field"><label>Series</label><input type="number" data-campo="series" required min="1" max="50" step="1" inputmode="numeric"></div><div class="field"><label>Repeticiones</label><input type="text" data-campo="repeticiones" required maxlength="50" placeholder="Ejemplo: 12"></div><div class="field"><label>Descanso (segundos)</label><input type="number" data-campo="descanso" required min="0" max="1800" step="1" inputmode="numeric"></div><button class="mod-btn secondary exercise-remove" type="button">Quitar</button></div>';
  const campos = Array.from(fila.querySelectorAll('input'));
  const datos = valores || ['', '3', '12', '60'];
  campos.forEach(function (input, indice) {
   input.id = 'ejercicio-' + id + '-' + input.dataset.campo;
   input.previousElementSibling.htmlFor = input.id;
   input.value = datos[indice] == null ? '' : datos[indice];
   input.addEventListener('input', function () {
    input.setCustomValidity(/[|\r\n]/.test(input.value) ? 'Escribe este dato sin saltos de línea ni el carácter |.' : '');
    serializar();
   });
  });
  fila.querySelector('button').addEventListener('click', function () {
   const siguiente = fila.nextElementSibling || fila.previousElementSibling;
   fila.remove(); actualizar();
   if (siguiente) siguiente.querySelector('input').focus(); else agregar.focus();
  });
  lista.appendChild(fila); actualizar();
  if (enfocar) campos[0].focus();
 }
 const existentes = almacen.value.trim();
 if (existentes) existentes.split(/\r?\n/).filter(function (linea) { return linea.trim(); }).forEach(function (linea) { crear(linea.split('|').map(function (v) { return v.trim(); }), false); });
 actualizar();
 agregar.addEventListener('click', function () { crear(null, true); });
 form.addEventListener('submit', function (evento) {
  serializar();
  if (evento.submitter && evento.submitter.name === 'publicar' && evento.submitter.value === 'true' && !lista.children.length) {
   evento.preventDefault();
   estado.textContent = 'Agrega al menos un ejercicio antes de publicar la rutina.';
   agregar.focus();
  }
 });
});
