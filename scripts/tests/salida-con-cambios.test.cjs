// Interacciones del aviso de salida con un formulario distinto; no simula navegador real.
const test=require('node:test'),assert=require('node:assert/strict');
const {vigilarCambios}=require('../../src/main/resources/static/js/ui-final.js');
function ambiente(){
 const eventos={},ventana={},dialogos=[];
 const doc={addEventListener(nombre,fn,capture=false){(eventos[nombre]??=[]).push({fn,capture});}};
 const cuenta={addEventListener(nombre,fn){ventana[nombre]=fn;},IhgUI:{confirm(opciones){return new Promise(resolve=>dialogos.push({opciones,resolve}));}}};
 vigilarCambios(doc,cuenta);
 const form={method:'post',isConnected:true,getAttribute(){return 'cliente';}};
 const logout={method:'post',classList:{contains(c){return c==='logout';}},enviados:0};
 function emitir(nombre,event){for(const {fn} of [...(eventos[nombre]||[])].sort((a,b)=>Number(b.capture)-Number(a.capture))){fn(event);if(event.detenido)break;}}
 function enviar(submitter){const e={target:logout,submitter,defaultPrevented:false,preventDefault(){this.defaultPrevented=true;},stopImmediatePropagation(){this.detenido=true;}};emitir('submit',e);if(!e.defaultPrevented){logout.enviados++;logout.ultimo=submitter;}return e;}
 logout.requestSubmit=enviar;
 function dirty(){emitir('input',{target:{form,type:'text'}});}
 function aviso(){let bloqueado=false;ventana.beforeunload({preventDefault(){bloqueado=true;}});return bloqueado;}
 return {dirty,enviar,aviso,logout,dialogos};
}
test('Cancelar logout con cambios conserva datos y no bloquea un segundo intento',async()=>{
 const e=ambiente();e.dirty();const boton={name:'salir'};e.enviar(boton);
 assert.equal(e.logout.enviados,0);assert.equal(e.dialogos.length,1);
 assert.equal(e.dialogos[0].opciones.cancelText,'Seguir editando');
 e.dialogos[0].resolve(false);await Promise.resolve();
 assert.equal(e.aviso(),true);e.enviar(boton);assert.equal(e.dialogos.length,2);
 e.dialogos[1].resolve(false);await Promise.resolve();assert.equal(e.logout.enviados,0);
});
test('Aceptar logout con cambios reenvía exactamente el formulario y permite navegar',async()=>{
 const e=ambiente();e.dirty();const boton={name:'salir'};e.enviar(boton);e.enviar(boton);
 assert.equal(e.dialogos.length,1);assert.equal(e.logout.enviados,0);
 e.dialogos[0].resolve(true);await Promise.resolve();
 assert.equal(e.logout.enviados,1);assert.equal(e.logout.ultimo,boton);assert.equal(e.aviso(),false);
});
test('Logout sin cambios no agrega confirmación ni altera el envío',()=>{
 const e=ambiente();e.enviar();assert.equal(e.dialogos.length,0);assert.equal(e.logout.enviados,1);
});
