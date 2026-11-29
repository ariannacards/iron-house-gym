(function () {
 'use strict';
 const propios = new WeakMap();
 const visitados = new WeakSet();
 let contador = 0;
 function visible(campo) {
  return !campo.disabled && !campo.readOnly && campo.type !== 'hidden' && !campo.closest('[hidden]') && campo.getClientRects().length > 0;
 }
 function control(campo) {
  return campo && campo.matches && campo.matches('input,textarea,select') && !['hidden','submit','button','reset','checkbox','radio','search'].includes(campo.type) && !!campo.form;
 }
 function etiqueta(campo) {
  const label = campo.labels && campo.labels[0];
  return (campo.dataset.label || (label && label.textContent) || campo.getAttribute('aria-label') || 'este campo').replace(/\*/g, '').replace(/\s+/g, ' ').trim();
 }
 function requerido(campo) {
  return campo.required || (campo.form && campo.form.id === 'wizardForm' && campo.labels && Array.from(campo.labels).some(function (label) { return label.textContent.includes('*'); }));
 }
 function esClave(campo) {
  return campo.type === 'password' || /password|contrasena/i.test(campo.name || campo.id);
 }
 function esConfirmacion(campo) {
  return /confirm/i.test(campo.name || campo.id) && esClave(campo);
 }
 function claveNueva(campo) {
  return campo.form.querySelector('#passwordNueva,[name="passwordNueva"],#nueva,[name="nueva"],#nuevaPassword,[name="nuevaPassword"]');
 }
 function errorCorreo(valor) {
  if (/\s/.test(valor)) return 'El correo electrónico no puede contener espacios.';
  const partes = valor.split('@');
  if (partes.length === 1) return 'Falta el signo @. Escribe un correo como nombre@dominio.com.';
  if (partes.length !== 2) return 'El correo electrónico debe contener un solo signo @.';
  const usuario = partes[0], dominio = partes[1];
  if (!usuario) return 'Escribe el nombre de usuario antes del signo @.';
  if (!dominio) return 'Escribe el dominio después del signo @, por ejemplo correo.com.';
  if (!/^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+$/.test(usuario) || usuario.startsWith('.') || usuario.endsWith('.') || usuario.includes('..')) return 'Revisa el nombre de usuario antes del signo @.';
  const segmentos = dominio.split('.');
  if (segmentos.length < 2) return 'Agrega la extensión del dominio, por ejemplo .com, .pe o .org.';
  if (!segmentos[0]) return 'Escribe el nombre del dominio después de @, antes de la extensión.';
  if (!/^[A-Za-z]{2,}$/.test(segmentos[segmentos.length - 1])) return 'La extensión del dominio debe tener al menos dos letras, por ejemplo .com o .pe.';
  if (segmentos.some(function (parte) { return !/^[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?$/.test(parte); })) return 'Revisa el dominio: usa letras, números y guiones entre sus partes, sin puntos consecutivos.';
  return '';
 }
 function mensaje(campo) {
  const valor = campo.value;
  const vacio = valor.trim() === '';
  const nombre = etiqueta(campo);
  if (vacio && requerido(campo)) {
   if (campo.type === 'email') return 'Ingresa tu correo electrónico.';
   if (esConfirmacion(campo)) return 'Confirma la nueva contraseña.';
   if (esClave(campo)) {
    if (/actual/i.test(campo.name || campo.id)) return 'Ingresa tu contraseña actual.';
    if (/nueva/i.test(campo.name || campo.id)) return 'Ingresa la nueva contraseña.';
    return 'Ingresa tu contraseña.';
   }
   if (campo.tagName === 'SELECT') return 'Selecciona una opción para «' + nombre + '».';
   return 'Completa el campo «' + nombre + '».';
  }
  if (vacio) return '';
  if (campo.type === 'email') {
   const error = errorCorreo(valor);
   if (error) return error;
  }
  if (esConfirmacion(campo)) {
   const nueva = claveNueva(campo);
   if (nueva && (nueva.dataset.politicaPassword ? valor.normalize('NFC') !== nueva.value.normalize('NFC') : valor !== nueva.value)) return 'La confirmación no coincide con la nueva contraseña.';
  }
  if (campo.minLength > 0 && valor.length < campo.minLength) return (esClave(campo) ? 'La contraseña' : 'El campo «' + nombre + '»') + ' debe tener al menos ' + campo.minLength + ' caracteres.';
  if (campo.maxLength > 0 && valor.length > campo.maxLength) return (esClave(campo) ? 'La contraseña' : 'El campo «' + nombre + '»') + ' no puede superar los ' + campo.maxLength + ' caracteres.';
  const v = campo.validity;
  if (v.badInput) return campo.type === 'date' ? 'Ingresa una fecha válida.' : 'Ingresa un número válido para «' + nombre + '».';
  if (v.rangeUnderflow) return campo.type === 'date' ? 'La fecha debe ser igual o posterior a ' + campo.min + '.' : 'El valor mínimo para «' + nombre + '» es ' + campo.min + '.';
  if (v.rangeOverflow) return campo.type === 'date' ? 'La fecha no puede ser posterior a ' + campo.max + '.' : 'El valor máximo para «' + nombre + '» es ' + campo.max + '.';
  if (v.stepMismatch) return campo.step === '1' ? 'Ingresa un número entero para «' + nombre + '».' : 'Revisa el incremento permitido para «' + nombre + '».';
  if (v.patternMismatch) return campo.title || 'Revisa el formato del campo «' + nombre + '».';
  if (v.typeMismatch) return campo.type === 'email' ? 'Revisa el formato de tu correo electrónico.' : 'Revisa el formato del campo «' + nombre + '».';
  if (v.customError) return campo.validationMessage;
  return '';
 }
 function pintar(campo, texto) {
  let id = campo.dataset.errorValidacion;
  let salida = id && document.getElementById(id);
  if (!salida && texto) {
   id = 'error-campo-' + (++contador);
   salida = document.createElement('span');
   salida.id = id;
   salida.className = 'validacion-campo';
   salida.setAttribute('aria-live', 'polite');
   campo.dataset.errorValidacion = id;
   const wrapper = campo.closest('.password-wrapper,.password-row');
   (wrapper || campo).insertAdjacentElement('afterend', salida);
   const previos = (campo.getAttribute('aria-describedby') || '').split(/\s+/).filter(Boolean);
   if (!previos.includes(id)) previos.push(id);
   campo.setAttribute('aria-describedby', previos.join(' '));
  }
  campo.setAttribute('aria-invalid', texto ? 'true' : 'false');
  if (salida) { salida.textContent = texto; salida.hidden = !texto; }
 }
 function validar(campo, mostrar) {
  if (!control(campo) || !visible(campo)) return '';
  const anterior = propios.get(campo);
  if (anterior && campo.validationMessage === anterior) campo.setCustomValidity('');
  propios.delete(campo);
  // Los validadores específicos de otros módulos conservan sus mensajes.
  if (campo.validity.customError) {
   if (mostrar) pintar(campo, campo.validationMessage);
   return campo.validationMessage;
  }
  const texto = mensaje(campo);
  if (texto) { campo.setCustomValidity(texto); propios.set(campo, texto); }
  if (mostrar) pintar(campo, texto);
  return texto;
 }
 function visibles(form) {
  return Array.from(form.querySelectorAll('input,textarea,select')).filter(function (campo) { return control(campo) && visible(campo); });
 }
 function revisarVisibles(form) {
  let primero = null;
  visibles(form).forEach(function (campo) { visitados.add(campo); if (validar(campo, true) && !primero) primero = campo; });
  return primero;
 }
 document.addEventListener('blur', function (evento) {
  const campo = evento.target;
  if (control(campo) && visible(campo)) { visitados.add(campo); validar(campo, true); }
 }, true);
 document.addEventListener('input', function (evento) {
  const campo = evento.target;
  if (!control(campo)) return;
  validar(campo, visitados.has(campo));
  if (/nueva/i.test(campo.name || campo.id) && esClave(campo)) {
   visibles(campo.form).filter(esConfirmacion).forEach(function (confirmacion) { validar(confirmacion, visitados.has(confirmacion)); });
  }
 }, true);
 document.addEventListener('change', function (evento) {
  if (control(evento.target)) validar(evento.target, visitados.has(evento.target));
 }, true);
 let focoPendiente = false;
 document.addEventListener('invalid', function (evento) {
  const campo = evento.target;
  if (!control(campo) || !visible(campo)) return;
  visitados.add(campo); validar(campo, true);
  evento.preventDefault();
  if (!focoPendiente) {
   focoPendiente = true;
   requestAnimationFrame(function () { campo.focus(); focoPendiente = false; });
  }
 }, true);
 document.addEventListener('submit', function (evento) {
  const primero = revisarVisibles(evento.target);
  if (primero) { evento.preventDefault(); primero.focus(); }
 }, true);
 // El asistente de registro conserva sus validaciones y sólo revisa el paso visible.
 document.addEventListener('click', function (evento) {
  const boton = evento.target.closest && evento.target.closest('#continuar1,#continuar2');
  if (boton && boton.form && boton.form.id === 'wizardForm') revisarVisibles(boton.form);
 }, true);
}());
