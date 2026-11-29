document.addEventListener('DOMContentLoaded', () => {
 'use strict';
 const form = document.getElementById('planForm');
 const lista = document.getElementById('sesionesPlan');
 const opciones = document.getElementById('opcionesCatalogo');
 const agregarSesion = document.getElementById('agregarSesion');
 if (!form || !lista || !opciones || !agregarSesion) return;
 const aviso = document.createElement('p');
 aviso.className = 'mod-note';
 aviso.setAttribute('role', 'status');
 lista.after(aviso);
 const sesiones = () => Array.from(lista.children).filter(s => s.matches('.sesion-plan'));

 function indices() {
  const dias = sesiones();
  dias.forEach((sesion, i) => {
   sesion.querySelector('[data-campo="nombre"]').name = `sesiones[${i}].nombre`;
   sesion.querySelectorAll('.ejercicio-plan').forEach((ejercicio, j) => {
    ejercicio.querySelectorAll('[data-campo]').forEach(campo => {
     campo.name = `sesiones[${i}].ejercicios[${j}].${campo.dataset.campo}`;
    });
   });
   sesion.querySelector('[data-subir-sesion]').disabled = i === 0;
   sesion.querySelector('[data-bajar-sesion]').disabled = i === dias.length - 1;
  });
  aviso.textContent = `${dias.length} sesión(es) en este borrador.`;
 }

 function controles(sesion) {
  if (sesion.querySelector('[data-subir-sesion]')) return;
  for (const [campo, texto] of [['subirSesion', 'Subir sesión'], ['bajarSesion', 'Bajar sesión']]) {
   const boton = document.createElement('button');
   boton.type = 'button';boton.className = 'mod-btn secondary';
   boton.dataset[campo] = '';boton.textContent = texto;sesion.append(boton);
  }
 }

 function agregarEjercicio(sesion) {
  const ejercicio = document.createElement('div');
  ejercicio.className = 'form-grid ejercicio-plan';
  const label = document.createElement('label');
  label.className = 'field';label.append('Ejercicio del catálogo *');
  const select = document.createElement('select');
  select.required = true;select.dataset.campo = 'catalogoId';select.dataset.buscable = '';
  select.append(opciones.content.cloneNode(true));label.append(select);ejercicio.append(label);
  for (const [campo, titulo, min, max, valor] of [
   ['series', 'Series', 1, 50, 3], ['repeticiones', 'Repeticiones', 1, 1000, 12],
   ['descansoSegundos', 'Descanso en segundos', 0, 1800, 60]]) {
   const contenedor = document.createElement('label');
   contenedor.className = 'field';contenedor.append(titulo + ' *');
   const input = document.createElement('input');
   Object.assign(input, {type: 'number', min, max, step: 1, value: valor, required: true});
   input.dataset.campo = campo;contenedor.append(input);ejercicio.append(contenedor);
  }
  const instrucciones = document.createElement('label');
  instrucciones.className = 'field full';instrucciones.append('Instrucciones específicas');
  const texto = document.createElement('textarea');
  texto.maxLength = 2000;texto.dataset.campo = 'instrucciones';instrucciones.append(texto);ejercicio.append(instrucciones);
  const quitar = document.createElement('button');
  quitar.type = 'button';quitar.className = 'mod-btn secondary';quitar.dataset.quitarEjercicio = '';
  quitar.textContent = 'Quitar ejercicio';ejercicio.append(quitar);
  sesion.querySelector('.ejercicios-plan').append(ejercicio);
  window.IhgConsulta?.inicializarSelectores(ejercicio);
  indices();select.focus();
 }

 agregarSesion.addEventListener('click', () => {
  if (sesiones().length >= 50) { aviso.textContent = 'Máximo 50 sesiones por versión.';return; }
  const sesion = document.createElement('section');
  sesion.className = 'mod-panel sesion-plan';
  sesion.innerHTML = '<div class="field"><label>Nombre de sesión *<input data-campo="nombre" required maxlength="100" placeholder="Ejemplo: Día 1 — Tren inferior"></label></div><button class="mod-btn secondary" type="button" data-quitar-sesion>Quitar sesión del borrador</button><div class="ejercicios-plan"></div><button class="mod-btn secondary" type="button" data-agregar-ejercicio>Agregar ejercicio del catálogo</button>';
  lista.append(sesion);controles(sesion);indices();sesion.querySelector('[data-campo="nombre"]').focus();
 });

 lista.addEventListener('click', event => {
  const sesion = event.target.closest('.sesion-plan');
  if (!sesion) return;
  if (event.target.closest('[data-quitar-sesion]')) { sesion.remove();agregarSesion.focus(); }
  if (event.target.closest('[data-agregar-ejercicio]')) agregarEjercicio(sesion);
  if (event.target.closest('[data-quitar-ejercicio]')) {
   event.target.closest('.ejercicio-plan').remove();sesion.querySelector('[data-agregar-ejercicio]').focus();
  }
  if (event.target.closest('[data-subir-sesion]') && sesion.previousElementSibling) sesion.previousElementSibling.before(sesion);
  if (event.target.closest('[data-bajar-sesion]') && sesion.nextElementSibling) sesion.nextElementSibling.after(sesion);
  indices();
 });
 sesiones().forEach(controles);
 form.addEventListener('submit', indices);
 window.IhgConsulta?.inicializarSelectores(form);
 indices();
});
