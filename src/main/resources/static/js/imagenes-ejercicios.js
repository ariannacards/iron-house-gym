(() => {
 'use strict';
 document.querySelectorAll('[data-exercise-image]').forEach(image => {
  const fallback = image.closest('.exercise-visual')?.querySelector('[data-image-empty]');
  const unavailable = () => { image.hidden = true; if (fallback) fallback.hidden = false; };
  image.addEventListener('error', unavailable);
  if (image.complete && image.naturalWidth === 0) unavailable();
 });
})();
