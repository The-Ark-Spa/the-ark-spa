'use strict';
const CACHE_NAME = 'ark-personal-admin-shell-v1';
const SHELL = [
  './personal-admin-app.html',
  './ark-admin-app.webmanifest',
  './ark-admin-app-icon.svg'
];
self.addEventListener('install', event => {
  event.waitUntil(caches.open(CACHE_NAME).then(cache => cache.addAll(SHELL)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(key => key.startsWith('ark-personal-admin-') && key !== CACHE_NAME).map(key => caches.delete(key)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', event => {
  const request = event.request;
  const url = new URL(request.url);
  if (request.method !== 'GET' || url.origin !== self.location.origin) return;
  // Never cache Admin pages, API responses, login/session data, or live website content.
  if (url.pathname.includes('/api/') || /admin\.worker\.html|index\.worker\.html|appointment\.worker\.html/.test(url.pathname)) return;
  if (url.pathname.endsWith('/personal-admin-app.html') || url.pathname.endsWith('/ark-admin-app.webmanifest') || url.pathname.endsWith('/ark-admin-app-icon.svg')) {
    event.respondWith(fetch(request).then(response => {
      if (response.ok) { const copy = response.clone(); caches.open(CACHE_NAME).then(cache => cache.put(request, copy)); }
      return response;
    }).catch(() => caches.match(request).then(cached => cached || Response.error())));
  }
});