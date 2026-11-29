(() => {
 'use strict';
 const menu = document.getElementById('menu-principal');
 const toggle = document.querySelector('[data-nav-toggle]');
 const backdrop = document.querySelector('[data-nav-backdrop]');
 const closeButton = document.querySelector('[data-nav-close]');
 if (!menu || !toggle || !backdrop || !closeButton) return;
 const main = document.querySelector('.layout > .main');
 const media = window.matchMedia('(max-width: 900px)');
 let opened = false;
 let mainWasInert = false;
 function controls() {
  return Array.from(menu.querySelectorAll('a[href],button:not([disabled]),input:not([disabled]),select:not([disabled]),textarea:not([disabled]),[tabindex="0"]')).filter(el => !el.hidden && el.getClientRects().length);
 }
 function close({restoreFocus = true} = {}) {
  const wasOpened = opened;
  opened = false;
  toggle.setAttribute('aria-expanded', 'false');
  menu.classList.remove('is-menu-open');
  backdrop.hidden = true;
  document.body.classList.remove('ihg-navigation-open');
  if (main && wasOpened) main.inert = mainWasInert;
  if (media.matches) { menu.inert = true; menu.setAttribute('aria-hidden', 'true'); }
  else { menu.inert = false; menu.removeAttribute('aria-hidden'); }
  if (restoreFocus && wasOpened && media.matches) toggle.focus();
 }
 function open() {
  if (!media.matches || opened) return;
  opened = true;
  mainWasInert = main ? main.inert : false;
  if (main) main.inert = true;
  toggle.setAttribute('aria-expanded', 'true');
  menu.inert = false;
  menu.removeAttribute('aria-hidden');
  menu.classList.add('is-menu-open');
  backdrop.hidden = false;
  document.body.classList.add('ihg-navigation-open');
  closeButton.focus();
 }
 toggle.hidden = false;
 toggle.addEventListener('click', () => opened ? close() : open());
 closeButton.addEventListener('click', () => close());
 backdrop.addEventListener('click', () => close());
 document.addEventListener('keydown', event => {
  if (!opened) return;
  if (event.key === 'Escape') { event.preventDefault(); close(); return; }
  if (event.key !== 'Tab') return;
  const items = controls();
  if (!items.length) { event.preventDefault(); closeButton.focus(); return; }
  const first = items[0], last = items.at(-1);
  if (event.shiftKey && (document.activeElement === first || !menu.contains(document.activeElement))) { event.preventDefault(); last.focus(); }
  else if (!event.shiftKey && (document.activeElement === last || !menu.contains(document.activeElement))) { event.preventDefault(); first.focus(); }
 });
 menu.addEventListener('click', event => { if (event.target.closest('a[href]') && media.matches) close({restoreFocus:false}); });
 media.addEventListener('change', () => close({restoreFocus:false}));
 window.addEventListener('pageshow', () => close({restoreFocus:false}));
 document.documentElement.classList.add('navigation-ready');
 close({restoreFocus:false});
 window.IhgNavigation = Object.freeze({open, close, isOpen: () => opened});
})();
