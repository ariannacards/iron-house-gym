const test=require('node:test');
const assert=require('node:assert/strict');
const {ventanaSeries,leerFilas,prepararEnvio}=require('../../src/main/resources/static/js/bitacora.js');

test('257 series se recorren por páginas sin repetir ni omitir una serie',()=>{
 const vistas=[];
 for(let p=0;p<52;p++){
  const v=ventanaSeries(257,p);
  assert.equal(v.paginas,52);
  for(let i=v.inicio;i<v.fin;i++)vistas.push(i);
  assert.ok(v.fin-v.inicio<=5);
 }
 assert.deepEqual(vistas,Array.from({length:257},(_,i)=>i));
 assert.deepEqual(ventanaSeries(257,999),{pagina:51,paginas:52,inicio:255,fin:257});
});

test('guardar transporta también las series de otras páginas y grupos cerrados',()=>{
 const rows=Array.from({length:257},(_,i)=>({
  hidden:i>=5,grupoAbierto:i<5,
  querySelectorAll(){return Object.entries({ejercicioId:'31',numero:String(i+1),repeticiones:String(i%13),peso:i%2?'':String(i/10),observaciones:i===256?'Última serie: técnica controlada.':''}).map(([field,value])=>({dataset:{field},value}));}
 }));
 const form=new FormData();form.set('_csrf','token-sintético');form.set('id','42');form.set('finalizar','false');
 prepararEnvio(form,leerFilas(rows));
 const guardadas=JSON.parse(form.get('seriesJson'));
 assert.equal(guardadas.length,257);
 assert.equal(guardadas[256].numero,'257');
 assert.equal(guardadas[256].observaciones,'Última serie: técnica controlada.');
 assert.equal(guardadas[1].peso,null);
 assert.equal(guardadas[0].peso,'0');
 assert.equal(form.get('_csrf'),'token-sintético');assert.equal(form.get('id'),'42');assert.equal(form.get('finalizar'),'false');
});

test('paginación vacía y retroceso no fabrican resultados',()=>{
 assert.deepEqual(ventanaSeries(0,10),{pagina:0,paginas:1,inicio:0,fin:0});
 assert.deepEqual(ventanaSeries(3,-2),{pagina:0,paginas:1,inicio:0,fin:3});
 assert.deepEqual(leerFilas([]),[]);
});
