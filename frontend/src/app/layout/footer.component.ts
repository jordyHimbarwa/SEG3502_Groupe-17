import { Component } from '@angular/core';
import { LogoComponent } from './logo.component';

@Component({
  selector: 'app-footer',
  imports: [LogoComponent],
  template: `
    <footer class="footer">
      <div class="container row">
        <app-logo />
        <p class="muted">
          CAR-HMS · Système de gestion des randonnées du Club Cairn · SEG 3502, groupe 17.<br />
          Données des sentiers : Commission de la capitale nationale (CCN). Cartes : © OpenStreetMap. Météo : Open-Meteo.
        </p>
      </div>
    </footer>
  `,
  styles: `
    .footer { border-top: 1px solid var(--border); background: var(--bg-deep); padding: 2rem 0; margin-top: 2rem; }
    .row { display: flex; flex-wrap: wrap; gap: 1.5rem; align-items: center; justify-content: space-between; }
    p { margin: 0; font-size: .8rem; max-width: 640px; }
  `,
})
export class FooterComponent {}
