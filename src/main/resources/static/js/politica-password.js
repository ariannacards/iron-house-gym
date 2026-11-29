(function (root) {
 'use strict';
 function errorLocal(valor) {
  if (!valor) return 'Ingresa la nueva contraseña.';
  const normal = valor.normalize('NFC');
  if (/[\p{White_Space}\u200B\uFEFF]/u.test(normal)) return 'La contraseña no debe contener espacios';
  const puntos = Array.from(normal);
  if (/[\u0000-\u001f\u007f-\u009f]/u.test(normal) || puntos.some(p => p.length === 1 && p.charCodeAt(0) >= 0xd800 && p.charCodeAt(0) <= 0xdfff)) return 'No uses saltos de línea ni caracteres no visibles.';
  if (puntos.length < 10) return 'La contraseña debe tener al menos 10 caracteres';
  if (new TextEncoder().encode(normal).length > 72) return 'La contraseña es demasiado larga. Usa una más corta.';
  return '';
 }
 function iniciar(doc) {
  const nueva = doc.getElementById('passwordNueva');
  const estado = doc.getElementById('password-seguridad');
  if (!nueva || !estado) return;
  const form = nueva.form;
  const campos = ['passwordActual', 'passwordNueva', 'confirmarPassword'].map(id => doc.getElementById(id));
  let version = 0;
  form.noValidate = true;
  function pintar(campo, mensaje) {
   const salida = doc.getElementById(campo.id + '-error');
   campo.setCustomValidity(mensaje);
   campo.setAttribute('aria-invalid', mensaje ? 'true' : 'false');
   salida.textContent = mensaje;
   salida.hidden = !mensaje;
  }
  function mensaje(campo) {
   if (campo === nueva) return errorLocal(campo.value);
   if (campo.id === 'passwordActual') return campo.value ? '' : 'Ingresa tu contraseña actual.';
   if (!campo.value) return 'Confirma la nueva contraseña.';
   return campo.value.normalize('NFC') === nueva.value.normalize('NFC') ? '' : 'La confirmación no coincide con la nueva contraseña.';
  }
  function validar(campo) { const texto = mensaje(campo); pintar(campo, texto); return texto; }
  function limpiarEstado() { estado.textContent = ''; estado.hidden = true; }
  campos.forEach(campo => {
   const salida = doc.getElementById(campo.id + '-error');
   // Solo un error devuelto por el servidor se presenta al cargar la página.
   campo.setAttribute('aria-invalid', salida.hidden ? 'false' : 'true');
   campo.addEventListener('input', () => {
    version++;
    pintar(campo, '');
    limpiarEstado();
    form.querySelectorAll('[data-form-error]').forEach(error => { error.hidden = true; });
   });
   campo.addEventListener('blur', () => { validar(campo); });
  });
  nueva.addEventListener('blur', async () => {
   const actual = ++version;
   limpiarEstado();
   if (mensaje(nueva)) return;
   const token = form.querySelector('input[name="_csrf"]');
   const destino = new URL(form.action, root.location.href);
   destino.pathname = destino.pathname.replace(/\/cambiar-password$/, '/seguridad/validar-password');
   if (destino.origin !== root.location.origin || !token) return;
   try {
    const respuesta = await root.fetch(destino.href, { method: 'POST', body: new URLSearchParams({ password: nueva.value, _csrf: token.value }), credentials: 'same-origin', cache: 'no-store', redirect: 'error' });
    if (!respuesta.ok) return;
    const resultado = await respuesta.json();
    if (actual !== version) return;
    pintar(nueva, resultado.valida ? '' : resultado.mensaje);
    if (resultado.valida) { estado.textContent = resultado.mensaje; estado.hidden = false; }
   } catch (_) { /* El backend vuelve a validar al guardar; no se muestra un éxito sin comprobar. */ }
  });
  form.addEventListener('submit', event => {
   version++;
   limpiarEstado();
   const invalidos = campos.filter(campo => validar(campo));
   if (invalidos.length) { event.preventDefault(); invalidos[0].focus(); }
  });
 }
 root.IhgPassword = { errorLocal, iniciar };
 if (typeof module !== 'undefined' && module.exports) module.exports = root.IhgPassword;
 if (typeof document !== 'undefined') iniciar(document);
})(typeof window !== 'undefined' ? window : globalThis);
