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

export function badgeMafia(small = false) {
  return `
    <div class="game-badge mafia ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 30}" height="${small ? 22 : 30}" viewBox="0 0 24 24" fill="currentColor">
          <path d="M12,5 C9.2,5 7.7,6.2 7.1,9.5 L16.9,9.5 C16.3,6.2 14.8,5 12,5 Z" />
          <path d="M3,11.2 C3,10.5 3.6,10 4.4,10 L19.6,10 C20.4,10 21,10.5 21,11.2 C21,12.1 20.1,12.6 19.2,12.6 L4.8,12.6 C3.9,12.6 3,12.1 3,11.2 Z" />
          <path d="M5.5,14.5 C5.5,13.9 6.0,13.5 6.6,13.5 L10.2,13.5 C10.8,13.5 11.3,13.9 11.3,14.5 L11.3,16.2 C11.3,17.4 10.2,18.3 8.4,18.3 C6.6,18.3 5.5,17.4 5.5,16.2 Z M12.7,14.5 C12.7,13.9 13.2,13.5 13.8,13.5 L17.4,13.5 C18.0,13.5 18.5,13.9 18.5,14.5 L18.5,16.2 C18.5,17.4 17.4,18.3 15.6,18.3 C13.8,18.3 12.7,17.4 12.7,16.2 Z M11.3,14.8 L12.7,14.8 L12.7,15.8 L11.3,15.8 Z" />
        </svg>
      </div>
    </div>
  `;
}

export function badgeActYourAge(small = false) {
  return `
    <div class="game-badge act-your-age ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 30}" height="${small ? 22 : 30}" viewBox="0 0 24 24" fill="currentColor">
          <path d="M9,2.3C8.2,3.2 8,4.1 8,4.7C8,5.3 8.45,5.8 9,5.8C9.55,5.8 10,5.3 10,4.7C10,4.1 9.8,3.2 9,2.3ZM15,2.3C14.2,3.2 14,4.1 14,4.7C14,5.3 14.45,5.8 15,5.8C15.55,5.8 16,5.3 16,4.7C16,4.1 15.8,3.2 15,2.3Z" />
          <path d="M8.25,6.6H9.75V9.2H8.25V6.6ZM14.25,6.6H15.75V9.2H14.25V6.6ZM5.5,9.5C4.4,9.5 3.5,10.4 3.5,11.5V14.2C4.25,14.7 5.0,14.9 5.75,14.5C6.75,13.9 7.75,13.9 8.75,14.5C9.75,15.1 10.75,15.1 11.75,14.5C12.75,13.9 13.75,13.9 14.75,14.5C15.75,15.1 16.75,15.1 17.75,14.5C18.5,14.1 19.5,14.2 20.5,14.2V11.5C20.5,10.4 19.6,9.5 18.5,9.5H5.5ZM3.5,15.8V19.2C3.5,20.0 4.2,20.7 5.0,20.7H19.0C19.8,20.7 20.5,20.0 20.5,19.2V15.8C19.5,16.1 18.5,16.0 17.5,15.6C16.5,15.1 15.5,15.1 14.5,15.6C13.5,16.1 12.5,16.1 11.5,15.6C10.5,15.1 9.5,15.1 8.5,15.6C7.5,16.1 6.5,16.1 5.5,15.6C4.8,15.3 4.1,15.4 3.5,15.8Z" />
        </svg>
      </div>
    </div>
  `;
}

export function badgeWerewolf(small = false) {
  return `
    <div class="game-badge werewolf ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 30}" height="${small ? 22 : 30}" viewBox="0 0 24 24" fill="currentColor">
          <path d="M18.2,3.4 C15.2,3.1 12.6,5.2 12.1,8.1 C11.7,10.7 13.1,13.2 15.5,14.2 C16.9,14.8 18.5,14.7 19.8,14.0 C18.1,14.3 16.4,13.5 15.6,12.0 C14.8,10.4 15.1,8.5 16.3,7.3 C17.3,6.3 18.7,5.9 20.0,6.2 C19.5,4.8 18.9,3.7 18.2,3.4 Z" />
          <path d="M4.2,20.5 L6.2,13.2 L4.9,8.8 L8.4,11.0 L11.4,10.8 L13.8,7.9 L14.4,12.1 L16.9,14.0 L15.5,15.6 L13.4,15.3 L12.9,20.5 Z" />
        </svg>
      </div>
    </div>
  `;
}

export function badgeHerdMentality(small = false) {
  return `
    <div class="game-badge herd-mentality ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 30}" height="${small ? 22 : 30}" viewBox="0 0 24 24" fill="none">
          <path d="M7.5 6.8 C6 4.4 7.8 3 9.4 5.2 Z" fill="currentColor" opacity="0.88"/>
          <path d="M16.5 6.8 C18 4.4 16.2 3 14.6 5.2 Z" fill="currentColor" opacity="0.88"/>
          <ellipse cx="4.8" cy="10.2" rx="2.3" ry="1.4" transform="rotate(-18 4.8 10.2)" fill="currentColor"/>
          <ellipse cx="19.2" cy="10.2" rx="2.3" ry="1.4" transform="rotate(18 19.2 10.2)" fill="currentColor"/>
          <rect x="6" y="6.2" width="12" height="10.4" rx="4.8" fill="currentColor"/>
          <ellipse cx="12" cy="15.8" rx="6.2" ry="4.1" fill="#FDE4EC" stroke="currentColor" stroke-width="1.2"/>
          <circle cx="9.6" cy="10.6" r="1.2" fill="#2B1F27"/>
          <circle cx="14.4" cy="10.6" r="1.2" fill="#2B1F27"/>
          <circle cx="10.1" cy="15.7" r="0.95" fill="#9D2955"/>
          <circle cx="13.9" cy="15.7" r="0.95" fill="#9D2955"/>
        </svg>
      </div>
    </div>
  `;
}

export function badgeBlankSlate(small = false) {
  return `
    <div class="game-badge blank-slate ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <div class="bs-badge-glyph">
          <span>Aa</span>
          <span class="bs-badge-line"></span>
        </div>
      </div>
    </div>
  `;
}

export function badgeScorecard(small = false) {
  return `
    <div class="game-badge scorecard ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 28}" height="${small ? 22 : 28}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <rect x="3" y="4" width="18" height="16" rx="3"/>
          <path d="M3 10h18"/>
          <path d="M10 4v16"/>
          <path d="M6.2 14.5h1.2M13.5 14.5h4"/>
        </svg>
      </div>
    </div>
  `;
}

export function badgeGroupingTool(small = false) {
  return `
    <div class="game-badge grouping-tool ${small ? "sm" : ""}" aria-hidden="true">
      <div class="game-badge-back"></div>
      <div class="game-badge-front">
        <svg width="${small ? 22 : 28}" height="${small ? 22 : 28}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
          <polyline points="16 3 21 3 21 8"/>
          <line x1="4" y1="20" x2="21" y2="3"/>
          <polyline points="21 16 21 21 16 21"/>
          <line x1="15" y1="15" x2="21" y2="21"/>
          <line x1="4" y1="4" x2="9" y2="9"/>
        </svg>
      </div>
    </div>
  `;
}

export function sillyPinkCowSvg(isMooing = false, width = 64) {
  const height = Math.round((width * 58) / 64);
  return `
    <svg width="${width}" height="${height}" viewBox="0 0 64 58" fill="none" aria-hidden="true" class="silly-pink-cow-svg">
      <!-- Floppy Ears -->
      <ellipse cx="10" cy="21" rx="8" ry="4.5" transform="rotate(-22 10 21)" fill="#FF8AB3" stroke="#9D2955" stroke-width="1.8"/>
      <ellipse cx="54" cy="21" rx="8" ry="4.5" transform="rotate(22 54 21)" fill="#FF8AB3" stroke="#9D2955" stroke-width="1.8"/>
      <!-- Little Cream Horns -->
      <path d="M20 14 C16 6 22 4 24 12 Z" fill="#FFF1C9" stroke="#9D2955" stroke-width="1.6"/>
      <path d="M44 14 C48 6 42 4 40 12 Z" fill="#FFF1C9" stroke="#9D2955" stroke-width="1.6"/>
      <!-- Head -->
      <rect x="14" y="11" width="36" height="30" rx="14" fill="#FFACC8" stroke="#9D2955" stroke-width="2"/>
      <!-- Silly Cow Spot -->
      <path d="M36 12 C44 13 48 18 46 24 C42 26 37 22 36 12 Z" fill="#E64F86" opacity="0.6"/>
      <!-- Goofy Googly Eyes -->
      <circle cx="24" cy="23" r="5" fill="#FFFFFF" stroke="#9D2955" stroke-width="1.5"/>
      <circle cx="40" cy="23" r="5.5" fill="#FFFFFF" stroke="#9D2955" stroke-width="1.5"/>
      <circle cx="25.2" cy="23.5" r="2.2" fill="#231920"/>
      <circle cx="39.0" cy="22.0" r="2.4" fill="#231920"/>
      <circle cx="26" cy="22.5" r="0.8" fill="#FFFFFF"/>
      <circle cx="38.2" cy="21" r="0.8" fill="#FFFFFF"/>
      <!-- Big Snout -->
      <ellipse cx="32" cy="39" rx="17" ry="11.5" fill="#FFD1E1" stroke="#9D2955" stroke-width="2"/>
      <circle cx="26" cy="36.5" r="2.3" fill="#9D2955"/>
      <circle cx="38" cy="36.5" r="2.3" fill="#9D2955"/>
      ${
        isMooing
          ? `
        <!-- Open Mooing Mouth & Tongue -->
        <ellipse cx="32" cy="44.5" rx="6.2" ry="4.4" fill="#7A183B"/>
        <ellipse cx="32" cy="46.2" rx="4.1" ry="2.2" fill="#FF6E9C"/>
      `
          : `
        <!-- Cheeky Grin & Side Tongue -->
        <path d="M26 43 Q32 47 38 43" stroke="#9D2955" stroke-width="2" stroke-linecap="round" fill="none"/>
        <path d="M35 44 C36 48 40 48 39 43 Z" fill="#FF5E93" stroke="#9D2955" stroke-width="1.2"/>
      `
      }
      <!-- Cute Bell -->
      <circle cx="32" cy="53.5" r="3.4" fill="#F6C84C" stroke="#9D2955" stroke-width="1.4"/>
    </svg>
  `;
}

export function susSpySvg(variant = "investigate", size = 76) {
  const hatColor =
    variant === "caught" ? "#2E7D5B" : variant === "escaped" ? "#B3261E" : "#3F3D56";
  const coatColor =
    variant === "caught" ? "#459B74" : variant === "escaped" ? "#D6453D" : "#565378";
  const badgeText =
    variant === "caught" ? "BUSTED" : variant === "escaped" ? "SLIPPED" : "SUS?";
  return `
    <svg width="${size}" height="${size}" viewBox="0 0 72 72" fill="none" aria-hidden="true" class="sus-spy-svg">
      <!-- Trenchcoat Shoulders -->
      <path d="M16 64 C16 51 24 44 36 44 C48 44 56 51 56 64 Z" fill="${coatColor}" stroke="#231F32" stroke-width="2"/>
      <path d="M26 45 L36 58 L46 45" fill="#F9F4EA" stroke="#231F32" stroke-width="1.8" stroke-linejoin="round"/>
      <!-- Sneaky Head -->
      <circle cx="36" cy="31" r="13.5" fill="#FFE2C6" stroke="#231F32" stroke-width="2"/>
      <!-- Big Fedora -->
      <path d="M14 23 C22 25 50 25 58 23 C54 20 18 20 14 23 Z" fill="${hatColor}" stroke="#231F32" stroke-width="2"/>
      <path d="M23 22 L27 10 L36 12.5 L45 10 L49 22 Z" fill="${hatColor}" stroke="#231F32" stroke-width="2" stroke-linejoin="round"/>
      <rect x="24" y="18.5" width="24" height="3.2" fill="#F6C84C"/>
      <!-- Dark Spy Shades -->
      <rect x="24" y="25.5" width="10.5" height="6.2" rx="2.5" fill="#1F1B2E"/>
      <rect x="37.5" y="25.5" width="10.5" height="6.2" rx="2.5" fill="#1F1B2E"/>
      <path d="M34.5 28 H37.5" stroke="#1F1B2E" stroke-width="2"/>
      ${
        variant === "caught"
          ? `<path d="M30 38 Q36 34 42 38" stroke="#7A183B" stroke-width="2.2" stroke-linecap="round" fill="none"/>`
          : variant === "escaped"
          ? `<path d="M29 36 Q36 42 43 35" stroke="#231F32" stroke-width="2.2" stroke-linecap="round" fill="none"/>`
          : `<path d="M31 37.5 H42" stroke="#231F32" stroke-width="2.2" stroke-linecap="round"/>`
      }
      <!-- Magnifying Glass -->
      <circle cx="55" cy="49" r="8" fill="#E8F6FF" stroke="#231F32" stroke-width="2"/>
      <line x1="60.5" y1="54.8" x2="66.5" y2="61" stroke="#7C4D2B" stroke-width="3.2" stroke-linecap="round"/>
      <text x="55" y="51.2" text-anchor="middle" font-size="5" font-weight="800" fill="#231F32">${badgeText}</text>
    </svg>
  `;
}

export function ageBracketBadgeHtml(age) {
  const n = Number(age) || 30;
  let label = "Adult";
  let iconSvg = "";
  if (n <= 9) {
    label = "Little Kid (1–9)";
    iconSvg = `<svg width="26" height="26" viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="12" cy="9" r="5" fill="#FFACC8" stroke="#6B2040" stroke-width="1.6"/><path d="M9.5 14 L14.5 14 L13 21 L11 21 Z" fill="#F6C84C" stroke="#6B2040" stroke-width="1.5"/></svg>`;
  } else if (n <= 19) {
    label = "Teenager (10–19)";
    iconSvg = `<svg width="26" height="26" viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M5 14 V12 A7 7 0 0 1 19 12 V14" stroke="#3F51B5" stroke-width="2.2" stroke-linecap="round"/><rect x="3.5" y="13" width="3.5" height="6" rx="1.5" fill="#5C6BC0"/><rect x="17" y="13" width="3.5" height="6" rx="1.5" fill="#5C6BC0"/></svg>`;
  } else if (n <= 59) {
    label = "Adult (20–59)";
    iconSvg = `<svg width="26" height="26" viewBox="0 0 24 24" fill="none" aria-hidden="true"><path d="M5 9 H16 V15 A5 5 0 0 1 5 15 Z" fill="#FFF8EE" stroke="#5A4032" stroke-width="1.8"/><path d="M16 10.5 H18.5 A2 2 0 0 1 18.5 14.5 H16" stroke="#5A4032" stroke-width="1.8"/><path d="M8 5 C8 3.8 9.2 3.8 9.2 5 M12 5 C12 3.8 13.2 3.8 13.2 5" stroke="#8D6E63" stroke-width="1.4" stroke-linecap="round"/></svg>`;
  } else {
    label = "Senior (60–100)";
    iconSvg = `<svg width="26" height="26" viewBox="0 0 24 24" fill="none" aria-hidden="true"><circle cx="8" cy="13" r="4" fill="#FFFDF8" stroke="#4E4259" stroke-width="1.8"/><circle cx="16" cy="13" r="4" fill="#FFFDF8" stroke="#4E4259" stroke-width="1.8"/><path d="M12 13 H12.1 M4 11 L6 7 M20 11 L18 7" stroke="#4E4259" stroke-width="1.7" stroke-linecap="round"/></svg>`;
  }
  return `
    <span class="age-bracket-pill">
      ${iconSvg}
      <span>${label}</span>
    </span>
  `;
}

export function miniPinkCowSvg(size = 20) {
  return `
    <svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <ellipse cx="4.5" cy="9" rx="2.5" ry="1.5" transform="rotate(-20 4.5 9)" fill="#FF8AB3" stroke="#9D2955" stroke-width="1.3"/>
      <ellipse cx="19.5" cy="9" rx="2.5" ry="1.5" transform="rotate(20 19.5 9)" fill="#FF8AB3" stroke="#9D2955" stroke-width="1.3"/>
      <rect x="6" y="5.5" width="12" height="10" rx="4.5" fill="#FFACC8" stroke="#9D2955" stroke-width="1.4"/>
      <circle cx="9.6" cy="9.8" r="1.1" fill="#231920"/>
      <circle cx="14.4" cy="9.8" r="1.1" fill="#231920"/>
      <ellipse cx="12" cy="15.5" rx="6" ry="3.8" fill="#FFD1E1" stroke="#9D2955" stroke-width="1.4"/>
      <circle cx="10" cy="15.4" r="0.9" fill="#9D2955"/>
      <circle cx="14" cy="15.4" r="0.9" fill="#9D2955"/>
    </svg>
  `;
}

export function cowTokenSvg(size = 20) {
  return `
    <svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <circle cx="12" cy="12" r="10" fill="#FFFDF8" stroke="#5A4E46" stroke-width="1.6"/>
      <circle cx="8.5" cy="8.5" r="2.3" fill="#4B3E38"/>
      <circle cx="15.6" cy="13.8" r="2.7" fill="#4B3E38"/>
      <ellipse cx="12" cy="15.8" rx="4.2" ry="2.5" fill="#FFD2DF" stroke="#5A4E46" stroke-width="1.1"/>
      <circle cx="10.7" cy="15.7" r="0.65" fill="#5A4E46"/>
      <circle cx="13.3" cy="15.7" r="0.65" fill="#5A4E46"/>
    </svg>
  `;
}

export const svg = {
  back: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M19 12H5"/><path d="m12 19-7-7 7-7"/></svg>`,
  forward: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></svg>`,
  skipNext: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polygon points="5 4 15 12 5 20 5 4"/><line x1="19" y1="5" x2="19" y2="19"/></svg>`,
  help: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>`,
  play: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5.14v14l11-7-11-7z"/></svg>`,
  pause: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="5" width="4" height="14" rx="1"/><rect x="14" y="5" width="4" height="14" rx="1"/></svg>`,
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
  shareIos: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8"/><polyline points="16 6 12 2 8 6"/><line x1="12" y1="2" x2="12" y2="15"/></svg>`,
  moon: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>`,
  sun: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>`,
  shield: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>`,
  search: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/></svg>`,
  gavel: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m14 13-7.5 7.5c-.83.83-2.17.83-3 0 0 0 0 0 0 0a2.12 2.12 0 0 1 0-3L11 10"/><path d="m16 16 6-6"/><path d="m8 8 6-6"/><path d="m9 7 8 8"/><path d="m21 11-8-8"/></svg>`,
  backspace: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M21 4H8l-7 8 7 8h13a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2z"/><line x1="18" y1="9" x2="12" y2="15"/><line x1="12" y1="9" x2="18" y2="15"/></svg>`,
  cake: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-8a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8"/><path d="M4 16s.5-1 2-1 2.5 2 4 2 2.5-2 4-2 2.5 2 4 2 2-1 2-1"/><path d="M2 21h20"/><path d="M7 8v3"/><path d="M12 8v3"/><path d="M17 8v3"/><path d="M7 4h.01"/><path d="M12 4h.01"/><path d="M17 4h.01"/></svg>`,
  repeat: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m17 2 4 4-4 4"/><path d="M3 11v-1a4 4 0 0 1 4-4h14"/><path d="m7 22-4-4 4-4"/><path d="M21 13v1a4 4 0 0 1-4 4H3"/></svg>`,
  timer: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><line x1="10" x2="14" y1="2" y2="2"/><line x1="12" x2="15" y1="14" y2="11"/><circle cx="12" cy="14" r="8"/></svg>`,
  groups: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>`,
  sync: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 0 0-9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M3 12a9 9 0 0 0 9 9 9.75 9.75 0 0 0 6.74-2.74L21 16"/><path d="M16 16h5v5"/></svg>`,
  link: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"/></svg>`,
  trophy: `<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9H4.5a2.5 2.5 0 0 1 0-5H6"/><path d="M18 9h1.5a2.5 2.5 0 0 0 0-5H18"/><path d="M4 22h16"/><path d="M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22"/><path d="M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22"/><path d="M18 2H6v7a6 6 0 0 0 12 0V2Z"/></svg>`,
  edit: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"/></svg>`,
  expandMore: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6"/></svg>`,
  expandLess: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="m18 15-6-6-6 6"/></svg>`,
  lock: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="11" x="3" y="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>`,
  masks: `<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M8 14s1.5 2 4 2 4-2 4-2"/><line x1="9" y1="9" x2="9.01" y2="9"/><line x1="15" y1="9" x2="15.01" y2="9"/></svg>`,
  touch: `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 11V6a2 2 0 0 0-2-2v0a2 2 0 0 0-2 2v0"/><path d="M14 10V4a2 2 0 0 0-2-2v0a2 2 0 0 0-2 2v2"/><path d="M10 10.5V6a2 2 0 0 0-2-2v0a2 2 0 0 0-2 2v8"/><path d="M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15"/></svg>`,
  forum: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>`,
  howToVote: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m9 12 2 2 4-4"/><path d="M5 7c0-1.1.9-2 2-2h10a2 2 0 0 1 2 2v12H5V7Z"/><path d="M22 19H2"/></svg>`,
  book: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/></svg>`,
  style: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect width="12" height="16" x="8" y="4" rx="2"/><path d="M4 8v10a2 2 0 0 0 2 2h10"/></svg>`,
  voice: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z"/><path d="M19 10v2a7 7 0 0 1-14 0v-2"/><line x1="12" x2="12" y1="19" y2="22"/></svg>`,
  volumeUp: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M15.54 8.46a5 5 0 0 1 0 7.07"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14"/></svg>`,
  volumeOff: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><line x1="22" x2="16" y1="9" y2="15"/><line x1="16" x2="22" y1="9" y2="15"/></svg>`,
  vibrateOn: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="7" y="4" width="10" height="16" rx="2"/><path d="M4 8v8"/><path d="M2 10v4"/><path d="M20 8v8"/><path d="M22 10v4"/></svg>`,
  vibrateOff: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="7" y="4" width="10" height="16" rx="2"/><path d="M4 9v6"/><path d="M20 9v6"/><line x1="2" y1="2" x2="22" y2="22"/></svg>`,
  qrCode: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect width="5" height="5" x="3" y="3" rx="1"/><rect width="5" height="5" x="16" y="3" rx="1"/><rect width="5" height="5" x="3" y="16" rx="1"/><path d="M21 16h-3a2 2 0 0 0-2 2v3"/><path d="M21 21v.01"/><path d="M12 7v3a2 2 0 0 1-2 2H7"/><path d="M3 12h.01"/><path d="M12 3h.01"/><path d="M12 16v.01"/><path d="M16 12h1"/><path d="M21 12v.01"/><path d="M12 21v-1"/></svg>`,
  copy: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect width="14" height="14" x="8" y="8" rx="2" ry="2"/><path d="M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2"/></svg>`,
  dragHandle: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><circle cx="9" cy="6" r="1.6"/><circle cx="15" cy="6" r="1.6"/><circle cx="9" cy="12" r="1.6"/><circle cx="15" cy="12" r="1.6"/><circle cx="9" cy="18" r="1.6"/><circle cx="15" cy="18" r="1.6"/></svg>`,
  settings: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"/><circle cx="12" cy="12" r="3"/></svg>`,
  scoreboard: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="3"/><path d="M3 10h18"/><path d="M10 4v16"/></svg>`,
  minus: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M5 12h14"/></svg>`,
  tune: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><line x1="4" y1="21" x2="4" y2="14"/><line x1="4" y1="10" x2="4" y2="3"/><line x1="12" y1="21" x2="12" y2="12"/><line x1="12" y1="8" x2="12" y2="3"/><line x1="20" y1="21" x2="20" y2="16"/><line x1="20" y1="12" x2="20" y2="3"/><line x1="2" y1="14" x2="6" y2="14"/><line x1="10" y1="8" x2="14" y2="8"/><line x1="18" y1="16" x2="22" y2="16"/></svg>`
};
