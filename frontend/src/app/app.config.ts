import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors, withXsrfConfiguration } from '@angular/common/http';
import localeFrCa from '@angular/common/locales/fr-CA';
import {
  ApplicationConfig,
  LOCALE_ID,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { AuthService } from './core/auth.service';
import { sessionExpiryInterceptor } from './core/guards';
import { LeafletMapProvider } from './map/leaflet-map.provider';
import { MapProvider } from './map/map-provider';

registerLocaleData(localeFrCa);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding(), withInMemoryScrolling({ scrollPositionRestoration: 'top' })),
    // Jeton CSRF : cookie XSRF-TOKEN déposé par Spring Security, renvoyé dans l'en-tête X-XSRF-TOKEN.
    provideHttpClient(
      withXsrfConfiguration({ cookieName: 'XSRF-TOKEN', headerName: 'X-XSRF-TOKEN' }),
      withInterceptors([sessionExpiryInterceptor]),
    ),
    { provide: LOCALE_ID, useValue: 'fr-CA' },
    // Adaptateur de cartographie : changer de fournisseur de cartes ne modifie que cette ligne et l'adaptateur.
    { provide: MapProvider, useClass: LeafletMapProvider },
    provideAppInitializer(() => inject(AuthService).restore()),
  ],
};
