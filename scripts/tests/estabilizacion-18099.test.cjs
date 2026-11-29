const test=require('node:test');
const assert=require('node:assert/strict');
const {agruparRegistros,renumerarSeries,resumenRegistro}=require('../../src/main/resources/static/js/bitacora.js');
const {vigilarCambios}=require('../../src/main/resources/static/js/ui-final.js');
const fs=require('node:fs');
const path=require('node:path');

test('series desordenadas se muestran 1,2,3 sin reasignar sus resultados ni mutar el origen',()=>{
 const entrada=[{ejercicioId:'1',numero:'3',peso:null,repeticiones:'8'},{ejercicioId:'1',numero:'1',peso:'0',repeticiones:'10'},{ejercicioId:'1',numero:'2',peso:'12.125',repeticiones:'9'}];
 const copia=JSON.stringify(entrada);
 const grupo=agruparRegistros(entrada).get('1');
 assert.deepEqual(grupo.map(s=>s.numero),['1','2','3']);
 assert.equal(grupo[0],entrada[1]);assert.equal(grupo[0].peso,'0');assert.equal(grupo[2].peso,null);
 assert.equal(JSON.stringify(entrada),copia);
});

test('retirar una serie permite numerar las filas editables restantes sin cambiar sus resultados',()=>{
 const entrada=[{ejercicioId:'1',numero:'3',peso:'12.125',repeticiones:'8'},{ejercicioId:'1',numero:'1',peso:null,repeticiones:'10'}];
 const salida=renumerarSeries(entrada);
 assert.deepEqual(salida.map(s=>s.numero),['1','2']);
 assert.equal(salida[0].repeticiones,'10');assert.equal(salida[1].peso,'12.125');
 assert.deepEqual(entrada.map(s=>s.numero),['3','1']);
});

test('planificados y realizados no cuentan grupos vacíos como ejercicios realizados',()=>{
 const entrada=[{ejercicioId:'1',numero:'1',repeticiones:null},{ejercicioId:'2',numero:'1',repeticiones:''},{ejercicioId:'3',numero:'1',repeticiones:'0',peso:'0'},{ejercicioId:'3',numero:'2',repeticiones:'8',peso:null}];
 assert.deepEqual(resumenRegistro(entrada,3),{planificados:3,realizados:1,series:2});
 assert.deepEqual(resumenRegistro([],3),{planificados:3,realizados:0,series:0});
});

function entorno(){
 const eventos={},ventana={};
 const doc={addEventListener(nombre,fn){(eventos[nombre]??=[]).push(fn);}};
 vigilarCambios(doc,{addEventListener(nombre,fn){ventana[nombre]=fn;}});
 const form={method:'post',isConnected:true,getAttribute(){return 'formulario';}};
 const emitir=(nombre,event)=>eventos[nombre].forEach(fn=>fn(event));
 const salida=()=>{let impedido=false;const evento={preventDefault(){impedido=true;}};ventana.beforeunload(evento);return impedido;};
 return {form,emitir,salida};
}

test('aviso sin guardar se conserva al cancelar confirmación y se retira solo al envío aceptado',()=>{
 const e=entorno();assert.equal(e.salida(),false);
 e.emitir('input',{target:{form:e.form,type:'text'}});assert.equal(e.salida(),true);
 e.emitir('submit',{target:e.form,defaultPrevented:true});assert.equal(e.salida(),true);
 e.emitir('submit',{target:e.form,defaultPrevented:false});assert.equal(e.salida(),false);
});

test('el aviso no conserva contraseñas ni marca formularios GET o campos técnicos ocultos',()=>{
 const e=entorno();
 e.emitir('input',{target:{form:e.form,type:'hidden'}});assert.equal(e.salida(),false);
 e.emitir('input',{target:{form:{...e.form,method:'get'},type:'search'}});assert.equal(e.salida(),false);
 e.emitir('input',{target:{form:{...e.form,getAttribute(){return 'passwordForm';}},type:'password'}});assert.equal(e.salida(),false);
});

test('los tres campos de contraseña no vinculan valores del modelo al HTML',()=>{
 const html=fs.readFileSync(path.join(__dirname,'../../src/main/resources/templates/cambiar-password.html'),'utf8');
 const campos=[...html.matchAll(/<input\b[^>]*type="password"[^>]*>/g)].map(m=>m[0]);
 assert.equal(campos.length,3);
 for(const nombre of ['passwordActual','passwordNueva','confirmarPassword']) {
  const campo=campos.find(c=>c.includes('name="'+nombre+'"'));
  assert.ok(campo);assert.doesNotMatch(campo,/\b(?:th:)?value\s*=|\bth:field\s*=/);
 }
});

test('cada panel de inicio incluye una sola instancia del mensaje de resultado',()=>{
 for(const nombre of ['inicio.html','inicio-cliente.html','inicio-entrenador.html']) {
  const html=fs.readFileSync(path.join(__dirname,'../../src/main/resources/templates',nombre),'utf8');
  assert.equal((html.match(/fragments\/modulos :: mensajes/g)||[]).length,1,nombre);
 }
});
