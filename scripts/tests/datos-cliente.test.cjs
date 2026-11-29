const test=require('node:test');
const assert=require('node:assert/strict');
const reglas=require('../../src/main/resources/static/js/datos-cliente.js');
test('edad cambia en el cumpleaños, sin depender del huso horario del navegador',()=>{
 assert.equal(reglas.edad('2000-11-24','2026-11-23'),25);
 assert.equal(reglas.edad('2000-11-24','2026-11-24'),26);
 assert.equal(reglas.edad('2000-11-24','2026-11-25'),26);
 assert.equal(reglas.edad('2004-02-29','2027-02-28'),22);
 assert.equal(reglas.edad('2004-02-29','2027-03-01'),23);
});
for(const fecha of ['2026-02-29','2000-02-30','2026-13-01','2026-00-01','2026-01-00','0000-01-01','24/11/2000','']) {
 test('rechaza fecha imposible o incompleta '+fecha,()=>assert.notEqual(reglas.errorNacimiento(fecha,'2026-11-24'),''));
}
test('hoy permitido, mañana rechazado y edad desconocida para fecha ausente',()=>{
 assert.equal(reglas.errorNacimiento('2026-11-24','2026-11-24'),'');
 assert.notEqual(reglas.errorNacimiento('2026-11-25','2026-11-24'),'');
 assert.equal(reglas.edad('','2026-11-24'),null);
});
for(const celular of ['98765432','9876543210','887654321','98765A321','98765#321',' 987654321','987654321 ','987 65432','９８７６５４３２１']) {
 test('rechaza celular manipulado '+JSON.stringify(celular),()=>assert.notEqual(reglas.errorCelular(celular,true),''));
}
test('celular de nueve dígitos; obligatorio para altas y opcional para datos anteriores',()=>{
 assert.equal(reglas.errorCelular('987654321',true),'');
 assert.notEqual(reglas.errorCelular('',true),'');
 assert.equal(reglas.errorCelular('',false),'');
});
