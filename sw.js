/* Trabajador de servicio: deja el módulo abriendo sin señal.
   Suba VERSION cada vez que publique un index.html nuevo. */
var VERSION = 'visitas-malezas-beta-0.14.5';
var CASCARON = ['./', 'index.html', 'config.js', 'manifest.webmanifest', 'icono.svg', 'icono-192.png', 'icono-512.png',
  'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css', 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js',
  'https://unpkg.com/leaflet-rotate@0.2.8/dist/leaflet-rotate-src.js'];
var TILES = 'tiles-satelite', MAX_TILES = 2500;

self.addEventListener('install', function (e) {
  e.waitUntil(caches.open(VERSION).then(function (c) {
    return Promise.all(CASCARON.map(function (u) { return c.add(u).catch(function () {}); }));
  }));
});
self.addEventListener('message', function (e) { if (e.data === 'ENTRAR_YA') self.skipWaiting(); });
self.addEventListener('activate', function (e) {
  e.waitUntil(caches.keys().then(function (ks) {
    return Promise.all(ks.filter(function (k) { return k !== VERSION && k !== TILES; }).map(function (k) { return caches.delete(k); }));
  }).then(function () { return self.clients.claim(); }));
});

self.addEventListener('fetch', function (e) {
  var r = e.request;
  if (r.method !== 'GET') return;                         // las llamadas al servidor no se tocan
  var u = new URL(r.url);
  if (/script\.google(usercontent)?\.com$/.test(u.hostname)) return;
  /* imagen satelital: de la caché primero, guardando lo que se vea con señal */
  if (/arcgisonline\.com/.test(u.hostname)) {
    e.respondWith(caches.open(TILES).then(function (c) {
      return c.match(r).then(function (m) {
        return m || fetch(r).then(function (resp) {
          if (resp.ok || resp.type === 'opaque') { c.put(r, resp.clone()); recortar(c); }
          return resp;
        }).catch(function () { return new Response('', { status: 504 }); });
      });
    }));
    return;
  }
  /* la página y config.js: red primero (para tomar lo nuevo), caché sin señal */
  if (r.mode === 'navigate' || /config\.js$/.test(u.pathname)) {
    e.respondWith(fetch(r).then(function (resp) {
      var copia = resp.clone(), clave = r.mode === 'navigate' ? 'index.html' : r;
      if (resp.ok) caches.open(VERSION).then(function (c) { c.put(clave, copia); });
      return resp;
    }).catch(function () { return caches.match(r.mode === 'navigate' ? 'index.html' : r); }));
    return;
  }
  e.respondWith(caches.match(r).then(function (m) {
    return m || fetch(r).then(function (resp) {
      if (resp.ok && u.origin === location.origin) { var cp = resp.clone(); caches.open(VERSION).then(function (c) { c.put(r, cp); }); }
      return resp;
    });
  }));
});

var recortando = false;
function recortar(c) {
  if (recortando) return; recortando = true;
  c.keys().then(function (ks) {
    var sobran = ks.length - MAX_TILES;
    return Promise.all(ks.slice(0, Math.max(0, sobran)).map(function (k) { return c.delete(k); }));
  }).then(function () { recortando = false; }, function () { recortando = false; });
}
