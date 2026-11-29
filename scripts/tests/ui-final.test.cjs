const test=require('node:test');
const assert=require('node:assert/strict');
const {diferencia,formatoDiferencia,comparaciones}=require('../../src/main/resources/static/js/ui-final.js');

test('variación conserva decimales y no interpreta peso ausente como cero',()=>{
 assert.equal(diferencia('10.125','12.5'),2.375);
 assert.equal(diferencia('0','2'),2);
 assert.equal(diferencia(null,'2'),null);assert.equal(diferencia('','2'),null);
 assert.equal(diferencia(undefined,'2'),null);assert.equal(diferencia('texto','2'),null);
 assert.equal(diferencia('2',Infinity),null);
});
test('variaciones positivas y negativas llevan unidades, sin porcentajes inventados',()=>{
 assert.equal(formatoDiferencia(2,'kg'),'+2 kg');assert.equal(formatoDiferencia(-2,'series'),'-2 series');
 assert.equal(formatoDiferencia(0,'repeticiones'),'0 repeticiones');assert.equal(formatoDiferencia(null,'kg'),'Sin datos comparables');
});
test('cada bloque usa únicamente sus registros y pesos comparables',()=>{
 const campo=(a,b,u)=>({dataset:{changeInicial:a,changeUltimo:b,changeUnidad:u},textContent:''});
 const a=campo('10','12','kg'),b=campo('100','80','kg');
 const meters=[{},{}];const grupo={dataset:{pesoInicial:'10',pesoUltimo:'12'},querySelectorAll(){return meters;}};
 const secciones=[{querySelectorAll(){return [a];},querySelector(){return grupo;}},{querySelectorAll(){return [b];},querySelector(){return null;}}];
 comparaciones({querySelectorAll(){return secciones;}});
 assert.equal(a.textContent,'+2 kg');assert.equal(b.textContent,'-20 kg');
 assert.deepEqual(meters.map(m=>({min:m.min,max:m.max,value:m.value})),[{min:0,max:12,value:10},{min:0,max:12,value:12}]);
});
