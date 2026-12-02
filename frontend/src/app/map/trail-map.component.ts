import { Component, ElementRef, OnDestroy, afterNextRender, effect, inject, input, output, viewChild } from '@angular/core';
import { Coordinates } from '../core/models';
import { GATINEAU_PARK, MapProvider, MapView } from './map-provider';

/**
 * Carte d'un sentier : tracé, point de départ et point de rencontre.
 * En mode sélection, un clic choisit le point de rencontre (création d'une randonnée).
 */
@Component({
  selector: 'app-trail-map',
  template: `
    <div class="trail-map" #container role="application" [attr.aria-label]="ariaLabel()"></div>
    <ul class="map-legend">
      <li><span class="legend-line"></span> Tracé du sentier (CCN)</li>
      <li><span class="map-pin map-pin--start legend-pin">▶</span> Accès au sentier</li>
      <li><span class="map-pin map-pin--meeting legend-pin">★</span> Point de rencontre</li>
    </ul>
  `,
})
export class TrailMapComponent implements OnDestroy {
  readonly route = input<Coordinates[][]>([]);
  readonly start = input<Coordinates | null>(null);
  readonly meetingPoint = input<Coordinates | null>(null);
  readonly selectable = input(false);
  readonly pointSelected = output<Coordinates>();

  private readonly provider = inject(MapProvider);
  private readonly container = viewChild.required<ElementRef<HTMLElement>>('container');
  private view: MapView | null = null;
  private lastRoute: Coordinates[][] | null = null;

  constructor() {
    afterNextRender(() => {
      this.view = this.provider.create(this.container().nativeElement, this.start() ?? GATINEAU_PARK);
      this.view.onClick((point) => {
        if (this.selectable()) this.pointSelected.emit(point);
      });
      this.render();
    });
    effect(() => {
      // Lit les entrées pour se réabonner à leurs changements.
      this.route();
      this.start();
      this.meetingPoint();
      this.render();
    });
  }

  protected ariaLabel(): string {
    return this.selectable() ? 'Carte : cliquez pour choisir le point de rencontre' : 'Carte du sentier';
  }

  private render(): void {
    if (!this.view) return;
    const routeChanged = this.route() !== this.lastRoute;
    this.view.showRoute(this.route());
    this.view.setMarker('start', this.start(), 'Accès au sentier');
    this.view.setMarker('meeting', this.meetingPoint(), 'Point de rencontre');
    // On ne recadre pas à chaque clic de l'organisateur, seulement lorsque le sentier change.
    if (routeChanged) this.view.fit();
    this.lastRoute = this.route();
  }

  ngOnDestroy(): void {
    this.view?.destroy();
  }
}
