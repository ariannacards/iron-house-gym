const {test}=require('node:test');const assert=require('node:assert/strict');
const {errorLocal,iniciar}=require('../../src/main/resources/static/js/politica-password.js');
for (const [i,espacio] of [' ','\t','\n','\r','\u00a0','\u0085','\u1680','\u2003','\u2007','\u2028','\u2029','\u202f','\u205f','\u3000','\u200b','\ufeff'].entries()) test('espacio Unicode '+i,()=>{for(const s of [espacio+'Nubeazul!7','Nube'+espacio+'azul!7','Nubeazul!7'+espacio])assert.equal(errorLocal(s),'La contraseña no debe contener espacios');});
test('mínimo se cuenta en puntos Unicode, no unidades UTF16',()=>{assert.match(errorLocal('🌷🌻🌼🌺🌹🍀🌴🌵🌲'),/10 caracteres/);});
test('nueve caracteres rechazados y diez aceptados localmente',()=>{assert.match(errorLocal('Nubeazul!'),/10 caracteres/);assert.equal(errorLocal('Nubeazul!7'),'');});
test('NFC y frase de quince caracteres',()=>{assert.equal(errorLocal('Nubesdeoton\u0303o!'),'');});
test('frases y espacios se conservan',()=>{assert.equal(errorLocal(' un faro junto al mar '),'La contraseña no debe contener espacios');});
test('límite técnico produce un mensaje simple',()=>{const e=errorLocal('🌷🌻🌼🌺🌹🍀🌴🌵🌲🌳🌱🌿🍁🍂🍃🍄🌾🌸🌰');assert.match(e,/demasiado larga/);assert.doesNotMatch(e,/bytes|UTF|BCrypt/);});
test('sin caracteres invisibles ni Unicode inválido',()=>{assert.match(errorLocal('frase de prueba muy larga\n'),/espacios|no visibles/);assert.match(errorLocal('frase de prueba muy larga\ud800'),/espacios|no visibles/);});

function pagina(){
 const nodos={};const form={eventos:{},action:'http://127.0.0.1:18094/cambiar-password',addEventListener(t,f){this.eventos[t]=f;},querySelector(){return null;},querySelectorAll(){return [];}};
 for(const id of ['passwordActual','passwordNueva','confirmarPassword']){
  const campo={id,name:id,value:'',form,attrs:{},eventos:{},addEventListener(t,f){(this.eventos[t]??=[]).push(f);},setCustomValidity(v){this.error=v;},setAttribute(k,v){this.attrs[k]=v;},focus(){this.focused=true;}};
  nodos[id]=campo;nodos[id+'-error']={hidden:true,textContent:''};
 }
 nodos['password-seguridad']={hidden:true,textContent:''};
 const doc={getElementById:id=>nodos[id]};iniciar(doc);return {nodos,form};
}
test('formulario inicial sin rojo ni errores prematuros',()=>{const {nodos,form}=pagina();assert.equal(form.noValidate,true);for(const id of ['passwordActual','passwordNueva','confirmarPassword']){assert.equal(nodos[id].attrs['aria-invalid'],'false');assert.equal(nodos[id+'-error'].hidden,true);}});
test('escribir no muestra errores, salir del campo muestra uno solo',async()=>{const {nodos}=pagina();const n=nodos.passwordNueva;n.value='corta';for(const f of n.eventos.input)f();assert.equal(nodos['passwordNueva-error'].hidden,true);for(const f of n.eventos.blur)await f();assert.equal(nodos['passwordNueva-error'].textContent,'La contraseña debe tener al menos 10 caracteres');assert.equal(nodos['password-seguridad'].hidden,true);assert.equal(n.attrs['aria-invalid'],'true');});
test('corregir quita el mensaje anterior y el submit enfoca el primer vacío',()=>{const {nodos,form}=pagina();const n=nodos.passwordNueva;n.value='corta';n.eventos.blur[0]();n.value='Nubeazul!7';n.eventos.input[0]();assert.equal(nodos['passwordNueva-error'].hidden,true);let detenido=false;form.eventos.submit({preventDefault(){detenido=true;}});assert.equal(detenido,true);assert.equal(nodos.passwordActual.focused,true);});
test('respuesta del servidor usa un error único sin repetir el estado',async()=>{
 const {nodos,form}=pagina();const anterior=global.location;const fetchAnterior=global.fetch;
 global.location={href:form.action,origin:'http://127.0.0.1:18094'};form.querySelector=()=>({value:'csrf-sintetico'});
 global.fetch=async()=>({ok:true,json:async()=>({valida:false,mensaje:'Esta contraseña es muy común o fácil de adivinar. Elige una diferente'})});
 try{nodos.passwordNueva.value='1234567890';for(const f of nodos.passwordNueva.eventos.blur)await f();assert.equal(nodos['passwordNueva-error'].hidden,false);assert.equal(nodos['password-seguridad'].hidden,true);assert.match(nodos['passwordNueva-error'].textContent,/muy común/);}finally{global.location=anterior;global.fetch=fetchAnterior;}
});
test('respuesta vieja no vuelve a mostrar error después de editar',async()=>{
 const {nodos,form}=pagina();const anterior=global.location;const fetchAnterior=global.fetch;let resolver;
 global.location={href:form.action,origin:'http://127.0.0.1:18094'};form.querySelector=()=>({value:'csrf-sintetico'});
 global.fetch=()=>new Promise(r=>{resolver=r;});
 try{nodos.passwordNueva.value='1234567890';const pending=nodos.passwordNueva.eventos.blur[1]();nodos.passwordNueva.value='Nubeazul!7';nodos.passwordNueva.eventos.input[0]();resolver({ok:true,json:async()=>({valida:false,mensaje:'Rechazada'})});await pending;assert.equal(nodos['passwordNueva-error'].hidden,true);assert.equal(nodos['password-seguridad'].hidden,true);}finally{global.location=anterior;global.fetch=fetchAnterior;}
});
