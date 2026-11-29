// Contratos de agrupación/transporte: no representan una ejecución visual en Chrome.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {
 agruparRegistros, gruposDeSesion, validarSeries, siguienteNumero, leerFilas, prepararEnvio, marcarEnvio
} = require('../../src/main/resources/static/js/bitacora.js');

test('Agrupa por ID de ejercicio y conserva los resultados reales y su orden', () => {
 const a = {ejercicioId:'7',numero:'1',repeticiones:'9',peso:'12.5',observaciones:'Última repetición lenta'};
 const b = {ejercicioId:'8',numero:'1',repeticiones:'11',peso:null,observaciones:null};
 const c = {ejercicioId:'7',numero:'2',repeticiones:'8',peso:'12.5',observaciones:''};
 const originales = [a,b,c];
 const antes = JSON.stringify(originales);
 const grupos = agruparRegistros(originales);
 assert.deepEqual([...grupos.keys()],['7','8']);
 assert.deepEqual(grupos.get('7'),[a,c]);
 assert.equal(grupos.get('7')[0],a);
 assert.equal(grupos.get('8')[0],b);
 assert.equal(JSON.stringify(originales),antes);
});

test('La nueva serie se numera por ejercicio, sin usar el máximo de otro ejercicio', () => {
 const filas = [{ejercicioId:'7',numero:'40'},{ejercicioId:'8',numero:'1'},{ejercicioId:'8',numero:'3'}];
 assert.equal(siguienteNumero(filas,'8'),4);
 assert.equal(siguienteNumero(filas,'9'),1);
 assert.equal(siguienteNumero([{ejercicioId:'8',numero:''},{ejercicioId:'8',numero:'no-numérico'}],'8'),1);
});

test('Leer una serie vacía no transforma valores planificados en resultados reales', () => {
 const fila = {planSeries:3,planRepeticiones:12,querySelectorAll(){
  return ['ejercicioId','numero','repeticiones','peso','observaciones'].map(campo => ({
   dataset:{field:campo},value:campo==='ejercicioId'?'7':campo==='numero'?'1':''
  }));
 }};
 assert.deepEqual(leerFilas([fila]),[{ejercicioId:'7',numero:'1',repeticiones:null,peso:null,observaciones:null}]);
});

test('Los ceros y las observaciones escritas se conservan al preparar los resultados', () => {
 const datos = {ejercicioId:'7',numero:'1',repeticiones:'0',peso:'0',observaciones:'Sin carga externa'};
 const fila = {querySelectorAll(){return Object.entries(datos).map(([field,value])=>({dataset:{field},value}));}};
 assert.deepEqual(leerFilas([fila]),[datos]);
});

test('El envío compacto no duplica series y preserva CSRF, sesión, token y decisión', () => {
 const form = new FormData();
 form.set('_csrf','token-sintetico');form.set('sesionPlanId','31');form.set('tokenRegistro','registro-sintetico');
 form.set('finalizar','false');form.set('fecha','2026-11-17');
 form.append('series[0].repeticiones','9');form.append('series[0].peso','12.5');
 form.append('series[1].repeticiones','8');
 const filas = [{ejercicioId:'7',numero:'1',repeticiones:'9',peso:'12.5',observaciones:null}];
 prepararEnvio(form,filas);
 assert.equal([...form.keys()].some(k=>k.startsWith('series[')),false);
 assert.deepEqual(JSON.parse(form.get('seriesJson')),filas);
 assert.equal(form.get('_csrf'),'token-sintetico');
 assert.equal(form.get('sesionPlanId'),'31');assert.equal(form.get('tokenRegistro'),'registro-sintetico');
 assert.equal(form.get('finalizar'),'false');assert.equal(form.get('fecha'),'2026-11-17');
});

test('Cancelar la confirmación no marca envío y permite el siguiente intento', () => {
 const form = {dataset:{}};
 assert.equal(marcarEnvio(form,{defaultPrevented:true}),false);
 assert.equal(form.dataset.enviado,undefined);
 assert.equal(marcarEnvio(form,{defaultPrevented:false,preventDefault(){assert.fail('Primer envío válido');}}),true);
 let prevented = false;
 assert.equal(marcarEnvio(form,{defaultPrevented:false,preventDefault(){prevented=true;}}),false);
 assert.equal(prevented,true);
});

test('Confirmar mantiene la decisión del actor en el transporte JSON', () => {
 const form = new FormData();form.set('finalizar','true');
 prepararEnvio(form,[{ejercicioId:'7',numero:'1',repeticiones:'9',peso:null,observaciones:null}]);
 assert.equal(form.get('finalizar'),'true');
 assert.equal(JSON.parse(form.get('seriesJson'))[0].peso,null);
});

test('La plantilla conserva sesión seleccionada y campos de seguridad sin resultados preasignados', () => {
 const html = fs.readFileSync(path.resolve(__dirname,'../../src/main/resources/templates/entrenamiento-form.html'),'utf8');
 for (const id of ['bitacora-form','series-reales','fila-serie']) {
  assert.equal((html.match(new RegExp('id="'+id+'"','g'))||[]).length,1,id);
 }
 assert.equal(html.includes('id="ejercicio-real"'),false);
 assert.equal(html.includes('id="agregar-serie"'),false);
 assert.match(html,/data-field="numero" readonly/);
 for (const field of ['id','sesionPlanId','tokenRegistro','fecha']) assert.ok(html.includes('th:field="*{'+field+'}"'),field);
 assert.ok(html.includes('sesionForm.sesionPlanId != null'));
 assert.ok(html.includes('name="finalizar" value="false"'));
 assert.ok(html.includes('name="finalizar" value="true"'));
 const template = html.slice(html.indexOf('<template id="fila-serie"'));
 assert.equal(/data-field="(?:repeticiones|peso)"[^>]*\bvalue=/.test(template),false);
});

test('La sesión incluye cada ejercicio prescrito sin fabricar series ni perder resultados existentes', () => {
 const real = {ejercicioId:'8',numero:'2',repeticiones:'0',peso:null};
 const grupos = gruposDeSesion([real],[{id:7},{id:8},{id:9}]);
 assert.deepEqual([...grupos.keys()],['7','8','9']);
 assert.deepEqual(grupos.get('7'),[]);assert.deepEqual(grupos.get('9'),[]);
 assert.equal(grupos.get('8')[0],real);
 assert.deepEqual([...grupos.values()].flat(),[real]);
});

function repeticiones(value, badInput=false) {
 const error={hidden:true,textContent:''};
 return {value,validity:{badInput},required:false,error,setCustomValidity(m){this.message=m;},closest(){return {querySelector(){return error;},querySelectorAll(){return [];}};}};
}
test('Borrador permite repeticiones vacías mientras confirmar las exige sin convertirlas en cero', () => {
 const campo=repeticiones('');const form={querySelectorAll(){return [campo];}};
 assert.equal(validarSeries(form,false),undefined);assert.equal(campo.required,false);assert.equal(campo.value,'');
 assert.equal(validarSeries(form,true),campo);assert.equal(campo.required,true);assert.match(campo.message,/Ingresa/);
 assert.equal(campo.error.hidden,false);assert.equal(campo.value,'');
 validarSeries(form,false);assert.equal(campo.message,'');assert.equal(campo.error.hidden,true);
});
test('Confirmar acepta cero explícito y rechaza negativos, decimales y entrada numérica ilegible', () => {
 for(const [value,bad,esperaError] of [['0',false,false],['12',false,false],['-1',false,true],['2.5',false,true],['',true,true]]) {
  const campo=repeticiones(value,bad);const form={querySelectorAll(){return [campo];}};
  assert.equal(Boolean(validarSeries(form,true)),esperaError,value);assert.equal(campo.value,value);
 }
});

test('El validador real de la bitácora impide confirmar cero series antes del modal', () => {
 const source=fs.readFileSync(path.resolve(__dirname,'../../src/main/resources/static/js/bitacora.js'),'utf8');
 const match=source.match(/form\.validarBitacora = (confirmar => \{[\s\S]*?\n  \});/);
 assert.ok(match,'Inicializador real de validación');
 const aviso={textContent:''};let foco=0,validaciones=0;
 const form={querySelectorAll(){return [];},reportValidity(){validaciones++;return true;}};
 const validar=new Function('filas','aviso','body','validarSeries','mostrarFila','form','return ('+match[1]+')')(
  ()=>[],aviso,{querySelector(){return {focus(){foco++;}};}},validarSeries,()=>{},form);
 assert.equal(validar(true),false);assert.equal(validaciones,0);assert.equal(foco,1);assert.match(aviso.textContent,/al menos una serie/);
 assert.equal(validar(false),true);assert.equal(validaciones,1);
});
