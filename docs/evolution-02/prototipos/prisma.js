const tracks=[['Luz de páramo','Inés del Río','Cordillera'],['Marea baja','Mar Abierto','Deriva'],['Espiral','Domo','Resonancia'],['Ladera sur','Inés del Río','Cordillera'],['Bruma','Niebla','Límite'],['Umbral','Domo','Resonancia']]
const paths={
play:'M6 4L20 12 6 20Z',pause:'M6 4H10V20H6ZM14 4H18V20H14Z',next:'M5 5L16 12 5 19ZM19 5V19',prev:'M19 5L8 12 19 19ZM5 5V19',
back:'M5 9L12 16 19 9',left:'M15 5L8 12 15 19',queue:'M3 5H21M3 11H15M3 17H12M17 14L22 17 17 20Z',
heart:'M12 21L3.9 13C-2 6 7 0 12 7C17 0 26 6 20.1 13Z',shuffle:'M3 6H6C11 6 13 18 18 18H21M18 15L21 18 18 21M3 18H5Q8 18 10 15M14 9Q16 6 18 6H21M18 3L21 6 18 9',
repeat:'M4 12V9Q4 6 7 6H20L17 3M17 9L20 6M20 12V15Q20 18 17 18H4L7 21M7 15L4 18',
info:'M12 22A10 10 0 1 0 12 2A10 10 0 1 0 12 22M12 11V17M12 7V7.5',
eq:'M4 5V12M4 18V20M2 15H6M12 4V6M12 12V20M10 9H14M20 4V10M20 16V20M18 13H22',
home:'M3 10L12 3 21 10V21H15V14H9V21H3Z',library:'M4 4V20M9 4V20M14 4L20 20',settings:'M12 2A10 10 0 1 0 12 22A10 10 0 1 0 12 2M12 7A5 5 0 1 0 12 17A5 5 0 1 0 12 7',
yes:'M4 12L10 18 21 6',no:'M5 12H19',search:'M17 10A7 7 0 1 0 3 10A7 7 0 1 0 17 10M16 16L21 21'}
Object.assign(paths,{lyric:'M3 5H21M3 10H18M3 15H21M3 20H14',up:'M5 14L12 7 19 14', album:'M12 2A10 10 0 1 0 12 22A10 10 0 1 0 12 2M12 9A3 3 0 1 0 12 15A3 3 0 1 0 12 9',home:'M3 11L12 3L21 11V18Q21 21 18 21H6Q3 21 3 18ZM7 15H9L11 11L13 17L15 14H17',play:'M6 5Q6 2 9 4L20 11Q21.5 12 20 13L9 20Q6 22 6 19Z'})
const labels={player:'Reproductor',home:'Inicio',library:'Biblioteca',mini:'Minirreproductor',lyric:'Letras',queue:'Cola',albums:'Álbumes',artists:'Artistas',lists:'Playlists',search:'Buscar',eq:'Ecualizador',info:'Inspector',settings:'Personalización',empty:'Sin canciones',error:'Sin permiso'}
const models=['Flow','Hi-Fi','Studio'],kinds=['flow','hifi','studio'],modes=['light','dark','oled'],captions=['Luz y movimiento','Escucha esencial','Detalle y control']
let active=0,mode=0,states=[]
const $=s=>document.querySelector(s)
const art=i=>'../../evolution-01/prototipos/arte/'+i+'.jpg'
const icon=i=>'<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+paths[i]+'"/></svg>'
function prism(i){return `<svg aria-hidden="true" class="crystal" viewBox="0 0 360 720" preserveAspectRatio="none"><defs>
<linearGradient id="g${i}" x1=".2" x2=".85" y1="1" y2="0"><stop stop-color="#3cdfef"/><stop offset=".24" stop-color="#ebffff"/><stop offset=".48" stop-color="#b597ff"/><stop offset=".63" stop-color="#ffe6b8"/><stop offset=".83" stop-color="#fff"/><stop offset="1" stop-color="#41bef3"/></linearGradient>
<linearGradient id="f${i}" x1="0" x2="1" y1="0" y2=".25"><stop stop-color="#fff" stop-opacity="0"/><stop offset=".65" stop-color="#75deff" stop-opacity=".2"/><stop offset="1" stop-color="#fff" stop-opacity=".55"/></linearGradient>
<radialGradient id="r${i}"><stop stop-color="white" stop-opacity=".7"/><stop offset="1" stop-color="#89eeff" stop-opacity="0"/></radialGradient></defs>
<g stroke="url(#g${i})" fill="url(#f${i})">
<path d="M135 244L292 -42L403 233Z" stroke-width="2.4"/><path d="M135 244L178 253L355 -43L292 -42Z"/><path d="M178 253L418 246L404 233L135 244Z"/>
<path d="M-10 271L376 191L377 202Z" stroke="none"/><path d="M180 253L422 722L319 722Z" fill-opacity=".16" stroke-opacity=".26"/>
<path d="M0 511L207 414L389 453L210 478L5 524Z" opacity=".43"/><path d="M0 520L210 478L214 511L0 545Z" opacity=".45"/>
</g><ellipse cx="143" cy="244" rx="125" ry="15" fill="url(#r${i})" stroke="none"/></svg>`}
const go=(p,html=labels[p],c='')=>'<button class="'+c+'" data-go="'+p+'">'+html+'</button>'
const act=(a,label,body,c='ico')=>'<button type="button" data-act="'+a+'" class="'+c+'" aria-label="'+label+'">'+body+'</button>'
const link=(p,key=p)=>'<button data-go="'+p+'" class="ico" aria-label="'+labels[p]+'">'+icon(key)+'</button>'
const img=i=>'<img alt="" src="'+art(i)+'">'
const row=(i,detail=tracks[i][1],tag='')=>act('song'+i,'Abrir '+tracks[i][0],img(i)+'<span><b>'+tracks[i][0]+'</b><span class="sub">'+detail+'</span></span>'+tag,'row')
const time=n=>Math.floor(n/60)+':'+String(n%60).padStart(2,'0')
function reset(){active=0;mode=0;states=models.map((_,i)=>({p:'player',t:[0,2,1][i],pos:72,playing:false,liked:[1,3],order:[0,1,2,3,4,5],bands:[1,0,-1,2,1],accent:0,q:''}));render()}
const pills=(items,key,selected)=>items.map((v,i)=>'<button data-'+key+'="'+i+'" aria-pressed="'+(i===selected)+'">'+v+'</button>').join('')
function redraw(){
 document.body.dataset.mode=modes[mode];$('#theme').innerHTML=pills(['Claro','Oscuro','OLED'],'tone',mode)
 $('#switch').innerHTML=pills(models,'model',active)
 $('#phones').innerHTML=states.map((s,i)=>'<article data-i="'+i+'" class="model '+kinds[i]+(i===active?' active':'')+'"><div><b>0'+(i+1)+'　'+models[i]+'</b><span class="sub">'+captions[i]+'</span></div><div class="device">'+prism(i)+markup(i,s)+'</div></article>').join('')
}
function markup(i,s){
 const [name,artist,album]=tracks[s.t],liked=s.liked.includes(s.t)
 const info='<div class="stat glass panel"><div><b>FLAC</b>Formato</div><div><b>24 bits</b>Profundidad</div><div><b>96 kHz</b>Muestreo</div></div>'
 const controls=act('play',s.playing?'Pausar':'Simular reproducción',icon(s.playing?'pause':'play'),'ico play')
 const bar='<div class="bar">'+link(s.p==='player'?'home':'player',s.p==='player'?'back':'left')+'<b>'+ (s.p==='player'?'PRISMA　/　'+models[i].toUpperCase():labels[s.p])+'</b>'+link(s.p==='player'?'queue':'settings')+'</div>'
 const meta='<div class="meta"><div><h2>'+name+'</h2><p>'+artist+'　·　'+album+'</p></div>'+act('heart',liked?'Quitar de favoritos':'Añadir a favoritos',icon('heart'),'ico '+(liked?'sel':''))+'</div>'
 const hero=go('info',img(s.t)+'<span style="position:absolute;left:-9999px">Inspeccionar '+name+'</span>','hero')
 const wave='<div class="wave">'+Array.from({length:54},(_,n)=>'<i class="'+(n/54<s.pos/212?'lit':'')+'" style="height:'+Math.round(5+22*Math.abs(Math.sin(n*.71)*Math.sin(n*.15+1)))+'px"></i>').join('')+'<input aria-label="Posición" type="range" max="212" value="'+s.pos+'"></div><div class="source"><span>'+time(s.pos)+'</span>3:32</div>'
 const transport='<div class="transport">'+link('eq')+act('prev','Anterior',icon('prev'))+controls+act('next','Siguiente',icon('next'))+link('lyric')+'</div>'
 const mini='<div class="mini">'+go('player',img(s.t)+'<span><b>'+name+'</b><span class="sub">'+artist+'</span></span>','row')+act('play',s.playing?'Pausar':'Simular reproducción',icon(s.playing?'pause':'play'))+act('next','Siguiente',icon('next'))+'</div>'
 const grid=ids=>'<div class="grid">'+ids.map(n=>act('song'+n,tracks[n][0],img(n)+tracks[n][0],'tile')).join('')+'</div>'
 const rows=ids=>ids.map(n=>row(n,tracks[n][1],i===2?'<small>03:32</small>':'')).join('')
 const tabs='<div class="transport">'+go('albums')+go('artists')+go('lists')+'</div>'
 let html='',full=['player','empty','error','lyric'].includes(s.p)
 switch(s.p){
 case 'player':html=(i===2?meta+hero+info:hero+meta)+wave+transport+(i===2?'<h3>A continuación</h3>'+row((s.t+1)%6):'');break
 case 'home':html='<h2>Tu música</h2>'+(i===0?grid([0,2]):i===1?hero:info)+'<h3>Retoma la escucha</h3>'+rows(s.order.slice(0,i===2?5:3))+go('lists','Ver playlists →');break
 case 'mini':html='<h2>En escucha</h2>'+meta+mini+'<h3>Más de tu biblioteca</h3>'+rows(s.order.filter(n=>n!==s.t));full=true;break
 case 'library':html='<h2>Biblioteca</h2>'+tabs+rows(s.order);break
 case 'queue':html='<h2>Cola local</h2><h3>6 pistas · Usa la flecha para subir</h3>'+s.order.map((n,j)=>'<div class="row">'+row(n)+(j?act('up'+j,'Subir '+tracks[n][0],icon('up')):'')+'</div>').join('');break
 case 'albums':case 'artists':{
  let k=s.p==='albums'?2:1
  html='<h2>'+labels[s.p]+'</h2>'+tabs+[...new Set(tracks.map(t=>t[k]))].map(v=>{let ids=s.order.filter(n=>tracks[n][k]===v);return '<h3>'+v+'</h3>'+(i===0?grid(ids):rows(ids))}).join('');break}
 case 'lists':html='<h2>Playlists</h2>'+tabs+'<h3>Favoritos · '+s.liked.length+'</h3>'+(s.liked.length?rows(s.liked):'<p>Usa el corazón del reproductor.</p>')+'<h3>Primera luz</h3>'+grid([0,2,5]);break
 case 'search':html='<h2>Buscar</h2><input class="field" aria-label="Buscar en la muestra" placeholder="Título, artista o álbum"><div class="matches">'+rows(s.order)+'</div>';break
 case 'info':html='<h2>Inspector de audio</h2>'+meta+info+'<div class="glass panel"><small>DATOS SIMULADOS</small><h3>Archivo de origen</h3><p>Estéreo · 2 canales<br>Duración de muestra · 03:32</p><h3>Salida del dispositivo</h3><p>Sin medición de salida en este prototipo.</p></div>'+go('eq','Abrir ecualizador','pill');break
 case 'eq':html='<h2>Ecualizador</h2><div class="glass panel"><small>CURVA DE MUESTRA</small>'+['60 Hz','250 Hz','1 kHz','4 kHz','12 kHz'].map((f,n)=>'<label>'+f+'<output>'+s.bands[n]+' dB</output></label><input type="range" data-band="'+n+'" aria-label="'+f+'" min="-6" max="6" value="'+s.bands[n]+'">').join('')+act('flat','Poner a cero','Poner a cero','pill')+'</div>';break
 case 'lyric':html=meta+'<p class="sub">Marcas de prueba · toca para saltar</p>'+['Luz de entrada','Cambio de plano','Reflejo de cristal','Azul profundo','Cierre de la prueba'].map((v,n)=>act('line'+n,v,v,'big '+(Math.floor(s.pos/43)===n?'sel':''))).join('')+wave+transport;break
 case 'settings':html='<h2>Personalización</h2><div class="glass panel"><h3>Apariencia</h3>'+pills(['Claro','Oscuro','OLED'],'tone',mode)+'<h3>Color de acento</h3>'+pills(['Iris','Mar','Cobre'],'accent',s.accent)+'<p>Aplica al reproductor de esta columna.</p>'+go('player','Ver resultado','pill')+'</div>'+go('empty','Simular biblioteca vacía')+go('error','Simular permiso revocado');break
 default:html='<div class="glass panel">'+icon('library')+'<h2>'+(s.p==='error'?'Falta acceso a la carpeta':'Tu biblioteca está vacía')+'</h2><p>'+(s.p==='error'?'Las relaciones se conservan. Selecciona la misma carpeta para recuperar el acceso.':'Elige una carpeta para empezar a escuchar sin conexión.')+'</p>'+go('library','Cargar colección de muestra','pill')+'</div>'
 }
 const links=s.p==='player'?['home','info','settings']:['home','library','search','settings']
 return bar+'<div class="scroll">'+html+'</div>'+(!full?mini:'')+'<div class="tools">'+links.map(p=>go(p,icon(p)+(p==='settings'?'Estilo':labels[p]))).join('')+'</div>'
}

function render(){
 redraw()
 document.querySelectorAll('.model').forEach((e,i)=>{
 const colors=mode?['#c6b7ff','#72dfff','#ffb681']:['#50339d','#006585','#913500']
 const c=colors[states[i].accent]
 e.style.setProperty('--hot',c)
 if(states[i].accent)e.style.setProperty('--action',c)
 })
}
$('#page').innerHTML=Object.entries(labels).map(([k,v])=>'<option value="'+k+'">'+v+'</option>').join('')
$('#page').onchange=e=>{states.forEach(s=>s.p=e.target.value);render()}
$('#reset').onclick=()=>{$('#page').value='player';reset()}
function advance(s,dir){s.t=s.order[(s.order.indexOf(s.t)+dir+6)%6];s.pos=0}
document.addEventListener('click',ev=>{
 let b=ev.target.closest('button');if(!b||b.id==='reset')return
 const {go,act,tone,model,accent}=b.dataset
 if(tone!==undefined)mode=+tone
 else if(model!==undefined)active=+model
 else{
 const s=states[+b.closest('article').dataset.i]
 if(go)s.p=go
 else if(accent!==undefined)s.accent=+accent
 else if(act==='play')s.playing=!s.playing
 else if(act==='next'||act==='prev')advance(s,act==='next'?1:-1)
 else if(act==='heart')s.liked=s.liked.includes(s.t)?s.liked.filter(n=>n!==s.t):s.liked.concat(s.t)
 else if(act==='flat')s.bands.fill(0)
 else if(act.startsWith('song')){s.t=+act.slice(4);s.pos=0;s.p='player'}
 else if(act.startsWith('line'))s.pos=43*+act.slice(4)
 else if(act.startsWith('up')){let n=+act.slice(2);s.order.splice(n-1,0,s.order.splice(n,1)[0])}
 }
 render()
})
document.addEventListener('input',ev=>{
 const b=ev.target
 if(!b.closest('article'))return
 const s=states[+b.closest('article').dataset.i]
 if(b.className==='field'){
 const norm=t=>t.normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase()
 const list=s.order.filter(n=>norm(tracks[n].join(' ')).includes(norm(b.value)))
 b.nextElementSibling.innerHTML=list.map(n=>row(n)).join('')||'<p>Sin resultados</p>'
 }else if(b.dataset.band!==undefined){
 s.bands[+b.dataset.band]=+b.value;b.previousElementSibling.querySelector('output').textContent=b.value+' dB'
 }else{ s.pos=+b.value;refresh(b.closest('article'),s) }
})
function refresh(el,s){
 const wave=el.querySelector('.wave')
 if(!wave)return
 wave.querySelector('input').value=s.pos
 wave.querySelectorAll('i').forEach((v,n)=>v.classList.toggle('lit',n/54<s.pos/212))
 wave.nextElementSibling.querySelector('span').textContent=time(s.pos)
 el.querySelectorAll('.big').forEach((v,n)=>v.classList.toggle('sel',Math.floor(s.pos/43)===n))
}
setInterval(()=>states.forEach((s,i)=>{if(s.playing){if(++s.pos>212){advance(s,1);render()}else refresh(document.querySelectorAll('article')[i],s)}}),1000)
reset()
