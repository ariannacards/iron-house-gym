const test=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const vm=require('node:vm');

test('el resumen real del registro muestra fecha peruana y conserva el ISO del formulario',()=>{
 const html=fs.readFileSync(path.join(__dirname,'../../src/main/resources/templates/registrar-cliente.html'),'utf8');
 const inicio=html.indexOf('function actualizarResumen() {');
 const fin=html.indexOf("\n    document.getElementById('continuar1')",inicio);
 assert.ok(inicio>=0&&fin>inicio,'La prueba debe ejecutar la función real del HTML');
 const salidas=Object.fromEntries(['resumenNombre','resumenCorreo','resumenPlan','resumenEntrenador','resumenInicio','resumenNacimiento','resumenEdad','resumenCelular'].map(id=>[id,{textContent:''}]));
 const fecha={value:'2026-11-19'};
 const contexto={nacimiento:{value:'2000-01-15'},celular:{value:'987654321'},hoy:'2026-11-19',IhgDatosCliente:require('../../src/main/resources/static/js/datos-cliente.js'),document:{getElementById(id){assert.ok(id in salidas);return salidas[id];}},nombre:{value:' Cliente ficticio '},correo:{value:'cliente@ejemplo.test'},tipo:{selectedOptions:[{textContent:'Mensual'}]},entrenador:{selectedOptions:[{textContent:'Entrenador'}]},fecha};
 const actualizar=vm.runInNewContext('('+html.slice(inicio,fin).trim()+')',contexto);
 actualizar();
 assert.equal(salidas.resumenInicio.textContent,'19/11/2026');assert.equal(salidas.resumenNacimiento.textContent,'15/01/2000');assert.equal(salidas.resumenEdad.textContent,'26 años');assert.equal(salidas.resumenCelular.textContent,'987654321');
 assert.equal(fecha.value,'2026-11-19','La presentación no modifica la fecha enviada al backend');
 assert.equal(salidas.resumenNombre.textContent,'Cliente ficticio');
 fecha.value='';actualizar();
 assert.equal(salidas.resumenInicio.textContent,'—');assert.equal(fecha.value,'');
});
