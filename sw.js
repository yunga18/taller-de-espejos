/* Service worker de Taller de espejos: permite instalar la app y usarla sin internet.
   Cambia VERSION cuando publiques cambios grandes para limpiar la caché vieja. */
const VERSION = 'taller-v2';
const CORE = ['./', 'index.html', 'manifest.webmanifest', 'icons/icon.svg', 'icons/icon-192.png', 'icons/icon-512.png', 'icons/apple-touch-icon.png'];
const LATER = ['pdf.min.js', 'pdf.worker.min.js'];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(VERSION).then(c => c.addAll(CORE).then(() => c.addAll(LATER).catch(() => {}))).then(() => self.skipWaiting()));
});

self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== VERSION).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});

const guardar = (req, res) => { if (res && (res.ok || res.type === 'opaque')) { const copia = res.clone(); caches.open(VERSION).then(c => c.put(req, copia)); } return res; };

self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const u = new URL(req.url);
  // La página: primero la red (para recibir cambios), sin conexión la copia guardada.
  if (req.mode === 'navigate') {
    e.respondWith(fetch(req).then(res => guardar('index.html', res)).catch(() => caches.match('index.html')));
    return;
  }
  // Archivos propios y tipografías: copia guardada al instante y se actualiza por detrás.
  if (u.origin === location.origin || u.hostname === 'fonts.googleapis.com' || u.hostname === 'fonts.gstatic.com') {
    e.respondWith(caches.match(req).then(hit => {
      const red = fetch(req).then(res => guardar(req, res)).catch(() => hit);
      return hit || red;
    }));
  }
});
