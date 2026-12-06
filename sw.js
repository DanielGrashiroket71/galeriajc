// PRISMA Gallery v2.1 - scoped offline app shell
const CACHE='prisma-gallery-v2.1';
const ROOT=new URL('./',self.location.href);
const ASSETS=['index.html','manifest.json',...[72,96,128,144,152,192,384,512].map(n=>'icons/icon-'+n+'.png')].map(p=>new URL(p,ROOT).href);
self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(ASSETS)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith('prisma-gallery-')&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
  const url=new URL(e.request.url);
  if(e.request.method!=='GET'||url.origin!==ROOT.origin||!url.pathname.startsWith(ROOT.pathname))return;
  if(e.request.mode==='navigate'){
    e.respondWith(fetch(e.request).catch(()=>caches.match(new URL('index.html',ROOT).href)));
    return;
  }
  if(ASSETS.includes(url.href))e.respondWith(caches.match(e.request).then(r=>r||fetch(e.request)));
});
