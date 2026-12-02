import { Component } from '@angular/core';

/** Logo du club : un cairn (pierres empilées) dans un carré en dégradé. */
@Component({
  selector: 'app-logo',
  template: `
    <span class="logo-mark" aria-hidden="true">
      <svg viewBox="0 0 32 32" width="22" height="22">
        <ellipse cx="16" cy="25" rx="10" ry="4" fill="#fff" />
        <ellipse cx="16" cy="17.5" rx="7.5" ry="3.6" fill="#fff" opacity=".92" />
        <ellipse cx="16" cy="11" rx="5" ry="3" fill="#fff" opacity=".85" />
        <ellipse cx="16" cy="5.5" rx="3" ry="2.2" fill="#31d7a9" />
      </svg>
    </span>
    <span class="logo-text">CAIRN<small>Club de randonnée</small></span>
  `,
  styles: `
    :host { display: inline-flex; align-items: center; gap: .6rem; }
    .logo-mark { width: 40px; height: 40px; border-radius: 11px; display: grid; place-items: center;
      background: linear-gradient(135deg, #ff4f8b, #8b3dff 60%, #3346e8); box-shadow: 0 6px 18px rgba(139,61,255,.4); }
    .logo-text { font-weight: 800; font-size: 1.15rem; letter-spacing: .08em; color: #fff; display: flex; flex-direction: column; line-height: 1; }
    .logo-text small { font-size: .58rem; letter-spacing: .14em; color: #31d7a9; text-transform: uppercase; margin-top: .25rem; font-weight: 700; }
  `,
})
export class LogoComponent {}
