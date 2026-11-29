const test=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm');
const {formato}=require('../../src/main/resources/static/js/pausa-login.js');
test('contador mm:ss conserva minutos, segundos y cero',()=>{assert.equal(formato(300),'05:00');assert.equal(formato(61),'01:01');assert.equal(formato(0),'00:00');assert.equal(formato(-1),'00:00');});
async function entorno(respuestas){
 const panel={dataset:{restantes:'2'},hidden:false},boton={disabled:true,attrs:{},setAttribute(k,v){this.attrs[k]=v;},removeAttribute(k){delete this.attrs[k];}},reloj={},mensaje={};let now=0;
 const intervalos=[];let intentos=0;
 const window={document:{hidden:false,getElementById(id){return {'pausa-login':panel,ingresar:boton,'pausa-tiempo':reloj,'pausa-mensaje':mensaje}[id];},addEventListener(){}},performance:{now:()=>now},setInterval(f){intervalos.push(f);},fetch:async()=>{intentos++;const value=respuestas.shift();if(value instanceof Error)throw value;return {ok:true,json:async()=>({segundosRestantes:value})};}};
 vm.runInNewContext(fs.readFileSync('src/main/resources/static/js/pausa-login.js','utf8'),{window});await new Promise(setImmediate);
 return {panel,boton,reloj,mensaje,intervalos,setNow(n){now=n;},get intentos(){return intentos;}};
}
test('el reloj local a cero no habilita hasta confirmación del servidor',async()=>{const e=await entorno([2,new Error('sin red')]);e.setNow(3000);e.intervalos[0]();await new Promise(setImmediate);assert.equal(e.boton.disabled,true);assert.match(e.mensaje.textContent,/Actualiza/);});
test('respuesta de servidor a cero habilita el formulario',async()=>{const e=await entorno([0]);assert.equal(e.boton.disabled,false);assert.equal(e.panel.hidden,true);});
test('la sincronización descubre bloqueo iniciado en otra pestaña',async()=>{const e=await entorno([0,250]);e.intervalos[1]();await new Promise(setImmediate);assert.equal(e.boton.disabled,true);assert.equal(e.reloj.textContent,'04:10');});
