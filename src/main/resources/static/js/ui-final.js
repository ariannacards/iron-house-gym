(function(root){
 'use strict';
 function diferencia(inicial,ultimo){
  if(inicial===null||ultimo===null||inicial===''||ultimo==='')return null;
  const a=Number(inicial),b=Number(ultimo);
  return Number.isFinite(a)&&Number.isFinite(b)?Math.round((b-a)*1000)/1000:null;
 }
 function formatoDiferencia(valor,unidad){
  if(valor===null)return 'Sin datos comparables';
  const numero=new Intl.NumberFormat('es-PE',{maximumFractionDigits:3}).format(valor);
  return (valor>0?'+':'')+numero+' '+unidad;
 }
 function comparaciones(doc){
  doc.querySelectorAll('[data-comparison-exercise]').forEach(section=>{
   section.querySelectorAll('[data-change-inicial]').forEach(output=>{
    const cambio=diferencia(output.dataset.changeInicial,output.dataset.changeUltimo);
    output.textContent=formatoDiferencia(cambio,output.dataset.changeUnidad||'');
   });
   const grupo=section.querySelector('[data-medidas-peso]');
   if(!grupo)return;
   const a=grupo.dataset.pesoInicial,b=grupo.dataset.pesoUltimo;
   if(diferencia(a,b)===null)return;
   const maximo=Math.max(1,Number(a),Number(b));
   grupo.querySelectorAll('meter').forEach((meter,i)=>{meter.min=0;meter.max=maximo;meter.value=Number(i===0?a:b);});
  });
 }
 function evaluacionSeleccionada(doc){
  const selector=doc.getElementById('evaluacionId'),detalle=doc.querySelector('[data-evaluacion-detalle]');
  if(!selector||!detalle)return;
  const actualizar=()=>{
   const opcion=selector.selectedOptions[0];detalle.hidden=!selector.value;
   detalle.querySelectorAll('[data-evaluacion-campo]').forEach(campo=>{
    campo.textContent=opcion?.dataset[campo.dataset.evaluacionCampo]||'Sin información';
   });
  };
  selector.addEventListener('change',actualizar);actualizar();
 }
 function vigilarCambios(doc,ventana){
  const pendientes=new Set();
  const editable=form=>form&&String(form.method).toLowerCase()==='post'&&form.getAttribute('id')!=='passwordForm';
  const marcar=event=>{
   const campo=event.target;
   if(editable(campo.form)&&campo.type!=='hidden')pendientes.add(campo.form);
  };
  doc.addEventListener('input',marcar);
  doc.addEventListener('change',marcar);
  doc.addEventListener('click',event=>{
   const boton=event.target.closest?.('[data-agregar-sesion],[data-quitar-sesion],[data-mover-sesion],[data-agregar-ejercicio],[data-quitar-ejercicio],[data-mover-ejercicio],[data-quitar]');
   if(boton&&editable(boton.form))pendientes.add(boton.form);
  });
  const hayCambios=()=>Array.from(pendientes).some(form=>form.isConnected!==false);
  let salidaPendiente=false;
  // Confirmar antes del envío de logout evita dejarlo ocupado al cancelar la salida.
  // El formulario original conserva CSRF y se envía únicamente tras aceptar.
  doc.addEventListener('submit',event=>{
   const form=event.target;
   if(event.defaultPrevented||!form.classList?.contains('logout')||!hayCambios()||!ventana.IhgUI?.confirm)return;
   event.preventDefault();event.stopImmediatePropagation();
   if(salidaPendiente)return;
   salidaPendiente=true;
   ventana.IhgUI.confirm({title:'¿Cerrar sesión sin guardar?',message:'Los cambios que no guardaste se perderán.',cancelText:'Seguir editando',confirmText:'Cerrar sesión'}).then(aceptada=>{
    salidaPendiente=false;
    if(!aceptada)return;
    pendientes.clear();
    form.requestSubmit(event.submitter||undefined);
   },()=>{salidaPendiente=false;});
  },true);
  doc.addEventListener('submit',event=>{
   // Una confirmación cancelada o una validación fallida conserva el aviso.
   if(!event.defaultPrevented)pendientes.delete(event.target);
  });
  ventana.addEventListener('beforeunload',event=>{
   if(!hayCambios())return;
   event.preventDefault();event.returnValue='';
  });
 }
 if(typeof module==='object'&&module.exports)module.exports={diferencia,formatoDiferencia,comparaciones,evaluacionSeleccionada,vigilarCambios};
 if(!root.document)return;
 root.document.addEventListener('DOMContentLoaded',()=>{
  comparaciones(root.document);
  evaluacionSeleccionada(root.document);
  vigilarCambios(root.document,root);
  root.document.querySelectorAll('.mod-tabla td,.data-grid dd').forEach(cell=>{
   if(/^\d{2}\/\d{2}\/\d{4}$/.test(cell.textContent.trim()))cell.classList.add('fecha-corta');
  });
  const limpiarErrorServidor=event=>{
   const field=event.target;
   if(!field.form||!field.name)return;
   const cliente=field.dataset.errorValidacion&&root.document.getElementById(field.dataset.errorValidacion);
   const reemplazado=cliente&&!cliente.hidden&&cliente.textContent.trim();
   field.form.querySelectorAll('[data-field-error]').forEach(error=>{
    if(error.dataset.fieldError===field.name&&(event.type==='input'||reemplazado))error.hidden=true;
   });
  };
  root.document.addEventListener('input',limpiarErrorServidor);
  root.document.addEventListener('blur',limpiarErrorServidor,true);
  root.document.addEventListener('invalid',limpiarErrorServidor,true);
 });
})(typeof window==='undefined'?globalThis:window);
