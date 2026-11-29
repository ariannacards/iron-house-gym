(() => {
 'use strict';
 document.querySelectorAll("[data-cliente-dni]").forEach(campo => {
  const validar = () => campo.setCustomValidity(!campo.value ? "Ingresa el DNI." : (/^[0-9]{8}$/.test(campo.value) ? "" : "El DNI debe contener exactamente 8 dígitos numéricos, sin espacios, letras ni símbolos."));
  campo.addEventListener("input", validar);validar();
 });
 document.querySelectorAll('[data-cliente-nombre],[data-cliente-documento]').forEach(campo => {
  const validar = () => {
   const valor=campo.value.trim();let error='';
   if(valor && campo.hasAttribute('data-cliente-nombre') && (!/\p{L}/u.test(valor)||!/^[\p{L}\p{M} .'-]+$/u.test(valor)))error='El nombre admite letras, espacios, punto, apóstrofo y guion.';
   if(valor && campo.hasAttribute('data-cliente-documento') && (!/[\p{L}\p{N}]/u.test(valor)||!/^[\p{L}\p{N}-]+$/u.test(valor)))error='El documento admite letras, números y guiones.';
   campo.setCustomValidity(error);
  };
  campo.addEventListener('input',validar);validar();
 });
})();
