// Offline cache for Task Manager (app shell only; data stays in localStorage)
// Speed: cache-first (instant open, even on slow signal), refreshed quietly in the background.
const C='tm-shell-v9';
const FILES=['./','./index.html','./manifest.webmanifest','./icons/icon-192.png','./icons/icon-512.png',
  './fonts/saira-500.woff2','./fonts/saira-600.woff2','./fonts/saira-700.woff2','./fonts/saira-800.woff2','./fb.js'];
self.addEventListener('install',e=>{e.waitUntil(caches.open(C).then(c=>c.addAll(FILES)).catch(()=>{}).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!==C).map(x=>caches.delete(x)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{
  const req=e.request;if(req.method!=='GET')return;
  const u=new URL(req.url);
  if(u.origin!==location.origin)return;               // let the browser handle other sites
  if(u.searchParams.has('v'))return;                   // update check must always hit the network
  const fresh=fetch(req.url,{cache:'no-cache',credentials:'same-origin'}).then(r=>{if(r.ok){const cp=r.clone();caches.open(C).then(c=>c.put(req,cp))}return r});
  e.respondWith(caches.match(req,{ignoreSearch:true}).then(hit=>{
    if(hit){e.waitUntil(fresh.catch(()=>{}));return hit}
    return fresh.catch(()=>caches.match('./index.html'));
  }));
});
self.addEventListener('notificationclick',e=>{e.notification.close();e.waitUntil(self.clients.matchAll({type:'window'}).then(cs=>{if(cs.length)return cs[0].focus();return self.clients.openWindow('./')}))});
