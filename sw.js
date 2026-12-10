// Offline cache for Task Manager (app shell only; data stays in localStorage)
// Speed: cache-first (instant open, even on slow signal), refreshed quietly in the background.
const C='tm-shell-v10';
const FILES=['./','./index.html','./manifest.webmanifest','./icons/icon-192.png','./icons/icon-512.png',
  './fonts/saira-500.woff2','./fonts/saira-600.woff2','./fonts/saira-700.woff2','./fonts/saira-800.woff2','./fb.js','./widget/today.json','./icons/sc-add.png','./icons/sc-today.png','./icons/sc-mb.png','./icons/sc-salah.png'];
self.addEventListener('install',e=>{e.waitUntil(caches.open(C).then(c=>c.addAll(FILES)).catch(()=>{}).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!==C&&x!=='tm-widget').map(x=>caches.delete(x)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{
  const req=e.request;if(req.method!=='GET')return;
  const u=new URL(req.url);
  if(u.origin!==location.origin)return;               // let the browser handle other sites
  if(u.pathname.endsWith('/widget/data.json')){e.respondWith(caches.open(W).then(c=>c.match('./widget/data.json')).then(r=>r||new Response('{}',{headers:{'content-type':'application/json'}})));return}
  if(u.searchParams.has('v'))return;                   // update check must always hit the network
  const fresh=fetch(req.url,{cache:'no-cache',credentials:'same-origin'}).then(r=>{if(r.ok){const cp=r.clone();caches.open(C).then(c=>c.put(req,cp))}return r});
  e.respondWith(caches.match(req,{ignoreSearch:true}).then(hit=>{
    if(hit){e.waitUntil(fresh.catch(()=>{}));return hit}
    return fresh.catch(()=>caches.match('./index.html'));
  }));
});
self.addEventListener('notificationclick',e=>{e.notification.close();e.waitUntil(self.clients.matchAll({type:'window'}).then(cs=>{if(cs.length)return cs[0].focus();return self.clients.openWindow('./')}))});

// ---------- Windows 11 Widgets board (PWA widget). Page writes widget/data.json into the tm-widget cache. ----------
const W='tm-widget';
async function wgUpdate(tag){if(!self.widgets)return;
  const tpl=await (await caches.match('./widget/today.json')||await fetch('./widget/today.json')).text();
  const dr=await (await caches.open(W)).match('./widget/data.json');const data=dr?await dr.text():'{"date":"Task Manager","upd":"Open The App Once","due":0,"od":0,"items":[],"hasNone":true,"none":"Open The App To Load Tasks","mb":""}';
  const ws=tag?[{definition:{tag}}]:await self.widgets.matchAll({});
  for(const w of ws){try{await self.widgets.updateByTag(w.definition.tag,{template:tpl,data})}catch(e){}}}
self.addEventListener('widgetinstall',e=>e.waitUntil(wgUpdate(e.widget.definition.tag)));
self.addEventListener('widgetresume',e=>e.waitUntil(wgUpdate(e.widget.definition.tag)));
self.addEventListener('widgetclick',e=>{if(e.action==='open'||e.action==='add')e.waitUntil(self.clients.openWindow(e.action==='add'?'./index.html?a=add':'./index.html'))});
self.addEventListener('message',e=>{if(e.data==='wg')e.waitUntil(wgUpdate())});
self.addEventListener('periodicsync',e=>{if(e.tag==='today')e.waitUntil(wgUpdate())});
