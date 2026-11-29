const test=require('node:test');
const assert=require('node:assert/strict');
const {fechaPeru,urlClientes,consultaReciente,opcionesClientes}=require('../../src/main/resources/static/js/recepcion-seleccion.js');

test('La búsqueda codifica nombres/DNI y mantiene la paginación del servidor',()=>{
 const url=new URL(urlClientes(' Ana & José ',2),'http://localhost');
 assert.equal(url.pathname,'/recepcion/seleccion/clientes');assert.equal(url.searchParams.get('buscar'),'Ana & José');assert.equal(url.searchParams.get('pagina'),'2');
 assert.equal(new URL(urlClientes('',-1),'http://localhost').searchParams.get('pagina'),'0');
});
test('La fecha del resumen conserva el día ISO del servidor sin convertir zona ni recalcular vencimiento',()=>{
 assert.equal(fechaPeru('2026-11-21'),'21/11/2026');assert.equal(fechaPeru('2027-01-01'),'01/01/2027');assert.equal(fechaPeru(null),'—');
});
test('Cambiar página o filtro conserva el cliente elegido sin duplicarlo ni inventar selección',()=>{
 const elegido={value:'99',text:'Cliente elegido · CLI-0099'};
 const items=[{id:1,nombre:'Ana',codigo:'CLI-0001',documento:'12345678'}];
 assert.deepEqual(opcionesClientes(items,elegido),[elegido,{value:'1',text:'Ana · CLI-0001 · 12345678'}]);
 assert.equal(opcionesClientes(items,{value:'1',text:'Ana'}).length,1);assert.equal(opcionesClientes([],null).length,0);
});
test('Una respuesta anterior nunca sustituye la búsqueda más reciente aunque el servidor ignore abort',async()=>{
 const peticiones=[];
 const consultar=consultaReciente((url,options)=>new Promise(resolve=>peticiones.push({url,options,resolve})));
 const antigua=consultar('/clientes?buscar=Ana'),reciente=consultar('/clientes?buscar=Bea');
 assert.equal(peticiones[0].options.signal.aborted,true);assert.equal(peticiones[1].options.credentials,'same-origin');
 peticiones[1].resolve({ok:true,json:async()=>({items:[{id:2}],pagina:0,totalPaginas:1,total:1})});
 assert.equal((await reciente).items[0].id,2);
 peticiones[0].resolve({ok:true,json:async()=>({items:[{id:1}]})});assert.equal(await antigua,null);
});
test('Vaciar una selección invalida también las respuestas pendientes de membresías o resumen',async()=>{
 let terminar;const consultar=consultaReciente(()=>new Promise(resolve=>{terminar=resolve;}));
 const pendiente=consultar('/membresias');consultar.cancelar();terminar({ok:true,json:async()=>[{id:17}]});assert.equal(await pendiente,null);
});
test('Permiso denegado y fallo HTTP se informan sin aceptar datos como resultados',async()=>{
 const consultar=consultaReciente(async()=>({ok:false,status:403}));await assert.rejects(consultar('/clientes'),/No tienes permiso/);
 const fallida=consultaReciente(async()=>({ok:false,status:500}));await assert.rejects(fallida('/clientes'),/No se pudo completar/);
});

test('El detalle opcional muestra íntegra únicamente la evaluación elegida mediante textContent',()=>{
 const {evaluacionSeleccionada}=require('../../src/main/resources/static/js/ui-final.js');
 const campos=['objetivos','experiencia','observaciones'].map(evaluacionCampo=>({dataset:{evaluacionCampo},textContent:''}));
 const detalle={hidden:true,querySelectorAll(){return campos;}};let change;
 const largo='<script>texto literal</script>\n'+('Objetivo largo '.repeat(40));
 const selector={value:'1',selectedOptions:[{dataset:{objetivos:largo,experiencia:'Inicial',observaciones:'Sin carga'}}],addEventListener(tipo,callback){assert.equal(tipo,'change');change=callback;}};
 evaluacionSeleccionada({getElementById(){return selector;},querySelector(){return detalle;}});
 assert.equal(detalle.hidden,false);assert.equal(campos[0].textContent,largo);
 selector.value='2';selector.selectedOptions=[{dataset:{objetivos:'Movilidad',experiencia:'Avanzada',observaciones:''}}];change();
 assert.equal(campos[0].textContent,'Movilidad');assert.equal(campos[2].textContent,'Sin información');
 selector.value='';change();assert.equal(detalle.hidden,true);
});
