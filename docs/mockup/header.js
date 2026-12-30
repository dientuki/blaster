{
const R=88;
const places=new WeakMap();
document.querySelectorAll('.header-phones .body').forEach(b=>b.style.setProperty('--tabs',(b.querySelector('.tabs')?.offsetHeight??0)+'px'));
document.querySelectorAll('.header-phones .lbody').forEach(b=>{
  const h=b.querySelector('.ltop').offsetHeight+'px';
  b.style.setProperty('--h',h);
  b.style.setProperty('--lt',h);
});
const upright=(b,v)=>{
  const p=Math.min(1,Math.max(0,v.scrollTop/R));
  b.style.setProperty('--p',p);
  b.classList.toggle('out',p>=1);
  clearTimeout(places.get(v));
  places.set(v,setTimeout(()=>{if(p>0&&p<1)v.scrollTo({top:p<.5?0:R,behavior:'smooth'})},140));
};
const lying=(b,v)=>{
  const tabs=b.querySelector('.tabs');
  if(!tabs)return;
  const top=b.querySelector('.ltop').offsetHeight,last=places.get(v)??{y:0,gone:0},y=Math.max(0,v.scrollTop);
  const gone=y===0?0:Math.min(tabs.offsetHeight,Math.max(0,last.gone+y-last.y));
  places.set(v,{y,gone});
  tabs.style.transform=`translateY(${-gone}px)`;
  b.style.setProperty('--lt',top-gone+'px');
};
document.addEventListener('scroll',e=>{
  const v=e.target;
  if(!(v instanceof Element)||!v.closest('.header-phones'))return;
  if(v.matches('.sc'))upright(v.closest('.body'),v);
  if(v.matches('.lsc'))lying(v.closest('.lbody'),v);
},true);
}
