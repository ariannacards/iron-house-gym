// Pruebas de contrato JS con DOM controlado. No son ejecución en Chrome.
const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const path = require('node:path');
const source = fs.readFileSync(path.resolve(__dirname, '../../src/main/resources/static/js/interfaz.js'), 'utf8');
const flush = () => new Promise(resolve => setImmediate(resolve));

function environment({valid = true, sessions = null} = {}) {
 const listeners = new Map();
 const windowEvents = new Map();
 let dialog;
 const document = {activeElement: null};
 class Element {
  constructor(tag = 'button') { this.tagName=tag;this.attributes={};this.listeners={};this.hidden=false;this.disabled=false;this.isConnected=true;this.classes=new Set();this.classList={add:x=>this.classes.add(x),remove:x=>this.classes.delete(x)}; }
  setAttribute(k,v){this.attributes[k]=v;}
  getAttribute(k){return this.attributes[k] ?? (k==='id' && typeof this.id==='string' ? this.id : null);}
  removeAttribute(k){delete this.attributes[k];}
  addEventListener(k,callback){(this.listeners[k] ||= []).push(callback);}
  emit(k,event={}){for(const fn of this.listeners[k] || [])fn(event);}
  focus(){document.activeElement=this;}
 }
 class Dialog extends Element {
  constructor(){super('dialog');this.nodes=[];this.open=false;}
  set innerHTML(value){this.markup=value;this.nodes=[];for(const m of value.matchAll(/<(button|h2|p)\b([^>]*)>/g)){const el=new Element(m[1]);for(const a of m[2].matchAll(/([\w-]+)(?:="([^"]*)")?/g))el.attributes[a[1]]=a[2]||'';this.nodes.push(el);}}
  querySelector(selector){return this.querySelectorAll(selector)[0] || null;}
  querySelectorAll(selector){return this.nodes.filter(n=>selector==='button'?n.tagName==='button':selector.startsWith('#')?n.attributes.id===selector.slice(1):selector.startsWith('[')?selector.slice(1,-1) in n.attributes:false);}
  showModal(){this.open=true;}
  close(){this.open=false;}
  getBoundingClientRect(){return {left:0,top:0,right:500,bottom:400};}
 }
 document.createElement=tag=>{assert.equal(tag,'dialog');dialog=new Dialog();return dialog;};
 document.body={append(){}};
 document.addEventListener=(type,fn,capture=false)=>{if(!listeners.has(type))listeners.set(type,[]);listeners.get(type).push({fn,capture});};
 const forms=[];
 document.querySelectorAll=()=>forms.filter(f=>f.dataset.ihgSending);
 document.activeElement=new Element('input');
 function submit(form,submitter){
  const event={target:form,submitter,defaultPrevented:false,stopped:false,preventDefault(){this.defaultPrevented=true;},stopImmediatePropagation(){this.stopped=true;}};
  const queue=[...(listeners.get('submit')||[])].sort((a,b)=>Number(b.capture)-Number(a.capture));
  for(const item of queue){item.fn(event);if(event.stopped)break;}
  if(!event.defaultPrevented){form.sent++;form.lastSubmitter=submitter;}
  return event;
 }
 class Form extends Element {
  constructor(){super('form');this.method='post';this.id='';this.dataset={};this.action='http://127.0.0.1:18086/rutinas/1/publicar';this.sent=0;this.buttons=[];forms.push(this);}
  hasAttribute(k){return k==='data-confirm-title'?Boolean(this.dataset.confirmTitle):k in this.attributes;}
  reportValidity(){return valid;}
  requestSubmit(button){return submit(this,button);}
  querySelectorAll(selector){return selector==='.ihg-busy'?this.buttons.filter(b=>b.classes.has('ihg-busy')):this.buttons;}
 }
 let fetches=0;
 const window={addEventListener:(k,fn)=>windowEvents.set(k,fn)};
 const context={window,document,HTMLFormElement:Form,URL,location:{href:'http://127.0.0.1:18086/rutinas'},fetch:async url=>{fetches++;return {ok:true,url:String(url),text:async()=>''};},DOMParser:class{parseFromString(){return {querySelectorAll:()=>sessions||[]};}}};
 vm.runInNewContext(source,context);
 function form(){const f=new Form();f.dataset.confirmTitle='Publicar rutina';f.dataset.confirmMessage='Acción de prueba';const b=new Element();b.name='finalizar';b.value='true';f.buttons=[b];return {f,b};}
 return {window,document,form,submit,get dialog(){return dialog;},get fetches(){return fetches;}};
}

test('Cancelar resuelve false y devuelve el foco al control inicial',async()=>{
 const env=environment();const initial=env.document.activeElement;
 const answer=env.window.IhgUI.confirm({title:'Confirmar',message:'Prueba'});
 assert.equal(env.dialog.open,true);
 env.dialog.querySelector('[data-ihg-cancel]').emit('click');
 assert.equal(await answer,false);assert.equal(env.document.activeElement,initial);assert.equal(env.dialog.open,false);
});
test('Escape cancela, sin aceptar la operación',async()=>{
 const env=environment();const answer=env.window.IhgUI.confirm({message:'Prueba'});let prevented=false;
 env.dialog.emit('cancel',{preventDefault(){prevented=true;}});
 assert.equal(await answer,false);assert.equal(prevented,true);
});
test('Confirmar espera la decisión y conserva el submitter sin deshabilitarlo',async()=>{
 const env=environment();const {f,b}=env.form();env.submit(f,b);
 assert.equal(f.sent,0);assert.equal(f.dataset.ihgPending,'true');
 env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();
 assert.equal(f.sent,1);assert.equal(f.lastSubmitter,b);assert.equal(b.disabled,false);assert.equal(b.value,'true');
 assert.equal(f.dataset.ihgSending,'true');
});
test('Doble envío se bloquea durante el modal y después de aceptar',async()=>{
 const env=environment();const {f,b}=env.form();env.submit(f,b);env.submit(f,b);
 assert.equal(f.sent,0);env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();env.submit(f,b);
 assert.equal(f.sent,1);
});
test('Cancelar no envía ni impide reintentar con confirmación',async()=>{
 const env=environment();const {f,b}=env.form();env.submit(f,b);env.dialog.querySelector('[data-ihg-cancel]').emit('click');await flush();
 assert.equal(f.sent,0);assert.equal(f.dataset.ihgPending,undefined);assert.equal(f.dataset.ihgSending,undefined);
 env.submit(f,b);env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();assert.equal(f.sent,1);
});
test('Campos inválidos se revisan antes de abrir la confirmación',()=>{
 const env=environment({valid:false});const {f,b}=env.form();env.submit(f,b);assert.equal(env.dialog,undefined);assert.equal(f.sent,0);
});
test('Rutina sin sesiones muestra validación antes de confirmar y no envía',async()=>{
 const env=environment({sessions:[]});const {f,b}=env.form();f.setAttribute('data-validar-rutina','');env.submit(f,b);await flush();
 assert.equal(env.fetches,1);assert.equal(env.dialog.querySelector('#ihg-dialog-title').textContent,'No se puede continuar');
 assert.match(env.dialog.querySelector('#ihg-dialog-description').textContent,/sesión/);assert.equal(f.sent,0);
 env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();assert.equal(f.sent,0);
});
test('Una sesión sin ejercicios impide la confirmación de publicación',async()=>{
 const env=environment({sessions:[{querySelector:()=>null}]});const {f,b}=env.form();f.setAttribute('data-validar-rutina','');env.submit(f,b);await flush();
 assert.equal(env.dialog.querySelector('#ihg-dialog-title').textContent,'No se puede continuar');
 assert.match(env.dialog.querySelector('#ihg-dialog-description').textContent,/Cada sesión/);
 env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();assert.equal(f.sent,0);
});
test('Estructura persistida completa permite confirmar la publicación',async()=>{
 const env=environment({sessions:[{querySelector:()=>({})}]});const {f,b}=env.form();f.setAttribute('data-validar-rutina','');env.submit(f,b);await flush();
 assert.equal(env.dialog.querySelector('#ihg-dialog-title').textContent,'Publicar rutina');assert.equal(f.sent,0);
 env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();assert.equal(f.sent,1);
});
test('Tab y Shift+Tab mantienen el foco entre los botones del modal',async()=>{
 const env=environment();const answer=env.window.IhgUI.confirm({message:'Prueba'});
 const cancel=env.dialog.querySelector('[data-ihg-cancel]'),ok=env.dialog.querySelector('[data-ihg-ok]');
 cancel.focus();env.dialog.emit('keydown',{key:'Tab',shiftKey:true,preventDefault(){}});assert.equal(env.document.activeElement,ok);
 env.dialog.emit('keydown',{key:'Tab',shiftKey:false,preventDefault(){}});assert.equal(env.document.activeElement,cancel);
 cancel.emit('click');await answer;
});

test('Bitácora valida antes del modal y usa exactamente la confirmación acordada',async()=>{
 const env=environment();const {f,b}=env.form();f.id='bitacora-form';delete f.dataset.confirmTitle;
 let validaciones=0;f.validarBitacora=confirmar=>{assert.equal(confirmar,true);validaciones++;return true;};
 env.submit(f,b);assert.equal(validaciones,1);assert.equal(f.sent,0);
 assert.equal(env.dialog.querySelector('#ihg-dialog-title').textContent,'¿Confirmar entrenamiento?');
 assert.equal(env.dialog.querySelector('#ihg-dialog-description').textContent,'El entrenamiento quedará registrado como realizado y no podrás editarlo después');
 assert.equal(env.dialog.querySelector('[data-ihg-cancel]').textContent,'Volver a editar');
 assert.equal(env.dialog.querySelector('[data-ihg-ok]').textContent,'Confirmar entrenamiento');
 env.submit(f,b);env.dialog.querySelector('[data-ihg-ok]').emit('click');env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();
 assert.equal(f.sent,1);assert.equal(f.lastSubmitter,b);
});

test('Bitácora incompleta no abre modal ni envía; cancelar o Escape permite guardar borrador',async()=>{
 const incomplete=environment();const first=incomplete.form();first.f.id='bitacora-form';first.f.validarBitacora=()=>false;
 incomplete.submit(first.f,first.b);assert.equal(incomplete.dialog,undefined);assert.equal(first.f.sent,0);
 for(const modo of ['cancelar','Escape']){
  const env=environment();const {f,b}=env.form();f.id='bitacora-form';delete f.dataset.confirmTitle;f.validarBitacora=()=>true;
  env.submit(f,b);
  if(modo==='cancelar')env.dialog.querySelector('[data-ihg-cancel]').emit('click');
  else env.dialog.emit('cancel',{preventDefault(){}});
  await flush();assert.equal(f.sent,0);assert.equal(f.dataset.ihgPending,undefined);
  b.value='false';env.submit(f,b);assert.equal(f.sent,1);assert.equal(f.lastSubmitter.value,'false');
 }
});

test('name=id oculta form.id pero el atributo identifica la bitácora y cancelar nunca envía',async()=>{
 const env=environment();const {f,b}=env.form();delete f.dataset.confirmTitle;
 f.setAttribute('id','bitacora-form');f.id={tagName:'INPUT',name:'id',value:'4'};
 f.validarBitacora=()=>true;
 env.submit(f,b);
 assert.equal(f.sent,0);assert.equal(env.dialog.open,true);
 assert.equal(env.dialog.querySelector('#ihg-dialog-title').textContent,'¿Confirmar entrenamiento?');
 env.dialog.querySelector('[data-ihg-cancel]').emit('click');await flush();
 assert.equal(f.sent,0);assert.equal(f.dataset.ihgSending,undefined);
 env.submit(f,b);assert.equal(f.sent,0);env.dialog.querySelector('[data-ihg-ok]').emit('click');await flush();
 assert.equal(f.sent,1);
});

test('Bitácora sin inicializador o sin series no puede confirmar aunque se habilite el control',()=>{
 for(const validator of [undefined,()=>false]){
  const env=environment();const {f,b}=env.form();delete f.dataset.confirmTitle;
  f.setAttribute('id','bitacora-form');f.id={name:'id'};f.validarBitacora=validator;
  env.submit(f,b);assert.equal(f.sent,0);assert.equal(env.dialog,undefined);
 }
});
