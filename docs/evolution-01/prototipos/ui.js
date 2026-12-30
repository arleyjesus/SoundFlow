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
const labels={player:'Reproductor',home:'Inicio',library:'Biblioteca',eq:'Ecualizador',settings:'Estilo',queue:'Cola',info:'Inspector'}
const concepts=['Hi-Fi','Flow','Studio'],types=['hifi','flow','studio']
const icons=(k,fill=false)=>'<svg viewBox="0 0 24 24" fill="'+(fill||['play','pause','prev','next'].includes(k)?'currentColor':'none')+'" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="'+paths[k]+'"/></svg>'
const btn=(action,content,cls='',name='',pressed=null)=>'<button data-go="'+action+'" class="'+cls+'" '+(name?'aria-label="'+name+'"':'')+(pressed===null?'':' aria-pressed="'+pressed+'"')+'>'+content+'</button>'
const icon=(a,key,name,on=null,cls='')=>btn(a,icons(key,on&&key==='heart'),'icon '+cls,name,on)
const art=i=>'<img alt="" src="arte/'+i+'.jpg">'
const clock=s=>Math.floor(s/60)+':'+String(s%60).padStart(2,'0')
const bar=()=>'<div class="bars" aria-hidden="true">'+Array.from({length:45},(_,i)=>'<i style="height:'+Math.round(8+73*Math.abs(Math.cos(i*.18)*Math.sin(i*.55+1)))+'%"></i>').join('')+'</div>'
const initial=()=>({page:'player',from:'home',track:0,playing:true,favs:[0,1],sec:67,filter:0,query:'',bands:[0,0,0,0,0],light:false,oled:false,color:true,quiet:false,repeat:false,shuffle:false})
let states=types.map(initial)
function row(s,i,mini=false,idx=false){
 const [t,a]=tracks[i]
 return btn(mini?'player':'song'+i,(idx?'<span class="idx">0'+(i+1)+'</span>':'')+art(i)+'<span><b>'+t+'</b><small>'+a+'</small></span>','track '+(!mini&&s.track===i?'active':''),'Abrir '+t)
}
const fav=(s,i)=>icon('fav'+i,'heart','Favorito, '+tracks[i][0],s.favs.includes(i))
const play=(s,large=false)=>icon('play',s.playing?'pause':'play',s.playing?'Pausar':'Reproducir',null,large?'primary play':'')
const queue=(s)=>Array.from({length:5},(_,i)=>(s.track+(s.shuffle?[3,1,4,2,5][i]:i+1))%6)
function songs(s,list,studio=false){return list.map(i=>'<div class="row">'+row(s,i,false,studio)+fav(s,i)+'</div>').join('')||'<p class="zero">Sin resultados. Prueba otro título o cambia el filtro.</p>'}
function results(s,k){
 const norm=x=>x.normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase()
 const ids=tracks.map((_,i)=>i).filter(i=>(s.filter!==1||s.favs.includes(i))&&norm(tracks[i].join(' ')).includes(norm(s.query)))
 if(s.filter===2){let seen=new Set(); return '<div class="grid">'+ids.filter(i=>!seen.has(tracks[i][2])&&seen.add(tracks[i][2])).map(i=>btn('album'+i,art(i)+'<b>'+tracks[i][2]+'</b>')).join('')+'</div>'+(ids.length?'':'<p>Sin álbumes.</p>')}
 if(k===1&&!s.filter)return '<div class="grid">'+ids.map(i=>btn('song'+i,art(i)+'<b>'+tracks[i][0]+'</b>')).join('')+'</div>'+(ids.length?'':'<p>Sin resultados.</p>')
 return songs(s,ids,k===2)
}
function render(k,keep=false){
 const s=states[k],i=s.track,[t,a,album]=tracks[i],p=s.page,studio=k===2,root=document.querySelector('#phone'+k),scroll=root.querySelector('.scroll')?.scrollTop||0
 const focused=root.contains(document.activeElement)?document.activeElement.dataset.go:null
 root.className=['phone',types[k],s.light?'light':s.oled?'oled':'',s.quiet?'quiet':''].join(' ')
 root.style.setProperty('--accent',k===1&&s.color&&!s.light?['#ffb9a7','#9aebbd','#efb8fa','#ffce8c','#e4d9c3','#a9c7ff'][i]:'')
 let title=p==='home'?'SoundFlow':labels[p]
 let heading='<strong>'+title+'</strong>'+icon('player','play','Reproductor')
 let body=''
 let foot='<div class="mini">'+row(s,i,true)+play(s)+icon('next','next','Siguiente')+'</div><nav class="nav" aria-label="Navegación '+concepts[k]+'">'+['home','library','eq','settings'].map(page=>btn(page,icons(page)+labels[page],page===p?'active':'','',page===p)).join('')+'</nav>'
 if(p==='player'){
 heading=icon('close','back','Minimizar')+'<span>'+['Ahora suena',album,'Sesión local'][k]+'</span>'+icon('queue','queue','Ver cola')
 body=(studio?'':'<div class="cover">'+art(i)+'</div>')+'<div class="meta">'+(studio?art(i):'')+'<div><h1>'+t+'</h1><p>'+a+'</p></div>'+fav(s,i)+'</div>'
 body+=btn('info',icons('info')+(studio?'Archivo · FLAC / 44,1 kHz / 16 bits':'FLAC   ·   44,1 kHz   ·   16 bits'),'detail')
 if(studio)body+='<p class="intro">Salida del dispositivo sin medir</p>'+bar()
 body+='<div><input class="seek" type="range" min="0" max="245" value="'+s.sec+'" aria-label="Posición simulada"><div class="time"><span>'+clock(s.sec)+'</span><span>4:05</span></div></div>'
 body+='<div class="transport">'+icon('shuffle','shuffle','Aleatorio',s.shuffle)+icon('prev','prev','Anterior')+play(s,true)+icon('next','next','Siguiente')+icon('repeat','repeat','Repetir pista',s.repeat)+'</div>'
 if(studio)body+='<div><h2>A continuación</h2>'+songs(s,queue(s).slice(0,2),true)+'</div>'
 foot='<div class="nav">'+btn('eq',icons('eq')+'Ecualizador')+btn('library',icons('library')+'Biblioteca')+btn('settings',icons('settings')+'Estilo')+'</div>'
 }else if(p==='home'){
 heading='<strong>SoundFlow</strong>'+icon('library','search','Buscar en biblioteca')
 body='<h2 class="intro">Seguir escuchando</h2>'+(studio?row(s,i,true):btn('player',art(i)+'<div><h1>'+t+'</h1><p>'+a+' · '+album+'</p></div>','hero'))+'<div class="chips">'+btn('favorites',icons('heart')+' Favoritos · '+s.favs.length,'selected')+btn('queue',icons('queue')+' Cola')+'</div><h2>'+(studio?'Orden de sesión':'De tu colección')+'</h2>'+results({...s,query:'',filter:0},k)
 }else if(p==='library'){
 body='<input type="search" class="search" aria-label="Buscar" placeholder="Título, artista o álbum"><div class="chips">'+['Canciones','Favoritos','Álbumes'].map((str,j)=>btn('filter'+j,str,s.filter===j?'selected':'','',s.filter===j)).join('')+'</div><div class="results">'+results(s,k)+'</div>'
 }else if(p==='eq'){
 body='<h1 class="intro">'+['Ajuste tonal','Tu sonido','Control de bandas'][k]+'</h1><p>Simulación gráfica · Sin procesamiento</p>'+(k===1?bar():'')+'<div class="panel">'+[60,230,910,3600,14000].map((hz,j)=>'<label class="field">'+(hz>1000?hz/1000+' kHz':hz+' Hz')+'<input type="range" min="-12" max="12" value="'+s.bands[j]+'" data-band="'+j+'"><output>'+s.bands[j]+' dB</output></label>').join('')+'</div>'+btn('flat','Restablecer bandas','primary')
 }else if(p==='settings'){
 body='<h1 class="intro">Prisma '+concepts[k]+'</h1><p>Personaliza este reproductor.</p><div class="panel">'+[['light','Tema claro'],['oled','Negro OLED'],['quiet','Reducir movimiento'],...(k===1?[['color','Color de la portada']]:[])].map(([id,name])=>btn(id,name+icons(s[id]?'yes':'no'),'wide row','',s[id])).join('')+'</div>'+btn('player','Volver a la música','primary')
 }else{
 heading=icon('player','left','Volver')+'<span>'+title+'</span>'+icon(p==='queue'?'info':'queue',p==='queue'?'info':'queue',p==='queue'?'Inspector':'Cola')
 body=row(s,i,true)+(p==='queue'?'<h2>A continuación</h2>'+songs(s,queue(s),studio):'<h2>Archivo simulado</h2><div class="panel"><p>FLAC · 16 bits · 44,1 kHz</p><p>2 canales · Estéreo</p><p>Álbum · '+album+'</p></div><h2>Salida de Android</h2><p>Sin medición. El sistema o los efectos pueden modificar la señal.</p>')
 }
 root.innerHTML='<div class="head">'+heading+'</div><section class="scroll '+(p==='player'?'player':'')+'">'+body+'</section>'+foot
 if(p==='library')root.querySelector('.search').value=s.query
 if(p==="player")root.querySelector(".seek").style.setProperty("--pct",s.sec/2.45+"%")
 if(keep){root.querySelector('.scroll').scrollTop=scroll;if(focused)root.querySelector('[data-go="'+focused+'"]')?.focus({preventScroll:true})}
}
function go(k,a){
 let s=states[k],n=Number(a.slice(-1)),prev=s.page
 if(a in labels){if(a==='player'&&!['queue','info','player'].includes(prev))s.from=prev;s.page=a}
 else if(a==='close')s.page=s.from
 else if(a.startsWith('fav')&&a!=='favorites')s.favs=s.favs.includes(n)?s.favs.filter(j=>j!==n):[...s.favs,n]
 else if(a==='favorites'){s.page='library';s.filter=1;s.query=''}
 else if(a.startsWith('album')){s.page='library';s.query=tracks[n][2];s.filter=0}
 else if(a.startsWith('filter')){s.filter=n;s.query=''}
 else if(a.startsWith('song')||a==='next'||a==='prev'){
 if(a.startsWith('song')){s.track=n;s.from=prev==='queue'?'home':prev;s.page='player'}
 else s.track=a==='prev'?(s.track+5)%6:queue(s)[0]
 s.playing=true;s.sec=0
 }else if(a==='play')s.playing=!s.playing
 else if(a==='flat')s.bands.fill(0)
 else if(typeof s[a]==='boolean'){s[a]=!s[a];if(a==='oled'&&s.oled)s.light=false;if(a==='light'&&s.light)s.oled=false}
 render(k,s.page===prev);sync()
}
function sync(){
 document.querySelectorAll('#pages button').forEach(b=>b.setAttribute('aria-pressed',states.every(s=>s.page===b.dataset.go)))
 document.getElementById('mode').textContent=states.every(s=>s.light)?'Tema oscuro':'Tema claro'
}
document.getElementById('pages').innerHTML=['player','home','library','eq','settings'].map(p=>btn(p,labels[p])).join('')
document.getElementById('stage').innerHTML=concepts.map((n,k)=>'<article><h2>Prisma '+n+'<small>'+['Escucha atenta','Color de portada','Control de sesión'][k]+'</small></h2><div role="region" aria-label="Prisma '+n+'" id="phone'+k+'" data-k="'+k+'"></div></article>').join('')
function all(){states.forEach((_,k)=>render(k));sync()}
all()
document.addEventListener('click',e=>{
 let b=e.target.closest('button');if(!b)return
 if(b.id==='reset'){states=types.map(initial);all();return}
 if(b.id==='mode'){let light=!states.every(s=>s.light);states.forEach(s=>{s.light=light;s.oled=false});all();return}
 const root=b.closest('.phone')
 if(root)go(+root.dataset.k,b.dataset.go);else states.forEach((_,k)=>go(k,b.dataset.go))
})
document.addEventListener('input',e=>{
 const el=e.target,root=el.closest('.phone');if(!root)return
 let k=+root.dataset.k,s=states[k]
 if(el.matches('.search')){s.query=el.value;root.querySelector('.results').innerHTML=results(s,k)}
 if(el.matches('.seek')){s.sec=+el.value;root.querySelector('.time span').textContent=clock(s.sec)}
 if(el.hasAttribute('data-band')){s.bands[+el.dataset.band]=+el.value;el.nextElementSibling.textContent=el.value+' dB'}
})
document.addEventListener('keydown',e=>{if(e.key==='Escape'){let r=e.target.closest('.phone');if(r)go(+r.dataset.k,states[+r.dataset.k].page==='player'?'close':'player')}})
setInterval(()=>states.forEach((s,k)=>{if(!s.playing)return
 if(++s.sec>245){if(s.repeat)s.sec=0;else return go(k,'next')}
 let el=document.querySelector('#phone'+k+' .seek')
 if(el&&document.activeElement!==el){el.value=s.sec;el.style.setProperty("--pct",s.sec/2.45+"%");el.nextElementSibling.firstChild.textContent=clock(s.sec)}
}),1000)
