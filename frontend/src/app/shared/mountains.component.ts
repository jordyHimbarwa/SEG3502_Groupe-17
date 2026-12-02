import { Component } from '@angular/core';

/** Illustration de fond du héros : ciel de nuit et chaînes de montagnes du parc. */
@Component({
  selector: 'app-mountains',
  template: `
    <svg viewBox="0 0 1440 640" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
      <defs>
        <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#090b2e" />
          <stop offset=".55" stop-color="#1b1765" />
          <stop offset="1" stop-color="#3a1f86" />
        </linearGradient>
        <linearGradient id="far" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#3b2f9c" />
          <stop offset="1" stop-color="#241e6e" />
        </linearGradient>
        <linearGradient id="mid" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#22206d" />
          <stop offset="1" stop-color="#15144d" />
        </linearGradient>
        <radialGradient id="moon" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="#fff6e0" />
          <stop offset=".6" stop-color="#ffd9a8" stop-opacity=".6" />
          <stop offset="1" stop-color="#ff8fb4" stop-opacity="0" />
        </radialGradient>
      </defs>
      <rect width="1440" height="640" fill="url(#sky)" />
      <circle cx="1120" cy="150" r="110" fill="url(#moon)" opacity=".55" />
      <circle cx="1120" cy="150" r="38" fill="#fff4df" opacity=".9" />
      <g fill="#fff" opacity=".7">
        <circle cx="120" cy="80" r="1.6" /><circle cx="260" cy="150" r="1.2" /><circle cx="420" cy="60" r="1.4" />
        <circle cx="560" cy="130" r="1" /><circle cx="700" cy="70" r="1.6" /><circle cx="860" cy="40" r="1.2" />
        <circle cx="960" cy="200" r="1" /><circle cx="1300" cy="90" r="1.4" /><circle cx="1380" cy="210" r="1.1" />
        <circle cx="340" cy="240" r="1" /><circle cx="640" cy="220" r="1.2" /><circle cx="60" cy="230" r="1" />
      </g>
      <path fill="url(#far)" d="M0 420 L160 300 L260 360 L420 230 L560 350 L700 270 L860 380 L1010 250 L1160 340 L1300 270 L1440 330 L1440 640 L0 640Z" />
      <path fill="url(#mid)" d="M0 500 L140 400 L300 470 L470 360 L620 470 L780 390 L940 480 L1100 380 L1260 470 L1440 410 L1440 640 L0 640Z" />
      <path fill="#0b0d33" d="M0 560 L120 520 L260 560 L420 500 L600 560 L760 520 L920 570 L1080 515 L1240 560 L1440 520 L1440 640 L0 640Z" />
      <g fill="#0b0d33">
        <path d="M90 540 l18 -60 l18 60z" /><path d="M120 545 l14 -45 l14 45z" />
        <path d="M1280 545 l20 -70 l20 70z" /><path d="M1316 548 l15 -50 l15 50z" />
        <path d="M680 548 l16 -52 l16 52z" />
      </g>
    </svg>
  `,
  styles: `:host { position: absolute; inset: 0; z-index: 0; } svg { width: 100%; height: 100%; display: block; }`,
})
export class MountainsComponent {}
