(function (root, factory) {
 'use strict';
 const reglas = factory();
 if (typeof module === 'object' && module.exports) module.exports = reglas;
 if (root) root.IhgDatosCliente = reglas;
 if (typeof document === 'undefined') return;
 document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('[data-nacimiento-cliente]').forEach(campo => {
   const hoy = campo.max;
   const edad = campo.form.querySelector('[data-edad-cliente]');
   const actualizar = () => {
    campo.setCustomValidity(campo.value ? reglas.errorNacimiento(campo.value, hoy) : '');
    const anios = reglas.edad(campo.value, hoy);
    if (edad) edad.textContent = anios === null ? (campo.value ? 'Revisa la fecha de nacimiento' : 'Ingresa la fecha para calcular la edad') : anios + (anios === 1 ? ' año' : ' años');
   };
   campo.addEventListener('input', actualizar);
   campo.addEventListener('change', actualizar);
   actualizar();
  });
 });
})(typeof globalThis === 'undefined' ? null : globalThis, function () {
 'use strict';
 function fecha(valor) {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(valor || '');
  if (!m) return null;
  const [a, mes, dia] = m.slice(1).map(Number);
  const bisiesto = a % 4 === 0 && (a % 100 !== 0 || a % 400 === 0);
  const dias = [31, bisiesto ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
  return a >= 1 && mes >= 1 && mes <= 12 && dia >= 1 && dia <= dias[mes - 1] ? [a, mes, dia] : null;
 }
 function errorNacimiento(valor, hoy) {
  if (!fecha(valor) || !fecha(hoy) || valor > hoy) return 'La fecha de nacimiento debe ser válida y no puede ser futura.';
  return '';
 }
 function edad(valor, hoy) {
  if (errorNacimiento(valor, hoy)) return null;
  const n = fecha(valor), h = fecha(hoy);
  return h[0] - n[0] - (h[1] < n[1] || (h[1] === n[1] && h[2] < n[2]) ? 1 : 0);
 }
 function errorCelular(valor, obligatorio) {
  if (!valor) return obligatorio ? 'Ingresa el celular.' : '';
  return /^9[0-9]{8}$/.test(valor) ? '' : 'El celular debe tener 9 dígitos y comenzar con 9, sin espacios ni símbolos.';
 }
 return { fecha, edad, errorNacimiento, errorCelular };
});
