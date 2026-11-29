(() => {
 'use strict';
 let dialog, activeResolve, lastFocus;
 function ensureDialog() {
  if (dialog) return dialog;
  dialog = document.createElement('dialog');
  dialog.className = 'ihg-dialog';
  dialog.setAttribute('aria-labelledby', 'ihg-dialog-title');
  dialog.setAttribute('aria-describedby', 'ihg-dialog-description');
  dialog.innerHTML = '<div class="ihg-dialog-body"><p class="ihg-dialog-eyebrow">IRON HOUSE GYM</p><h2 id="ihg-dialog-title"></h2><p id="ihg-dialog-description" class="ihg-dialog-description"></p></div><div class="ihg-dialog-actions"><button type="button" data-ihg-cancel>Cancelar</button><button type="button" data-ihg-ok>Confirmar</button></div>';
  document.body.append(dialog);
  dialog.querySelector('[data-ihg-cancel]').addEventListener('click', () => finish(false));
  dialog.querySelector('[data-ihg-ok]').addEventListener('click', () => finish(true));
  dialog.addEventListener('cancel', event => { event.preventDefault(); finish(false); });
  dialog.addEventListener('click', event => {
   if (event.target !== dialog) return;
   const rect = dialog.getBoundingClientRect();
   if (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom) finish(false);
  });
  dialog.addEventListener('keydown', event => {
   if (event.key !== 'Tab') return;
   const buttons = Array.from(dialog.querySelectorAll('button')).filter(b => !b.hidden && !b.disabled);
   const first = buttons[0], last = buttons.at(-1);
   if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
   else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
  });
  return dialog;
 }
 function finish(value) {
  if (!activeResolve) return;
  const resolve = activeResolve;
  activeResolve = null;
  dialog.close();
  if (lastFocus?.isConnected) lastFocus.focus();
  resolve(value);
 }
 function open(options) {
  if (activeResolve) return Promise.resolve(false);
  ensureDialog();
  lastFocus = document.activeElement;
  dialog.querySelector('#ihg-dialog-title').textContent = options.title || 'Confirmar acción';
  dialog.querySelector('#ihg-dialog-description').textContent = options.message || '';
  const cancel = dialog.querySelector('[data-ihg-cancel]');
  cancel.textContent = options.cancelText || 'Cancelar';
  cancel.hidden = options.messageOnly === true;
  const ok = dialog.querySelector('[data-ihg-ok]');
  ok.textContent = options.confirmText || (options.messageOnly ? 'Entendido' : 'Confirmar');
  return new Promise(resolve => { activeResolve = resolve; dialog.showModal(); (cancel.hidden ? ok : cancel).focus(); });
 }
 window.IhgUI = Object.freeze({
  confirm: options => open(options),
  message: (message, title = 'Revisa la información') => open({ title, message, messageOnly: true })
 });
 async function rutinaCompleta(form) {
  const url = new URL(form.action, location.href);
  url.pathname = url.pathname.replace(/\/publicar$/, '');
  const response = await fetch(url, { credentials: 'same-origin', cache: 'no-store', headers: { Accept: 'text/html' } });
  if (!response.ok || new URL(response.url).pathname !== url.pathname) throw new Error('No se pudo revisar la rutina. Comprueba tu sesión y vuelve a intentarlo.');
  const doc = new DOMParser().parseFromString(await response.text(), 'text/html');
  const sesiones = Array.from(doc.querySelectorAll('[data-publicacion-sesion]'));
  if (!sesiones.length) throw new Error('Agrega al menos una sesión con ejercicios y guarda el borrador antes de publicar.');
  if (sesiones.some(s => !s.querySelector('[data-publicacion-ejercicio]'))) throw new Error('Cada sesión debe tener al menos un ejercicio. Completa y guarda el borrador antes de publicar.');
 }
 // Captura antes de la bitácora: cancelar nunca marca el formulario como enviado.
 document.addEventListener('submit', async event => {
  const form = event.target;
  if (!(form instanceof HTMLFormElement) || form.method.toLowerCase() !== 'post') return;
  if (form.dataset.ihgSending === 'true' || form.dataset.ihgPending === 'true') { event.preventDefault(); event.stopImmediatePropagation(); return; }
  const submitter = event.submitter;
  // Un campo name="id" oculta form.id mediante las propiedades nombradas del DOM.
  const confirmBitacora = form.getAttribute('id') === 'bitacora-form' && submitter?.value === 'true';
  const requires = form.hasAttribute('data-confirm-title') || confirmBitacora;
  if (!requires || form.dataset.ihgApproved === 'true') { delete form.dataset.ihgApproved; return; }
  event.preventDefault();
  event.stopImmediatePropagation();
  // Si no terminó de iniciar la bitácora, confirmar permanece sin efecto.
  if (confirmBitacora ? (typeof form.validarBitacora !== 'function' || !form.validarBitacora(true)) : !form.reportValidity()) return;
  form.dataset.ihgPending = 'true';
  form.setAttribute('aria-busy', 'true');
  let accepted = false;
  try {
   if (form.hasAttribute('data-validar-rutina')) await rutinaCompleta(form);
   accepted = await open({
    title: confirmBitacora ? '¿Confirmar entrenamiento?' : form.dataset.confirmTitle,
    message: confirmBitacora ? 'El entrenamiento quedará registrado como realizado y no podrás editarlo después' : form.dataset.confirmMessage,
    cancelText: confirmBitacora ? 'Volver a editar' : 'Cancelar',
    confirmText: confirmBitacora ? 'Confirmar entrenamiento' : (form.dataset.confirmButton || 'Confirmar')
   });
  } catch (error) { await window.IhgUI.message(error.message, 'No se puede continuar'); }
  finally { delete form.dataset.ihgPending; form.removeAttribute('aria-busy'); }
  if (accepted) { form.dataset.ihgApproved = 'true'; form.requestSubmit(submitter || undefined); }
 }, true);
 // No deshabilitar el submitter: su nombre y valor deben viajar con el formulario.
 document.addEventListener('submit', event => {
  const form = event.target;
  if (!(form instanceof HTMLFormElement) || event.defaultPrevented || form.method.toLowerCase() !== 'post') return;
  form.dataset.ihgSending = 'true';
  form.setAttribute('aria-busy', 'true');
  form.querySelectorAll('button[type="submit"]').forEach(button => { button.setAttribute('aria-disabled', 'true'); button.classList.add('ihg-busy'); });
 });
 window.addEventListener('pageshow', () => document.querySelectorAll('form[data-ihg-sending]').forEach(form => {
  delete form.dataset.ihgSending;
  delete form.dataset.ihgPending;
  delete form.dataset.ihgApproved;
  delete form.dataset.enviado;
  form.removeAttribute('aria-busy');
  form.querySelectorAll('.ihg-busy').forEach(button => { button.removeAttribute('aria-disabled'); button.classList.remove('ihg-busy'); });
 }));
 // Solo habilitar una vez instaladas todas las interceptaciones.
 document.querySelectorAll('[data-confirm-control]').forEach(button => { button.disabled = false; });
})();
