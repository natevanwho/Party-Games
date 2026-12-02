// SVG Badges & Clean UI Icons for Party Games PWA

export function badgeImposter(small = false) {
  return `
    <div class="game-badge imposter ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 30}" height="${small ? 22 : 30}" viewBox="0 0 24 24" fill="currentColor">
          <path fill-rule="evenodd" d="M12,8.4 C9.6,6.4 4.6,6.2 2.0,9.0 C1.5,12.8 3.4,16.8 7.0,16.8 C9.4,16.8 11.0,14.6 12.0,13.6 C13.0,14.6 14.6,16.8 17.0,16.8 C20.6,16.8 22.5,12.8 22.0,9.0 C19.4,6.2 14.4,6.4 12,8.4 Z M4.6,11.6 C5.6,9.8 8.8,9.8 9.8,11.6 C8.8,13.3 5.6,13.3 4.6,11.6 Z M14.2,11.6 C15.2,9.8 18.4,9.8 19.4,11.6 C18.4,13.3 15.2,13.3 14.2,11.6 Z" />
        </svg>
      </div>
    </div>
  `;
}

export function badgeJustOne(small = false) {
  return `
    <div class="game-badge just-one ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">1</div>
    </div>
  `;
}

export function badgeEmpire(small = false) {
  return `
    <div class="game-badge empire ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 30}" height="${small ? 22 : 30}" viewBox="0 0 24 24" fill="currentColor">
          <path d="M3.5,17.5 L2.2,7.8 C2.0,6.8 3.2,6.2 4.0,6.9 L8.2,10.8 L11.1,5.2 C11.5,4.4 12.5,4.4 12.9,5.2 L15.8,10.8 L20.0,6.9 C20.8,6.2 22.0,6.8 21.8,7.8 L20.5,17.5 C20.4,18.4 19.6,19.0 18.7,19.0 L5.3,19.0 C4.4,19.0 3.6,18.4 3.5,17.5 Z M5.0,20.2 L19.0,20.2 C19.5,20.2 19.9,20.6 19.9,21.1 C19.9,21.6 19.5,22.0 19.0,22.0 L5.0,22.0 C4.5,22.0 4.1,21.6 4.1,21.1 C4.1,20.6 4.5,20.2 5.0,20.2 Z" />
        </svg>
      </div>
    </div>
  `;
}

export const svg = {
  back: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M19 12H5"/><path d="m12 19-7-7 7-7"/></svg>`,
  forward: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></svg>`,
  help: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>`,
  play: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5.14v14l11-7-11-7z"/></svg>`,
  add: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>`,
  close: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12"/></svg>`,
  check: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>`,
  checkCircle: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2a10 10 0 1 0 10 10A10 10 0 0 0 12 2zm-1.2 14.2-4-4 1.4-1.4 2.6 2.6 5.6-5.6 1.4 1.4z"/></svg>`,
  circle: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9.5"/></svg>`,
  shuffle: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="16 3 21 3 21 8"/><line x1="4" y1="20" x2="21" y2="3"/><polyline points="21 16 21 21 16 21"/><line x1="15" y1="15" x2="21" y2="21"/><line x1="4" y1="4" x2="9" y2="9"/></svg>`,
  refresh: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 1 1-9-9c2.52 0 4.93 1 6.74 2.74L21 8"/><path d="M21 3v5h-5"/></svg>`,
  eye: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/></svg>`,
  eyeOff: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9.88 9.88a3 3 0 1 0 4.24 4.24"/><path d="M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 10 7a13.16 13.16 0 0 1-1.67 2.68"/><path d="M6.61 6.61A13.526 13.526 0 0 0 2 12s3 7 10 7a9.74 9.74 0 0 0 5.39-1.61"/><line x1="2" y1="2" x2="22" y2="22"/></svg>`,
  sparkle: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2l2.1 6.4L20.5 10.5l-6.4 2.1L12 19l-2.1-6.4L3.5 10.5l6.4-2.1L12 2zm7 13l1 3 3 1-3 1-1 3-1-3-3-1 3-1 1-3z"/></svg>`,
  gamepad: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><line x1="6" y1="12" x2="10" y2="12"/><line x1="8" y1="10" x2="8" y2="14"/><line x1="15" y1="13" x2="15.01" y2="13"/><line x1="18" y1="11" x2="18.01" y2="11"/><rect x="2" y="6" width="20" height="12" rx="5"/></svg>`,
  packs: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16z"/></svg>`,
  up: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="m18 15-6-6-6 6"/></svg>`,
  down: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6"/></svg>`,
  trash: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18"/><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"/><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"/></svg>`,
  shareIos: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8"/><polyline points="16 6 12 2 8 6"/><line x1="12" y1="2" x2="12" y2="15"/></svg>`
};
