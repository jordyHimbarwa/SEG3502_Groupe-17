# CAR-HMS — Front-end Angular

Application monopage du Club Cairn. Elle appelle l'API REST du back-end sous `/api` (même origine).

```bash
npm ci
npx ng serve          # http://localhost:4200, relaie /api vers http://localhost:8080 (proxy.conf.json)
npx ng build          # production : dist/frontend/browser (servi par nginx dans Docker)
```

- `src/app/core` : modèles de l'API, service d'API, session (`AuthService`), gardes et intercepteur.
- `src/app/pages` : une page par vue (accueil, détails, connexion, adhésion, inscriptions, profil, organisateur, administration).
- `src/app/map` : port de cartographie `MapProvider` et son adaptateur Leaflet / OpenStreetMap (fonctionnalité bonus).
- `src/styles.scss` : système visuel (couleurs, boutons en pilule, cartes, formulaires).
