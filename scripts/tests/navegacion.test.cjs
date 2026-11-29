// Contratos de estado/eventos con DOM controlado; no es Chrome ni valida geometría CSS.
const test=require('node:test'), assert=require('node:assert/strict'), vm=require('node:vm'), fs=require('node:fs'), path=require('node:path');
const source=fs.readFileSync(path.resolve(__dirname,'../../src/main/resources/static/js/navegacion.js'),'utf8');
function env(mobile=true,preInert=false){
 const events={},windowEvents={};const doc={activeElement:null};
 class El{
  constructor(){this.hidden=false;this.inert=false;this.attrs={};this.events={};this.classes=new Set();this.classList={add:x=>this.classes.add(x),remove:x=>this.classes.delete(x)};}
  setAttribute(k,v){this.attrs[k]=v;}removeAttribute(k){delete this.attrs[k];}
  addEventListener(k,fn){this.events[k]=fn;}focus(){doc.activeElement=this;}
  getClientRects(){return this.hidden?[]:[{}];}closest(){return this.isLink?this:null;}
 }
 const menu=new El(),toggle=new El(),backdrop=new El(),close=new El(),main=new El(),link=new El(),logout=new El();link.isLink=true;main.inert=preInert;
 const items=[close,link,logout];menu.querySelectorAll=()=>items;menu.contains=e=>items.includes(e);
 const media={matches:mobile,addEventListener(k,fn){this[k]=fn;}};
 doc.getElementById=id=>id==='menu-principal'?menu:null;
 doc.querySelector=s=>({'[data-nav-toggle]':toggle,'[data-nav-backdrop]':backdrop,'[data-nav-close]':close,'.layout > .main':main}[s]);
 doc.body=new El();doc.documentElement=new El();doc.addEventListener=(k,fn)=>events[k]=fn;
 const win={matchMedia:()=>media,addEventListener:(k,fn)=>windowEvents[k]=fn};
 vm.runInNewContext(source,{document:doc,window:win});
 const key=(key,shiftKey=false)=>{let prevented=false;events.keydown({key,shiftKey,preventDefault(){prevented=true;}});return prevented;};
 return {doc,win,menu,toggle,backdrop,close,main,link,logout,media,key,windowEvents};
}
test('Móvil inicia cerrado, control visible y menú fuera del foco',()=>{const e=env();assert.equal(e.toggle.hidden,false);assert.equal(e.menu.inert,true);assert.equal(e.menu.attrs['aria-hidden'],'true');assert.equal(e.toggle.attrs['aria-expanded'],'false');assert.equal(e.backdrop.hidden,true);});
test('Abrir muestra etiquetas/menú, actualiza ARIA y enfoca Cerrar',()=>{const e=env();e.toggle.events.click();assert.equal(e.win.IhgNavigation.isOpen(),true);assert.equal(e.toggle.attrs['aria-expanded'],'true');assert.equal(e.menu.inert,false);assert.equal(e.main.inert,true);assert.equal(e.backdrop.hidden,false);assert.equal(e.doc.activeElement,e.close);});
test('Cerrar por botón restaura contenido y foco al control Menú',()=>{const e=env();e.win.IhgNavigation.open();e.close.events.click();assert.equal(e.win.IhgNavigation.isOpen(),false);assert.equal(e.main.inert,false);assert.equal(e.doc.activeElement,e.toggle);});
test('Escape cierra sin dejar contenido inerte',()=>{const e=env();e.win.IhgNavigation.open();assert.equal(e.key('Escape'),true);assert.equal(e.main.inert,false);assert.equal(e.menu.inert,true);});
test('Clic fuera cierra el menú',()=>{const e=env();e.win.IhgNavigation.open();e.backdrop.events.click();assert.equal(e.win.IhgNavigation.isOpen(),false);assert.equal(e.doc.activeElement,e.toggle);});
test('Tab y Shift+Tab conservan el ciclo entre primer control y logout',()=>{const e=env();e.win.IhgNavigation.open();e.close.focus();assert.equal(e.key('Tab',true),true);assert.equal(e.doc.activeElement,e.logout);assert.equal(e.key('Tab'),true);assert.equal(e.doc.activeElement,e.close);});
test('Escritorio mantiene el menú disponible y no abre drawer',()=>{const e=env(false);e.win.IhgNavigation.open();assert.equal(e.win.IhgNavigation.isOpen(),false);assert.equal(e.menu.inert,false);assert.equal(e.menu.attrs['aria-hidden'],undefined);assert.equal(e.main.inert,false);});
test('Al pasar a escritorio se limpia el estado móvil',()=>{const e=env();e.win.IhgNavigation.open();e.media.matches=false;e.media.change();assert.equal(e.win.IhgNavigation.isOpen(),false);assert.equal(e.menu.inert,false);assert.equal(e.main.inert,false);assert.equal(e.backdrop.hidden,true);});
test('Cerrar respeta un estado inert previo del contenido',()=>{const e=env(true,true);e.win.IhgNavigation.open();e.win.IhgNavigation.close();assert.equal(e.main.inert,true);});
test('Navegar o volver desde historial no deja el drawer abierto',()=>{const e=env();e.win.IhgNavigation.open();e.menu.events.click({target:e.link});assert.equal(e.win.IhgNavigation.isOpen(),false);e.win.IhgNavigation.open();e.windowEvents.pageshow();assert.equal(e.win.IhgNavigation.isOpen(),false);assert.equal(e.main.inert,false);});

function image(complete,naturalWidth){const node={hidden:false,complete,naturalWidth,events:{},addEventListener(k,fn){this.events[k]=fn;}};const fallback={hidden:true};node.closest=()=>({querySelector:()=>fallback});return {node,fallback};}
function images(items){const code=fs.readFileSync(path.resolve(__dirname,'../../src/main/resources/static/js/imagenes-ejercicios.js'),'utf8');vm.runInNewContext(code,{document:{querySelectorAll:()=>items.map(i=>i.node)}});}
test('Imagen rota utiliza el estado local sin imagen',()=>{const i=image(false,0);images([i]);i.node.events.error();assert.equal(i.node.hidden,true);assert.equal(i.fallback.hidden,false);});
test('Imagen cargada permanece visible y el fallo previo también se detecta',()=>{const ok=image(true,160),bad=image(true,0);images([ok,bad]);assert.equal(ok.node.hidden,false);assert.equal(ok.fallback.hidden,true);assert.equal(bad.node.hidden,true);assert.equal(bad.fallback.hidden,false);});
