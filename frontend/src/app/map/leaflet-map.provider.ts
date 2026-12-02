import { Injectable } from '@angular/core';
import * as L from 'leaflet';
import { Coordinates } from '../core/models';
import { MapProvider, MapView, MarkerKind } from './map-provider';

/** Fournisseur de tuiles : OpenStreetMap (gratuit, attribution obligatoire). */
const TILE_URL = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
const ATTRIBUTION = '&copy; contributeurs <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> · Sentiers : CCN';

/** Adaptateur Leaflet + OpenStreetMap du port {@link MapProvider}. Seul fichier qui dépend de Leaflet. */
@Injectable()
export class LeafletMapProvider extends MapProvider {
  create(element: HTMLElement, center: Coordinates): MapView {
    return new LeafletMapView(element, center);
  }
}

class LeafletMapView implements MapView {
  private readonly map: L.Map;
  private route: L.Polyline | null = null;
  private readonly markers = new Map<MarkerKind, L.Marker>();

  constructor(element: HTMLElement, center: Coordinates) {
    this.map = L.map(element, { scrollWheelZoom: false }).setView([center.latitude, center.longitude], 11);
    L.tileLayer(TILE_URL, { maxZoom: 18, attribution: ATTRIBUTION }).addTo(this.map);
    // Le conteneur peut changer de taille après le rendu initial.
    setTimeout(() => this.map.invalidateSize(), 0);
  }

  showRoute(route: Coordinates[][]): void {
    this.route?.remove();
    this.route = null;
    if (!route.length) return;
    const latLngs = route.map((segment) => segment.map((p) => L.latLng(p.latitude, p.longitude)));
    this.route = L.polyline(latLngs, { color: '#31d7a9', weight: 5, opacity: 0.9 }).addTo(this.map);
  }

  setMarker(kind: MarkerKind, point: Coordinates | null, label: string): void {
    this.markers.get(kind)?.remove();
    this.markers.delete(kind);
    if (!point) return;
    const icon = L.divIcon({
      className: `map-pin map-pin--${kind}`,
      html: `<span>${kind === 'meeting' ? '★' : '▶'}</span>`,
      iconSize: [30, 30],
      iconAnchor: [15, 15],
    });
    const marker = L.marker([point.latitude, point.longitude], { icon, title: label }).bindTooltip(label).addTo(this.map);
    this.markers.set(kind, marker);
  }

  fit(): void {
    const layers: L.Layer[] = [...this.markers.values()];
    if (this.route) layers.push(this.route);
    if (!layers.length) return;
    const bounds = L.featureGroup(layers).getBounds();
    if (bounds.isValid()) this.map.fitBounds(bounds, { padding: [30, 30], maxZoom: 15, animate: false });
  }

  onClick(handler: (point: Coordinates) => void): void {
    this.map.on('click', (event: L.LeafletMouseEvent) =>
      handler({ latitude: round(event.latlng.lat), longitude: round(event.latlng.lng) }),
    );
  }

  destroy(): void {
    this.map.off();
    this.map.remove();
  }
}

function round(value: number): number {
  return Math.round(value * 1e6) / 1e6;
}
