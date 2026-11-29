(function(root){
 'use strict';
 function fechaPeru(valor){const m=/^(\d{4})-(\d{2})-(\d{2})$/.exec(valor||'');return m?`${m[3]}/${m[2]}/${m[1]}`:(valor||'—');}
 function urlClientes(buscar,pagina){return '/recepcion/seleccion/clientes?'+new URLSearchParams({buscar:buscar.trim(),pagina:String(Math.max(0,pagina))});}
 function consultaReciente(fetcher){
  let secuencia=0,control;
  const consulta=async url=>{
   const turno=++secuencia;control?.abort();control=new AbortController();
   try{
    const respuesta=await fetcher(url,{signal:control.signal,credentials:'same-origin',headers:{Accept:'application/json'}});
    if(turno!==secuencia)return null;
    if(!respuesta.ok)throw new Error(respuesta.status===403?'No tienes permiso para esta consulta.':'No se pudo completar la consulta. Inténtalo de nuevo.');
    const datos=await respuesta.json();return turno===secuencia?datos:null;
   }catch(error){
    if(turno!==secuencia||error.name==='AbortError')return null;
    if(error instanceof TypeError||error instanceof SyntaxError)throw new Error('No se pudo completar la consulta. Comprueba tu conexión o vuelve a iniciar sesión.');
    throw error;
   }
  };
  consulta.cancelar=()=>{secuencia++;control?.abort();};return consulta;
 }
 function opcionesClientes(items,seleccionada){
  const opciones=items.map(c=>({value:String(c.id),text:`${c.nombre} · ${c.codigo} · ${c.documento}`}));
  if(seleccionada?.value&&!opciones.some(o=>o.value===seleccionada.value))opciones.unshift(seleccionada);
  return opciones;
 }
 if(typeof module==='object'&&module.exports)module.exports={fechaPeru,urlClientes,consultaReciente,opcionesClientes};
 if(!root.document)return;
 root.document.addEventListener('DOMContentLoaded',()=>{
  root.document.querySelectorAll('[data-recepcion-selector]').forEach(form=>{
   const cliente=form.querySelector('#clienteId'),buscar=form.querySelector('[data-buscar-cliente]');
   const estado=form.querySelector('[data-estado-clientes]'),anterior=form.querySelector('[data-clientes-anterior]'),siguiente=form.querySelector('[data-clientes-siguiente]');
   if(!cliente||!buscar)return;
   const leer=consultaReciente(root.fetch.bind(root)),leerMembresias=consultaReciente(root.fetch.bind(root)),leerResumen=consultaReciente(root.fetch.bind(root));
   let pagina=0,temporizador;
   function llenar(select,opciones,placeholder,valor){
    select.replaceChildren(new Option(placeholder,''));opciones.forEach(o=>select.add(new Option(o.text,o.value)));select.value=valor||'';
   }
   async function clientes(paginaSolicitada){
    estado.textContent='Buscando clientes…';
    try{
     const datos=await leer(urlClientes(buscar.value,paginaSolicitada));if(!datos)return;
     pagina=datos.pagina;
     const seleccionada=cliente.value?{value:cliente.value,text:cliente.selectedOptions[0].textContent}:null;
     llenar(cliente,opcionesClientes(datos.items,seleccionada),'Selecciona un cliente',seleccionada?.value);
     estado.textContent=`${datos.total} cliente(s) · Página ${pagina+1} de ${Math.max(1,datos.totalPaginas)}`;
     anterior.disabled=pagina<=0;siguiente.disabled=pagina+1>=datos.totalPaginas;
    }catch(error){estado.textContent=error.message;}
   }
   buscar.addEventListener('input',()=>{leer.cancelar();clearTimeout(temporizador);temporizador=setTimeout(()=>clientes(0),300);});
   anterior.addEventListener('click',()=>clientes(pagina-1));siguiente.addEventListener('click',()=>clientes(pagina+1));clientes(0);
   const membresia=form.querySelector('#membresiaId'),ayuda=root.document.getElementById('ayudaMembresia');
   async function membresias(){
    leerMembresias.cancelar();const elegida=membresia.value;membresia.disabled=true;
    llenar(membresia,[],cliente.value?'Consultando membresías…':'Primero selecciona un cliente','');
    if(!cliente.value){if(ayuda)ayuda.textContent='Selecciona un cliente para consultar sus membresías vigentes.';return;}
    try{
     const datos=await leerMembresias('/recepcion/seleccion/clientes/'+encodeURIComponent(cliente.value)+'/membresias');if(!datos)return;
     llenar(membresia,datos.map(m=>({value:String(m.id),text:m.etiqueta})),datos.length?'Selecciona una membresía vigente':'Sin membresías vigentes',datos.some(m=>String(m.id)===elegida)?elegida:'');
     membresia.disabled=!datos.length;if(ayuda)ayuda.textContent=datos.length?'Selecciona la membresía de esta solicitud.':'Este cliente no tiene membresías vigentes.';
    }catch(error){if(ayuda)ayuda.textContent=error.message;}
   }
   if(membresia){cliente.addEventListener('change',membresias);membresias();}
   const resumen=form.querySelector('[data-resumen-membresia]');
   if(resumen){
    const campos=['clienteId','tipoCatalogoId','entrenadorId','fechaInicio'].map(id=>form.querySelector('#'+id));
    async function actualizarResumen(){
     leerResumen.cancelar();
     if(campos.some(c=>!c.value)){resumen.textContent='Selecciona cliente, plan, fecha y entrenador para revisar la membresía.';return;}
     resumen.textContent='Consultando resumen…';
     const params=new URLSearchParams({clienteId:campos[0].value,tipoId:campos[1].value,entrenadorId:campos[2].value,fechaInicio:campos[3].value});
     try{
      const datos=await leerResumen('/recepcion/seleccion/resumen?'+params);if(!datos)return;
      const lista=root.document.createElement('dl');lista.className='data-grid';
      [['Cliente',datos.cliente],['Plan',datos.plan],['Duración',datos.duracionDias+' días'],['Inicio',fechaPeru(datos.fechaInicio)],['Vencimiento',fechaPeru(datos.fechaVencimiento)],['Entrenador',datos.entrenador]].forEach(([etiqueta,valor])=>{
       const bloque=root.document.createElement('div'),dt=root.document.createElement('dt'),dd=root.document.createElement('dd');dt.textContent=etiqueta;dd.textContent=valor;bloque.append(dt,dd);lista.append(bloque);
      });resumen.replaceChildren(lista);
     }catch(error){resumen.textContent=error.message;}
    }
    campos.forEach(c=>c.addEventListener('change',actualizarResumen));actualizarResumen();
   }
  });
 });
})(typeof window==='undefined'?globalThis:window);
