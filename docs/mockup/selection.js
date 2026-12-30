{
const P={radio:'<circle cx="12" cy="12" r="2"/><path d="M8 16a5.700 5.700 0 0 1 0-8M16 8a5.700 5.700 0 0 1 0 8M5 19a10 10 0 0 1 0-14M19 5a10 10 0 0 1 0 14"/>',artist:'<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4.500 3.500-7 8-7s8 2.500 8 7"/>',album:'<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="2.500"/>',info:'<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>',trash:'<path d="M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13"/>',back:'<path d="M15 5l-7 7 7 7"/>',x:'<path d="M6 6l12 12M18 6L6 18"/>',dots:'<path d="M12 5h.01M12 12h.01M12 19h.01" stroke-width="3"/>',check:'<path d="M5 12l5 5 9-10"/>',
all:'<path d="M3 12l4.500 4.500L15 8M12 15l1.500 1.500L22 8"/>',heart:'<path d="M12 20C5 15 3 12 3 8.500A4.500 4.500 0 0 1 12 7a4.500 4.500 0 0 1 9 1.500C21 12 19 15 12 20z"/>',
play:'<path d="M7 5l12 7-12 7z"/>',shuffle:'<path d="M3 7h4l10 10h4M3 17h4l3-3M14 10l3-3h4M18 4l3 3-3 3M18 14l3 3-3 3"/>',next:'<path d="M4 6h16M4 11h9M4 16h6M15 13l6 3.500-6 3.500z"/>',queue:'<path d="M4 6h16M4 11h16M4 16h8M18 14v7M14.500 17.500h7"/>',
add:'<path d="M4 6h12M4 11h12M4 16h7M18 13v8M14 17h8"/>',list:'<path d="M9 6h12M9 12h12M9 18h12M4 6h.01M4 12h.01M4 18h.01"/>',grid:'<path d="M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"/>',
prev:'<path d="M19 5L9 12l10 7zM5 5v14"/>',skip:'<path d="M5 5l10 7-10 7zM19 5v14"/>',pause:'<path d="M8 5v14M16 5v14" stroke-width="3.500"/>',
home:'<path d="M3 11l9-7 9 7M5.500 9.500V20h13V9.500M10 20v-6h4v6"/>',library:'<path d="M5 4v16M10 4v16M14 5l5 15"/>',gear:'<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2"/>'};
const ic=(n,z=24,full)=>`<svg width="${z}" height="${z}" viewBox="0 0 24 24" fill="${full?'currentColor':'none'}" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${P[n]}</svg>`;
const songs=[['Cold Station','Los Cuarzos',6,199],['Dark Lighthouse','Marea Baja · Lu Ferreyra',1,252],['Fog','Marea Baja',5,167],['Harbor Lights','Lu Ferreyra',5,287],['Last Bus Home','Nadir Club · Los Cuarzos',9,226],['Letters to the Port','Marea Baja · Tomás Ibarra',1,234],['Paper Engine','Hotel Transistor',2,161],['Pier 3','Marea Baja',1,218],['Slow River','Río Quieto',3,244],['Southeaster','Marea Baja',1,301],['Zenith','Nadir Club',4,372]].map(([t,s,p,d])=>({t,s,p,d,n:1}));
const albums=[['Apogee','Nadir Club',4,9],['Blue Bicycle','Lu Ferreyra',5,11],['Dark Lighthouse','Marea Baja',1,10],['Fog Harbor','Lu Ferreyra',5,8],['Fourteen Floors','Hotel Transistor',2,12],['Into the Hills','Río Quieto',3,7],['Los Cuarzos','Los Cuarzos',6,10],['Low Tide','Marea Baja',7,9],['Night Bus','Nadir Club',9,13],['Paper Sun','Tomás Ibarra',8,10]].map(([t,s,p,n])=>({t,s,p,n}));
const artists=[['Hotel Transistor',2,1,12],['Los Cuarzos',6,1,10],['Lu Ferreyra',5,2,19],['Marea Baja',1,2,19],['Nadir Club',4,2,22],['Río Quieto',3,1,7],['Tomás Ibarra',8,1,10]].map(([t,p,a,n])=>({t,s:`${a} ${a>1?'albums':'album'} · ${n} songs`,p,n}));
const genres=[['Dream Pop',1,3,28],['Folk',3,2,17],['Indie Rock',2,4,41],['Post-Punk',4,2,22],['Shoegaze',9,3,30]].map(([t,p,a,n])=>({t,s:`${a} albums · ${n} songs`,p,n}));
const decades=[['20s',8,3,28],['10s',1,4,41],['00s',5,2,22],['90s',7,3,30],['No year',4,1,9]].map(([t,p,a,n])=>({t,s:`${a} ${a>1?'albums':'album'} · ${n} songs`,p,n}));
const data={Artists:artists,Albums:albums,Genres:genres,Decades:decades,Tracks:songs},word={Artists:'artist',Albums:'album',Genres:'genre',Decades:'decade',Tracks:'song'};
const plural=(n,w)=>`${n} ${w}${n===1?'':'s'}`,clock=d=>`${d/60|0}:${String(d%60).padStart(2,'0')}`;
const albumOf={6:'Los Cuarzos',1:'Dark Lighthouse',5:'Fog Harbor',9:'Night Bus',2:'Fourteen Floors',3:'Into the Hills',4:'Apogee'};
const len=d=>{const m=Math.max(1,Math.round(d/60));return m<60?`${m} min`:`${m/60|0} h ${m%60} min`};
function phone(root,kind){
 const s={tab:'Tracks',grid:true,sel:new Set(),fav:{Artists:new Set(),Albums:new Set([2]),Genres:new Set(),Decades:new Set(),Tracks:new Set([1,7])},open:false,toast:null,out:new Set()};const list=kind==='list';let timer,suppress=false;
 const items=()=>data[s.tab],live=()=>items().map((_,i)=>i).filter(i=>!s.out.has(i)),fav=()=>s.fav[s.tab],picking=()=>s.sel.size>0;
 const say=(text,undo)=>{clearTimeout(timer);s.toast={text,undo};timer=setTimeout(()=>{s.toast=null;draw()},5000)};
 const end=()=>{s.sel.clear();s.open=false;s.go=null};
 const chosen=()=>[...s.sel].sort((a,b)=>a-b);
 const total=()=>chosen().reduce((n,i)=>n+items()[i].n,0);
 const time=()=>len(chosen().reduce((n,i)=>n+(items()[i].d||items()[i].n*243),0));
 const uniq=k=>[...new Set(chosen().flatMap(i=>k==='artist'?items()[i].s.split(' · '):[albumOf[items()[i].p]]))];
 const allFav=()=>picking()&&chosen().every(i=>fav().has(i));
 const heading=()=>plural(s.sel.size,word[s.tab]);
 const toggle=i=>{s.sel.has(i)?s.sel.delete(i):s.sel.add(i);if(!s.sel.size)s.open=false;draw()};
 const acts={
  tab:v=>{if(picking())return;s.tab=v;draw(true)},view:()=>{s.grid=!s.grid;draw(true)},
  close:()=>{end();draw()},all:()=>{s.sel.size===live().length?end():live().forEach(i=>s.sel.add(i));draw()},
  sheet:()=>{s.open=true;draw()},shut:()=>{s.open=false;s.go=null;draw()},go:v=>{const u=uniq(v);if(u.length===1)return acts.to(u[0]);s.go=v;draw()},to:()=>{end();draw()},
  heart:()=>{const f=fav(),before=new Set(f),off=allFav();chosen().forEach(i=>off?f.delete(i):f.add(i));say(off?'Removed from favorites.':'Added to favorites.',()=>{s.fav[s.tab]=before});draw()},
  run:()=>{end();draw()},
  drop:()=>{const gone=chosen();gone.forEach(i=>s.out.add(i));end();say('Removed from the playlist.',()=>gone.forEach(i=>s.out.delete(i)));draw()},
  undo:()=>{s.toast.undo();s.toast=null;draw()},
  one:v=>{end();s.sel.add(+v);s.single=true;s.open=true;draw()},
 };
 const b=(a,l,body,c='icon',v='')=>`<button data-a="${a}" data-v="${v}" aria-label="${l}" class="${c}">${body}</button>`;
 const tick=i=>picking()&&!s.single?`<span class="tick">${s.sel.has(i)?ic('check',16):''}</span>`:'';
 const cls=i=>s.sel.has(i)&&!s.single?'sel':'';
 const row=(x,i)=>`<div class="lane" data-i="${i}"><div class="under">${ic('heart',22,true)}<span>Add to favorites</span></div><div class="under left"><span>Remove</span>${ic('trash',20)}</div><div class="song ${cls(i)}"><span class="pic pic${x.p}">${s.sel.has(i)&&!s.single?tick(i):''}</span><div class="two-lines"><div class="t">${x.t}</div><div class="s">${x.s}</div></div><span class="mark">${fav().has(i)?ic('heart',16,true):''}</span>${x.d?`<span class="time">${clock(x.d)}</span>`:''}${picking()&&!s.single?'<span style="width:12px"></span>':b('one','Options',ic('dots',20),'tool',i)}</div></div>`;
 const cell=(x,i)=>`<div class="cell ${cls(i)}" data-i="${i}"><div class="pic pic${x.p}">${tick(i)}${fav().has(i)?`<span class="fav">${ic('heart',15,true)}</span>`:''}</div><div class="line"><div class="two-lines"><div class="t">${x.t}</div><div class="s">${x.s}</div></div>${picking()&&!s.single?'':b('one','Options',ic('dots',20),'tool',i)}</div></div>`;
 const covers=()=>{const c=[...new Set(chosen().map(i=>items()[i].p))].slice(0,4),k=c.length>3?4:c.length>2?3:c.length;return `<span class="mosaic ${['','','two','three','four'][k]}">${c.map(p=>`<span class="pic pic${p}"></span>`).join('')}</span>`};
 const head=()=>{const x=s.single&&items()[chosen()[0]];return `<div class="head2">${covers()}<div class="two-lines"><div class="t">${x?x.t:heading()}</div><div class="s">${x?x.s:s.tab==='Tracks'?time():`${plural(total(),'song')} · ${time()}`}</div></div>${x&&['Artists','Genres','Decades'].includes(s.tab)?'':`<span style="color:var(--primary)">${b('heart','Favorites',ic('heart',24,allFav()))}</span>`}${x&&(s.tab==='Albums'||s.tab==='Tracks')?b('run','Information',ic('info'),'icon','info'):''}</div>`};
 const it=(v,l)=>b('run',l,ic(v)+l,'item',v);
 const radioName=()=>s.single?`Play ${word[s.tab]} radio`:'';
 const full=()=>it('play','Play')+(s.single&&s.tab==='Tracks'?'':it('shuffle','Shuffle'))+(s.single?it('radio',radioName()):'')+it('next','Play next')+it('queue','Add to queue')+it('add','Add to playlist')
  +(s.single&&s.tab==='Tracks'?b('go','Go to artist',ic('artist')+'Go to artist','item','artist')+b('go','Go to album',ic('album')+'Go to album','item','album'):'')+(list?b('drop','Remove from playlist',ic('trash')+'Remove from playlist','item'):'');
 const pick=()=>`<h3>Go to ${s.go}</h3>${uniq(s.go).map(n=>b('to',n,ic(s.go)+n,'item',n)).join('')}`;
 const sheet=()=>`<div class="scrim" data-a="${s.single?'close':'shut'}"></div><div class="sheet">${head()}${s.go?pick():full()}</div>`;
 function bottom(){
  return `<div class="mini"><span class="pic pic1" style="width:48px;height:48px;border-radius:8px;margin-right:12px"></span><div class="two-lines"><div class="t">Iron Tide</div><div class="s">Marea Baja</div></div><span class="icon">${ic('prev')}</span><span class="icon">${ic('pause')}</span><span class="icon">${ic('skip')}</span></div>`;
 }
 function draw(top){
  if(!s.sel.size||!s.open)s.single=s.single&&s.open&&s.sel.size>0;
  if(!s.open&&s.wasSingle&&!s.single)s.sel.clear();
  s.wasSingle=s.single;
  const y=top?0:root.querySelector('.scroll')?.scrollTop||0,p=picking()&&!s.single,g=s.tab!=='Tracks'&&s.grid;
  const bar=p?`<div class="bar picking">${b('close','Cancel selection',ic('x'))}<h1>${heading()}</h1>${b('all','Select all',ic('all'))}${b('sheet','Options of the selection',ic('dots'))}</div>`
   :list?`<div class="bar"><span class="icon">${ic('back')}</span><h1>Road trip</h1></div>`:`<div class="bar"><span class="lead"><span class="appicon"></span></span><h1>Library</h1>${s.tab==='Tracks'?`<span class="icon">${ic('shuffle')}</span>`:b('view','Grid or list',ic(g?'list':'grid'))}</div>`;
  root.innerHTML=`<div class="phone">${bar}<div class="tabs" style="${list?'display:none':p?'opacity:.38':''}">${Object.keys(data).map(t=>b('tab',t,t,t===s.tab?'on':'',t)).join('')}</div>
  <div class="scroll">${g?`<div class="grid">${items().map(cell).join('')}</div>`:`<div class="pad" style="gap:4px">${live().map(i=>row(items()[i],i)).join('')}</div>`}</div>${bottom()}
  <div class="nav">${[['home','Home'],['library','Library'],['list','Playlists'],['gear','Settings']].map(([n,t],i)=>`<span class="${i===(list?2:1)?'on':''}">${ic(n,22)}${t}</span>`).join('')}</div>
  ${s.open?sheet():''}${s.toast?`<div class="toast"><span>${s.toast.text}</span>${s.toast.undo?b('undo','Undo','Undo',''):''}</div>`:''}</div>`;
  root.querySelector('.scroll').scrollTop=y;
 }
 root.addEventListener('contextmenu',e=>e.preventDefault());
 root.addEventListener('click',e=>{
  if(suppress){suppress=false;return}
  const a=e.target.closest('[data-a]');if(a)return acts[a.dataset.a](a.dataset.v);
  const i=e.target.closest('[data-i]');if(!i)return;
  if(picking())toggle(+i.dataset.i);
 });
 root.addEventListener('pointerdown',e=>{
  suppress=false;const el=e.target.closest('[data-i]');if(!el||e.target.closest('[data-a]'))return;
  const i=+el.dataset.i,x=e.clientX,y=e.clientY,lane=el.classList.contains('lane'),card=lane&&el.querySelector('.song');
  const right=lane&&!picking()&&!fav().has(i)&&s.tab==='Tracks',left=list&&!picking();let by=0,mode=null;
  const hold=setTimeout(()=>{if(mode)return;mode='hold';suppress=true;off();if(!s.sel.has(i))toggle(i)},450);
  const move=m=>{const dx=m.clientX-x,dy=m.clientY-y;
   if(!mode){if(Math.abs(dy)>10){clearTimeout(hold);mode='scroll';return}if(Math.abs(dx)<10)return;clearTimeout(hold);mode=dx>0?(right?'right':'none'):(left?'left':'none')}
   if(mode!=='right'&&mode!=='left')return;by=mode==='right'?Math.max(0,Math.min(dx,170)):Math.min(0,dx);el.classList.add('moving',mode);el.classList.toggle('ready',Math.abs(by)>100);card.style.transform=`translateX(${by}px)`};
  const up=()=>{clearTimeout(hold);off();if(mode==='none'||mode==='scroll'){suppress=true;setTimeout(()=>suppress=false,50)}if(mode!=='right'&&mode!=='left')return;suppress=true;setTimeout(()=>suppress=false,50);const done=Math.abs(by)>100;card.style.transition='transform .18s';card.style.transform=done&&mode==='left'?'translateX(-100%)':'';
   setTimeout(()=>{if(done&&mode==='left'){s.out.add(i);say('Removed from the playlist.',()=>s.out.delete(i))}else if(done){const f=fav();f.add(i);say('Added to favorites.',()=>f.delete(i))}draw()},190)};
  const off=()=>{removeEventListener('pointermove',move);removeEventListener('pointerup',up);removeEventListener('pointercancel',up)};
  addEventListener('pointermove',move);addEventListener('pointerup',up);addEventListener('pointercancel',up);
 });
 draw();const pose=root.dataset.pose;if(pose==='pick'||pose==='menu')s.sel=new Set([1,2,4]);if(pose==='albums'){s.tab='Albums';s.sel=new Set([0,1,3,7])}if(pose==='menu'||pose==='albums')s.open=true;draw();
 if(list)[[0,'right',130],[3,'left',-130]].forEach(([i,m,x])=>{const l=root.querySelector(`[data-i="${i}"]`);l.classList.add('moving',m,'ready');l.querySelector('.song').style.transform=`translateX(${x}px)`});
}
[['selecting','menu','pick','Selecting songs: hold one, then tap the others'],['selection-songs','menu','menu','The options of several songs, headed by a cover made of theirs, how many they are and how long they last'],
['selection-albums','menu','albums','The options of several albums; those of artists and genres are the same'],['swiping','list','','A playlist: swiping a song to the right adds it to Favorites; to the left takes it out']].forEach(([id,kind,pose,text])=>{
 const figure=document.createElement('figure');figure.id=id;
 figure.innerHTML=`<figcaption>${text}</figcaption>${['dark','light'].map(c=>`<div class="frame ${c}" data-pose="${pose}"></div>`).join('')}`;
 document.getElementById('selection-phones').append(figure);
 figure.querySelectorAll('.frame').forEach(f=>phone(f,kind));
});
}
