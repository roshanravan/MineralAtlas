const CACHE_NAME = 'mineralatlas-web-v1.8.2-p26';
const PRECACHE_URLS = [
  './',
  './index.html',
  './manifest.webmanifest',
  './css/app.css',
  './assets/icon.svg',
  './assets/icon-192.png',
  './assets/icon-512.png',
  './js/app.js',
  './js/tools-registry.js',
  './js/engines/weight-engine.js',
  './js/engines/science-engine.js',
  './js/engines/color-engine.js',
  './js/engines/formula-engine.js',
  './js/engines/pearl-engine.js',
  './js/engines/mohs-engine.js',
  './js/engines/precious-metals-data.js',
  './js/engines/precious-metals-engine.js',
  './js/engines/wave4-data.js',
  './js/engines/optics-lab-engine.js',
  './js/engines/diamond-grading-engine.js',
  './js/engines/opal-lab-engine.js',
  './js/engines/trade-disclosure-engine.js',
  './js/engines/colored-stone-clarity-engine.js',
  './js/engines/wave5-data.js',
  './js/engines/advanced-spectroscopy-engine.js',
  './js/engines/treatments-synthetics-engine.js',
  './js/engines/origins-phenomena-engine.js',
  './js/engines/trade-color-engine.js',
  './js/engines/birthstones-traditions-engine.js',
  './js/engines/wave6-data.js',
  './js/engines/jewelry-history-engine.js',
  './js/engines/jewelry-period-id-engine.js',
  './js/engines/jewelry-design-atlas-engine.js',
  './js/engines/wave7-data.js',
  './js/engines/fancy-diamond-engine.js',
  './js/engines/pearl-lab-engine.js',
  './js/engines/gemstone-encyclopedia-engine.js',
  './js/engines/reference-pack-engine.js',
  './js/engines/wave8-data.js',
  './js/engines/knowledge-map-engine.js',
  './js/engines/diamond-recut-engine.js',
  './js/engines/ring-size-engine.js',
  './js/engines/calibrated-engine.js',
  './js/engines/gem-property-atlas-engine.js',
  './js/engines/fancy-diamond-lab-engine.js',
  './js/engines/pearl-encyclopedia-engine.js',
  './js/engines/ri-lookup-engine.js',
  './js/engines/dictionary-engine.js',
  './js/engines/identify-gemology-engine.js',
  './js/engines/brokerage-contract-engine.js',
  './js/engines/multi-lab-comparator-engine.js',
  './js/engines/mineralogy-engine.js',
  './js/engines/cut-library-engine.js',
  './js/engines/trade-credit-engine.js',
  './js/engines/aml-kyc-engine.js',
  './js/engines/mineral-collection-engine.js',
  './js/tools/weight-estimator.js',
  './js/tools/science-tools.js',
  './js/tools/colorlab.js',
  './js/tools/molar-mass.js',
  './js/tools/pearl-calculators.js',
  './js/tools/mohs-reference.js',
  './js/tools/precious-metals-suite.js',
  './js/tools/optics-lab.js',
  './js/tools/diamond-grading.js',
  './js/tools/gem-labs-suite.js',
  './js/tools/advanced-spectroscopy.js',
  './js/tools/gemology-atlases.js',
  './js/tools/birthstones-suite.js',
  './js/tools/jewelry-history-suite.js',
  './js/tools/jewelry-design-suite.js',
  './js/tools/fancy-diamond-suite.js',
  './js/tools/pearl-lab-suite.js',
  './js/tools/gemstone-encyclopedia-suite.js',
  './js/tools/reference-pack-suite.js',
  './js/tools/knowledge-maps-suite.js',
  './js/tools/diamond-recut-planner.js',
  './js/tools/ring-size-converter.js',
  './js/tools/calibrated-size.js',
  './js/tools/gem-property-atlas.js',
  './js/tools/fancy-diamond-research.js',
  './js/tools/pearl-encyclopedia.js',
  './js/tools/ri-lookup.js',
  './js/tools/dictionary-suite.js',
  './js/tools/identify-gemology-suite.js',
  './js/tools/brokerage-contract.js',
  './js/tools/multi-lab-comparator.js',
  './js/tools/mineralogy-suite.js',
  './js/tools/cut-library.js',
  './js/tools/trade-credit.js',
  './js/tools/aml-kyc-companion.js',
  './js/tools/mineral-collection.js',
  './concierge/concierge-widget.css',
  './concierge/concierge-widget.js',
  './concierge/concierge-adapter.js',
  './concierge/concierge-rag.js',
];

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then(cache => cache.addAll(PRECACHE_URLS))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k !== CACHE_NAME).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', event => {
  if (event.request.method !== 'GET') return;
  const url = new URL(event.request.url);
  if (url.origin !== self.location.origin) return;

  event.respondWith(
    caches.match(event.request).then(cached => {
      if (cached) {
        // Stale-while-revalidate when online
        fetch(event.request).then(resp => {
          if (resp && resp.ok) {
            caches.open(CACHE_NAME).then(c => c.put(event.request, resp.clone()));
          }
        }).catch(() => {});
        return cached;
      }
      return fetch(event.request).then(resp => {
        if (resp && resp.ok) {
          const clone = resp.clone();
          caches.open(CACHE_NAME).then(c => c.put(event.request, clone));
        }
        return resp;
      }).catch(() => caches.match('./index.html'));
    })
  );
});
