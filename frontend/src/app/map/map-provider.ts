import { Coordinates } from '../core/models';

/**
 * Port du service de cartographie (fonctionnalité bonus « Carte de randonnée »).
 * Les composants ne connaissent que cette abstraction ; remplacer le fournisseur de cartes
 * revient à écrire un autre adaptateur et à changer une ligne de app.config.ts.
 */
export type MarkerKind = 'start' | 'meeting';

export interface MapView {
  /** Affiche le tracé d'un sentier (suite de segments). */
  showRoute(route: Coordinates[][]): void;
  /** Place (ou retire, si null) un marqueur. */
  setMarker(kind: MarkerKind, point: Coordinates | null, label: string): void;
  /** Cadre la carte sur le tracé et les marqueurs. */
  fit(): void;
  /** Appelé lorsque l'utilisateur clique sur la carte. */
  onClick(handler: (point: Coordinates) => void): void;
  destroy(): void;
}

export abstract class MapProvider {
  abstract create(element: HTMLElement, center: Coordinates): MapView;
}

/** Centre du parc de la Gatineau, utilisé tant qu'aucun tracé n'est affiché. */
export const GATINEAU_PARK: Coordinates = { latitude: 45.55, longitude: -75.93 };
