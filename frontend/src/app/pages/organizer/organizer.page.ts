import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ManagedHikesComponent } from '../../shared/managed-hikes.component';

@Component({
  selector: 'app-organizer-page',
  imports: [RouterLink, ManagedHikesComponent],
  template: `
    <div class="container page">
      <div class="head">
        <div>
          <p class="eyebrow">Organisateur</p>
          <h1 class="page-title">Mes <span class="highlight">randonnées</span></h1>
        </div>
        <a class="btn btn-primary" routerLink="/organisateur/nouvelle">+ Créer une randonnée</a>
      </div>
      <app-managed-hikes />
    </div>
  `,
  styles: `.head { display: flex; justify-content: space-between; align-items: flex-end; gap: 1rem; flex-wrap: wrap; margin-bottom: 1.5rem; }`,
})
export class OrganizerPage {}
