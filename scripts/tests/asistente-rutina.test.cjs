const test=require('node:test');const assert=require('node:assert/strict');
const {serializarSesiones,moverElemento}=require('../../src/main/resources/static/js/asistente-rutina.js');
test('el orden conserva identidad de sesión y su nombre sin inventar ejercicios',()=>{
 const filas=[{original:'0',nombre:'Tren superior'},{original:'1',nombre:'Tren inferior'}];
 const movidas=moverElemento(filas,1,'arriba');
 assert.deepEqual(serializarSesiones(movidas),[{indiceOriginal:1,nombre:'Tren inferior'},{indiceOriginal:0,nombre:'Tren superior'}]);
 assert.equal(filas[0].nombre,'Tren superior');
});
test('una sesión nueva tiene referencia nula y conserva caracteres del nombre',()=>{assert.deepEqual(serializarSesiones([{original:'',nombre:'Día 3 — Cuerpo completo <fuerza>'}]),[{indiceOriginal:null,nombre:'Día 3 — Cuerpo completo <fuerza>'}]);});
test('límites de movimiento no descartan sesiones',()=>{const lista=['a','b'];assert.deepEqual(moverElemento(lista,0,'arriba'),lista);assert.deepEqual(moverElemento(lista,1,'abajo'),lista);assert.deepEqual(moverElemento(lista,-1,'abajo'),lista);});
test('rechaza una referencia manipulada o no numérica al serializar',()=>{for(const original of ['-1','abc','1.5'])assert.throws(()=>serializarSesiones([{original,nombre:'Sesión'}]));});
