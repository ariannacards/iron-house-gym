(function () {
 'use strict';

 // Estas funciones usan los valores realizados; nunca leen la prescripción.
 function agruparRegistros(registros) {
  const grupos = new Map();
  for (const registro of registros) {
   const clave = String(registro.ejercicioId ?? '');
   if (!grupos.has(clave)) grupos.set(clave, []);
   grupos.get(clave).push(registro);
  }
  for (const series of grupos.values()) {
   series.sort((a, b) => {
    const numero = r => Number.isInteger(Number(r.numero)) && Number(r.numero) > 0 ? Number(r.numero) : Number.POSITIVE_INFINITY;
    return numero(a) - numero(b);
   });
  }
  return grupos;
 }

 function resumenRegistro(registros, planificados) {
  const realizadas = registros.filter(r => r.repeticiones !== null && r.repeticiones !== undefined && r.repeticiones !== '');
  return {planificados:Math.max(0,Number(planificados)||0), realizados:new Set(realizadas.map(r => String(r.ejercicioId))).size, series:realizadas.length};
 }

 function renumerarSeries(registros) {
  const ordenados = [];
  for (const series of agruparRegistros(registros).values()) {
   series.forEach((serie, i) => ordenados.push({...serie,numero:String(i+1)}));
  }
  return ordenados;
 }

 function siguienteNumero(registros, ejercicioId) {
  const numeros = registros.filter(r => String(r.ejercicioId) === String(ejercicioId))
   .map(r => Number(r.numero)).filter(n => Number.isInteger(n) && n > 0);
  return Math.max(0, ...numeros) + 1;
 }

 function gruposDeSesion(registros, ejercicios) {
  const grupos = new Map(ejercicios.map(e => [String(e.id), []]));
  for (const [id, series] of agruparRegistros(registros)) grupos.set(id, series);
  return grupos;
 }

 function validarSeries(form, confirmar) {
  let primero;
  form.querySelectorAll('[data-field="repeticiones"]').forEach(input => {
   input.required = confirmar;
   const mensaje = confirmar && input.value === '' ? 'Ingresa las repeticiones realizadas.' :
    (input.validity.badInput || (input.value !== '' && (!Number.isInteger(Number(input.value)) || Number(input.value) < 0))) ? 'Ingresa un número entero igual o mayor que cero.' : '';
   input.setCustomValidity(mensaje);
   const error = input.closest('td').querySelector('[data-error-cliente]');
   if (mensaje) input.closest('td').querySelectorAll('[data-error-servidor]').forEach(e => {e.hidden = true;});
   if (error) { error.textContent = mensaje; error.hidden = !mensaje; }
   if (mensaje && !primero) primero = input;
  });
  return primero;
 }

 function leerFilas(filas) {
  return Array.from(filas).map(fila => {
   const registro = {};
   fila.querySelectorAll('[data-field]').forEach(input => {
    registro[input.dataset.field] = input.value === '' ? null : input.value;
   });
   return registro;
  });
 }

 function prepararEnvio(formData, registros) {
  for (const key of Array.from(formData.keys())) {
   if (key.startsWith('series[')) formData.delete(key);
  }
  formData.set('seriesJson', JSON.stringify(registros));
 }

 function marcarEnvio(form, event) {
  if (event.defaultPrevented) return false;
  if (form.dataset.enviado === 'true') {
   event.preventDefault();
   return false;
  }
  form.dataset.enviado = 'true';
  return true;
 }

 function ventanaSeries(total, pagina, tamano = 5) {
  const cantidad = Math.max(0, Math.floor(Number(total) || 0));
  const limite = Math.max(1, Math.floor(Number(tamano) || 5));
  const paginas = Math.max(1, Math.ceil(cantidad / limite));
  const actual = Math.max(0, Math.min(paginas - 1, Math.floor(Number(pagina) || 0)));
  return {pagina:actual,paginas,inicio:actual * limite,fin:Math.min(cantidad,(actual + 1) * limite)};
 }

 if (typeof module === 'object' && module.exports) {
  module.exports = {agruparRegistros, gruposDeSesion, validarSeries, siguienteNumero, leerFilas, prepararEnvio, marcarEnvio, ventanaSeries, resumenRegistro, renumerarSeries};
 }
 if (typeof document === 'undefined') return;

 document.addEventListener('DOMContentLoaded', () => {
  const form = document.getElementById('bitacora-form');
  if (!form) return;
  const body = document.getElementById('series-reales');
  const template = document.getElementById('fila-serie');
  const aviso = document.getElementById('aviso-series');
  const prescripcion = Array.from(document.querySelectorAll('[data-plan-ejercicio]'));
  const filas = () => Array.from(body.querySelectorAll('[data-serie]'));
  const estados = new Map();
  const paginadores = new WeakMap();

  function mostrarFila(row) {
   const grupo = row?.closest('details[data-ejercicio]');
   if (!grupo) return;
   grupo.open = true;
   const lista = Array.from(grupo.querySelectorAll('[data-serie]'));
   const posicion = lista.indexOf(row);
   if (posicion >= 0) paginadores.get(grupo)?.(Math.floor(posicion / 5));
  }

  function indices() {
   filas().forEach((row, i) => row.querySelectorAll('[data-field]').forEach(input => {
    input.name = `series[${i}].${input.dataset.field}`;
    input.removeAttribute('id');
   }));
  }

  function reagrupar(preferida) {
   body.querySelectorAll('details[data-ejercicio]').forEach(grupo => {
    const estado = estados.get(grupo.dataset.ejercicio) || {pagina:0};
    estado.open = grupo.open;estados.set(grupo.dataset.ejercicio,estado);
   });
   const originales = filas();
   const datos = leerFilas(originales);
   const grupos = gruposDeSesion(datos.map((dato, i) => ({...dato, fila: originales[i]})), prescripcion.map(p => ({id:p.dataset.planEjercicio})));
   body.replaceChildren();
   for (const [id, registros] of grupos) {
    const bloque = document.createElement('details');
    bloque.className = 'exercise-log series-group';
    bloque.dataset.ejercicio = id;
    const estado = estados.get(id) || {pagina:0,open:body.childElementCount===0};
    estados.set(id,estado);bloque.open = estado.open;
    bloque.addEventListener('toggle', () => { estado.open = bloque.open; });
    const cabecera = document.createElement('summary');
    const texto = document.createElement('div');
    const titulo = document.createElement('strong');
    const select = registros[0]?.fila.querySelector('[data-field="ejercicioId"]');
    const referencia = prescripcion.find(p => p.dataset.planEjercicio === id);
    titulo.textContent = referencia?.querySelector('td span')?.textContent || select?.selectedOptions[0]?.textContent || 'Ejercicio registrado';
    texto.append(titulo);
    if (referencia) {
     const prevista = document.createElement('small');
     prevista.textContent = `Plan: ${referencia.dataset.planSeries} series × ${referencia.dataset.planRepeticiones} repeticiones.`;
     texto.append(prevista);
    }
    const cantidad = document.createElement('small');cantidad.textContent = registros.length + (registros.length === 1 ? ' serie' : ' series');texto.append(cantidad);
    cabecera.append(texto);
    bloque.append(cabecera);
    const contenido = document.createElement('div');contenido.className = 'series-group-content';
    if (id) {
     const agregar = document.createElement('button');
     agregar.type = 'button';
     agregar.className = 'mod-btn secondary small';
     agregar.textContent = 'Agregar serie de este ejercicio';
     agregar.addEventListener('click', () => agregarSerie(id));
     contenido.append(agregar);
    }
    const table = document.createElement('table');
    table.className = 'mod-tabla series-table';
    const head = document.createElement('thead');
    const headRow = document.createElement('tr');
    for (const label of ['Serie', 'Repeticiones reales', 'Peso (kg)', 'Observación opcional', 'Acción']) {
     const th = document.createElement('th');th.scope = 'col';th.textContent = label;headRow.append(th);
    }
    head.append(headRow);table.append(head);
    const tbody = document.createElement('tbody');
    for (const registro of registros) {
     const campoEjercicio = registro.fila.querySelector('[data-field="ejercicioId"]');
     // El select permanece como fuente del valor. Solo se oculta si ya es válido.
     campoEjercicio.closest('td').hidden = Boolean(id && campoEjercicio.value);
     tbody.append(registro.fila);
    }
    table.append(tbody);contenido.append(table);
    if (!registros.length) {
     table.hidden = true;
     const vacio = document.createElement('p');vacio.className='mod-note';vacio.textContent='Sin series registradas.';contenido.append(vacio);
    }
    const nav = document.createElement('nav');nav.className = 'series-pagination';nav.setAttribute('aria-label','Series de '+titulo.textContent);
    const paginaTexto = document.createElement('p');paginaTexto.setAttribute('aria-live','polite');
    const acciones = document.createElement('div');acciones.className='mod-actions';
    const anterior = document.createElement('button'),siguiente = document.createElement('button');
    for (const boton of [anterior,siguiente]) {boton.type='button';boton.className='mod-btn secondary small';}
    anterior.textContent='Anteriores';siguiente.textContent='Siguientes';
    function paginar(numero) {
     const ventana=ventanaSeries(registros.length,numero);
     estado.pagina=ventana.pagina;
     registros.forEach((r,i)=>{r.fila.hidden=i<ventana.inicio||i>=ventana.fin;});
     paginaTexto.textContent=registros.length ? `Series ${ventana.inicio+1}–${ventana.fin} de ${registros.length}` : 'Sin series registradas';
     anterior.disabled=ventana.pagina===0;siguiente.disabled=ventana.pagina===ventana.paginas-1;
    }
    anterior.addEventListener('click',()=>paginar(estado.pagina-1));siguiente.addEventListener('click',()=>paginar(estado.pagina+1));
    acciones.append(anterior,siguiente);nav.append(paginaTexto,acciones);nav.hidden=registros.length<=5;
    contenido.append(nav);bloque.append(contenido);body.append(bloque);
    paginadores.set(bloque,paginar);paginar(estado.pagina);
   }
   indices();
   if (preferida) mostrarFila(preferida);
   if (aviso) {
    const resumen = resumenRegistro(datos,prescripcion.length);
    aviso.textContent = 'Planificados: ' + resumen.planificados + (resumen.planificados === 1 ? ' ejercicio. ' : ' ejercicios. ') + 'Con repeticiones registradas: ' + resumen.realizados + (resumen.realizados === 1 ? ' ejercicio, ' : ' ejercicios, ') + resumen.series + (resumen.series === 1 ? ' serie.' : ' series.');
   }
  }

  function agregarSerie(id) {
   if (!id) {
    return;
   }
   const fragment = template.content.cloneNode(true);
   const row = fragment.querySelector('[data-serie]');
   row.querySelector('[data-field="ejercicioId"]').value = id;
   row.querySelector('[data-field="numero"]').value = siguienteNumero(leerFilas(filas()), id);
   // Repeticiones y peso siguen vacíos: no copiar los valores planificados.
   let destino = body.querySelector('tbody');
   if (!destino) {
    const table = document.createElement('table');destino = document.createElement('tbody');table.append(destino);body.append(table);
   }
   destino.append(row);
   reagrupar(row);
   row.querySelector('[data-field="repeticiones"]').focus();
  }

  body.addEventListener('click', event => {
   const quitar = event.target.closest('[data-quitar]');
   if (!quitar) return;
   const id = quitar.closest('details[data-ejercicio]')?.dataset.ejercicio;
   quitar.closest('[data-serie]').remove();
   // Solo filas editables: no se renumeran entrenamientos históricos.
   const restantes = filas();
   const delEjercicio = leerFilas(restantes).map((registro, i) => ({...registro,fila:restantes[i]})).filter(registro => String(registro.ejercicioId) === String(id));
   renumerarSeries(delEjercicio).forEach(registro => {registro.fila.querySelector('[data-field="numero"]').value=registro.numero;});
   reagrupar();
   Array.from(body.querySelectorAll('details[data-ejercicio]')).find(g => g.dataset.ejercicio === id)?.querySelector('button')?.focus();
  });
  body.addEventListener('change', event => {
   if (event.target.matches('[data-field="ejercicioId"]')) reagrupar(event.target.closest('[data-serie]'));
  });
  let errorPendiente = false;
  form.addEventListener('invalid', event => {
   const row=event.target.closest('[data-serie]');
   if (!row || errorPendiente) return;
   errorPendiente=true;mostrarFila(row);
   requestAnimationFrame(()=>{event.target.focus();errorPendiente=false;});
  },true);
  form.addEventListener('formdata', event => prepararEnvio(event.formData, leerFilas(filas())));
  // Se ejecuta antes de la validación nativa, incluida la activación por teclado.
  form.addEventListener('click', event => {
   const boton = event.target.closest('button[type="submit"]');
   if (boton) validarSeries(form, boton.value === 'true');
  });
  form.addEventListener('input', event => {
   if (event.target.matches('[data-field="repeticiones"]')) {
    event.target.setCustomValidity('');
    event.target.closest('td').querySelectorAll('[data-error-servidor]').forEach(e => {e.hidden = true;});
    const error = event.target.closest('td').querySelector('[data-error-cliente]');
    if (error) { error.hidden = true; error.textContent = ''; }
   }
  });
  form.validarBitacora = confirmar => {
   if (confirmar && filas().length === 0) {
    if (aviso) aviso.textContent = 'Agrega al menos una serie antes de confirmar.';
    body.querySelector('button')?.focus();
    return false;
   }
   const primero = validarSeries(form, confirmar);
   if (primero) mostrarFila(primero.closest('[data-serie]'));
   return form.reportValidity();
  };
  form.addEventListener('submit', event => {
   indices();
   marcarEnvio(form, event);
  });
  window.addEventListener('pageshow', () => { delete form.dataset.enviado; });
  reagrupar();
 });
}());
