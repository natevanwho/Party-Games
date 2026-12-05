// Zero-dependency ISO 18004 QR Code encoder (Byte mode, ECC Level M, Versions 1–8 up to 152 bytes)

const VERSION_SPECS_M = [
  null,
  { size: 21, align: [], groups: [[1, 16, 10]], versionBits: null },
  { size: 25, align: [6, 18], groups: [[1, 28, 16]], versionBits: null },
  { size: 29, align: [6, 22], groups: [[1, 44, 26]], versionBits: null },
  { size: 33, align: [6, 26], groups: [[2, 32, 18]], versionBits: null },
  { size: 37, align: [6, 30], groups: [[2, 43, 24]], versionBits: null },
  { size: 41, align: [6, 34], groups: [[4, 27, 16]], versionBits: null },
  { size: 45, align: [6, 22, 38], groups: [[4, 31, 18]], versionBits: 0x07c94 },
  { size: 49, align: [6, 24, 42], groups: [[2, 38, 22], [2, 39, 22]], versionBits: 0x085bc }
];

// Format info strings for ECC Level M (00) + mask 0..7 with BCH + XOR 0x5412
const FORMAT_INFO_M = [
  0x5412, 0x5125, 0x5e7c, 0x5b4b, 0x45f9, 0x40ce, 0x4f97, 0x4aa0
];

const GF_EXP = new Uint8Array(512);
const GF_LOG = new Uint8Array(256);
(() => {
  let x = 1;
  for (let i = 0; i < 255; i++) {
    GF_EXP[i] = x;
    GF_LOG[x] = i;
    x <<= 1;
    if (x & 0x100) x ^= 0x11d;
  }
  for (let i = 255; i < 512; i++) {
    GF_EXP[i] = GF_EXP[i - 255];
  }
})();

function gfMul(a, b) {
  if (a === 0 || b === 0) return 0;
  return GF_EXP[GF_LOG[a] + GF_LOG[b]];
}

function rsGeneratorPoly(degree) {
  let poly = [1];
  for (let i = 0; i < degree; i++) {
    const next = new Array(poly.length + 1).fill(0);
    const factor = GF_EXP[i];
    for (let j = 0; j < poly.length; j++) {
      next[j] ^= poly[j];
      next[j + 1] ^= gfMul(poly[j], factor);
    }
    poly = next;
  }
  return poly;
}

function rsComputeEcc(data, ecCount) {
  const gen = rsGeneratorPoly(ecCount);
  const res = new Uint8Array(ecCount);
  for (const byte of data) {
    const factor = byte ^ res[0];
    for (let i = 0; i < ecCount - 1; i++) {
      res[i] = res[i + 1];
    }
    res[ecCount - 1] = 0;
    for (let i = 0; i < ecCount; i++) {
      res[i] ^= gfMul(gen[i + 1], factor);
    }
  }
  return res;
}

function encodeDataCodewords(bytes, totalDataCodewords) {
  const bits = [];
  const pushBits = (val, count) => {
    for (let i = count - 1; i >= 0; i--) {
      bits.push((val >> i) & 1);
    }
  };
  // Byte mode indicator (0100), count (8 bits for V1-9)
  pushBits(0b0100, 4);
  pushBits(bytes.length, 8);
  for (const b of bytes) pushBits(b, 8);

  const capacityBits = totalDataCodewords * 8;
  const term = Math.min(4, capacityBits - bits.length);
  pushBits(0, term);
  while (bits.length % 8 !== 0) bits.push(0);

  const codewords = [];
  for (let i = 0; i < bits.length; i += 8) {
    let val = 0;
    for (let b = 0; b < 8; b++) val = (val << 1) | bits[i + b];
    codewords.push(val);
  }
  const padBytes = [0xec, 0x11];
  let padIdx = 0;
  while (codewords.length < totalDataCodewords) {
    codewords.push(padBytes[padIdx % 2]);
    padIdx++;
  }
  return Uint8Array.from(codewords);
}

function buildFinalBitStream(bytes, spec) {
  const totalData = spec.groups.reduce((sum, [cnt, dc]) => sum + cnt * dc, 0);
  const rawCodewords = encodeDataCodewords(bytes, totalData);
  const dataBlocks = [];
  const ecBlocks = [];
  let offset = 0;
  for (const [count, dc, ec] of spec.groups) {
    for (let i = 0; i < count; i++) {
      const slice = rawCodewords.slice(offset, offset + dc);
      offset += dc;
      dataBlocks.push(slice);
      ecBlocks.push(rsComputeEcc(slice, ec));
    }
  }

  const interleaved = [];
  const maxDc = Math.max(...dataBlocks.map((b) => b.length));
  for (let i = 0; i < maxDc; i++) {
    for (const block of dataBlocks) {
      if (i < block.length) interleaved.push(block[i]);
    }
  }
  const maxEc = Math.max(...ecBlocks.map((b) => b.length));
  for (let i = 0; i < maxEc; i++) {
    for (const block of ecBlocks) {
      if (i < block.length) interleaved.push(block[i]);
    }
  }

  const bits = [];
  for (const cw of interleaved) {
    for (let b = 7; b >= 0; b--) bits.push((cw >> b) & 1);
  }
  return bits;
}

function createEmptyMatrix(size) {
  return {
    size,
    modules: Array.from({ length: size }, () => new Uint8Array(size)),
    isFunc: Array.from({ length: size }, () => new Uint8Array(size))
  };
}

function setFunc(mat, r, c, dark) {
  mat.modules[r][c] = dark ? 1 : 0;
  mat.isFunc[r][c] = 1;
}

function drawFinder(mat, top, left) {
  const { size } = mat;
  for (let dr = -1; dr <= 7; dr++) {
    for (let dc = -1; dc <= 7; dc++) {
      const r = top + dr;
      const c = left + dc;
      if (r < 0 || c < 0 || r >= size || c >= size) continue;
      const dist = Math.max(Math.abs(dr - 3), Math.abs(dc - 3));
      const dark = dist !== 2 && dist !== 4;
      setFunc(mat, r, c, dark);
    }
  }
}

function drawAlignment(mat, centerR, centerC) {
  for (let dr = -2; dr <= 2; dr++) {
    for (let dc = -2; dc <= 2; dc++) {
      const dist = Math.max(Math.abs(dr), Math.abs(dc));
      setFunc(mat, centerR + dr, centerC + dc, dist !== 1);
    }
  }
}

function drawFunctionPatterns(mat, spec) {
  const { size } = mat;
  drawFinder(mat, 0, 0);
  drawFinder(mat, 0, size - 7);
  drawFinder(mat, size - 7, 0);

  for (let i = 8; i < size - 8; i++) {
    setFunc(mat, 6, i, i % 2 === 0);
    setFunc(mat, i, 6, i % 2 === 0);
  }

  // Dark module
  setFunc(mat, size - 8, 8, true);

  // Alignment patterns
  const pts = spec.align;
  for (const r of pts) {
    for (const c of pts) {
      if (mat.isFunc[r][c]) continue;
      drawAlignment(mat, r, c);
    }
  }

  // Reserve format info cells
  for (let i = 0; i <= 8; i++) {
    if (i !== 6) {
      if (!mat.isFunc[8][i]) mat.isFunc[8][i] = 1;
      if (!mat.isFunc[i][8]) mat.isFunc[i][8] = 1;
    }
  }
  for (let i = 0; i < 8; i++) {
    mat.isFunc[8][size - 1 - i] = 1;
    if (i < 7) mat.isFunc[size - 1 - i][8] = 1;
  }

  // Version info blocks (V7+)
  if (spec.versionBits !== null) {
    for (let i = 0; i < 18; i++) {
      const bit = Boolean((spec.versionBits >> i) & 1);
      const a = Math.floor(i / 3);
      const b = size - 11 + (i % 3);
      setFunc(mat, a, b, bit);
      setFunc(mat, b, a, bit);
    }
  }
}

function placeDataBits(mat, bits) {
  const { size } = mat;
  let bitIdx = 0;
  for (let right = size - 1; right >= 1; right -= 2) {
    if (right === 6) right = 5;
    for (let vert = 0; vert < size; vert++) {
      for (let j = 0; j < 2; j++) {
        const c = right - j;
        const upward = ((right + 1) & 2) === 0;
        const r = upward ? size - 1 - vert : vert;
        if (!mat.isFunc[r][c] && bitIdx < bits.length) {
          mat.modules[r][c] = bits[bitIdx];
          bitIdx++;
        }
      }
    }
  }
}

function applyMaskAndFormat(mat, maskIndex) {
  const { size } = mat;
  const clone = mat.modules.map((row) => Uint8Array.from(row));
  const maskFn = [
    (r, c) => (r + c) % 2 === 0,
    (r) => r % 2 === 0,
    (_, c) => c % 3 === 0,
    (r, c) => (r + c) % 3 === 0,
    (r, c) => (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0,
    (r, c) => ((r * c) % 2) + ((r * c) % 3) === 0,
    (r, c) => (((r * c) % 2) + ((r * c) % 3)) % 2 === 0,
    (r, c) => (((r + c) % 2) + ((r * c) % 3)) % 2 === 0
  ][maskIndex];

  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      if (!mat.isFunc[r][c] && maskFn(r, c)) {
        clone[r][c] ^= 1;
      }
    }
  }

  const fmt = FORMAT_INFO_M[maskIndex];
  for (let i = 0; i <= 5; i++) {
    const bit = (fmt >> i) & 1;
    clone[8][i] = bit;
    clone[size - 1 - i][8] = bit;
  }
  clone[8][7] = (fmt >> 6) & 1;
  clone[size - 7][8] = (fmt >> 6) & 1;
  clone[8][8] = (fmt >> 7) & 1;
  clone[8][size - 8] = (fmt >> 7) & 1;
  clone[7][8] = (fmt >> 8) & 1;
  clone[8][size - 7] = (fmt >> 8) & 1;
  for (let i = 9; i < 15; i++) {
    const bit = (fmt >> i) & 1;
    clone[14 - i][8] = bit;
    clone[8][size - 15 + i] = bit;
  }
  clone[size - 8][8] = 1;
  return clone;
}

function scoreMaskPenalty(grid) {
  const n = grid.length;
  let penalty = 0;
  // Rule 1: runs of 5+
  for (let r = 0; r < n; r++) {
    let runColor = grid[r][0];
    let runLen = 1;
    for (let c = 1; c < n; c++) {
      if (grid[r][c] === runColor) {
        runLen++;
      } else {
        if (runLen >= 5) penalty += runLen - 2;
        runColor = grid[r][c];
        runLen = 1;
      }
    }
    if (runLen >= 5) penalty += runLen - 2;
  }
  for (let c = 0; c < n; c++) {
    let runColor = grid[0][c];
    let runLen = 1;
    for (let r = 1; r < n; r++) {
      if (grid[r][c] === runColor) {
        runLen++;
      } else {
        if (runLen >= 5) penalty += runLen - 2;
        runColor = grid[r][c];
        runLen = 1;
      }
    }
    if (runLen >= 5) penalty += runLen - 2;
  }
  // Rule 2: 2x2 blocks
  for (let r = 0; r < n - 1; r++) {
    for (let c = 0; c < n - 1; c++) {
      const sum = grid[r][c] + grid[r][c + 1] + grid[r + 1][c] + grid[r + 1][c + 1];
      if (sum === 0 || sum === 4) penalty += 3;
    }
  }
  return penalty;
}

export function encodeQrMatrix(text) {
  const bytes = new TextEncoder().encode(String(text ?? ""));
  let chosenVersion = -1;
  for (let v = 1; v < VERSION_SPECS_M.length; v++) {
    const spec = VERSION_SPECS_M[v];
    const totalData = spec.groups.reduce((s, [cnt, dc]) => s + cnt * dc, 0);
    // 4 bits mode + 8 bits len = 12 bits -> 2 header bytes
    if (bytes.length + 2 <= totalData) {
      chosenVersion = v;
      break;
    }
  }
  if (chosenVersion === -1) {
    throw new Error("QR payload exceeds supported URL length.");
  }

  const spec = VERSION_SPECS_M[chosenVersion];
  const mat = createEmptyMatrix(spec.size);
  drawFunctionPatterns(mat, spec);
  const bits = buildFinalBitStream(bytes, spec);
  placeDataBits(mat, bits);

  let bestGrid = null;
  let bestPenalty = Infinity;
  for (let m = 0; m < 8; m++) {
    const candidate = applyMaskAndFormat(mat, m);
    const p = scoreMaskPenalty(candidate);
    if (p < bestPenalty) {
      bestPenalty = p;
      bestGrid = candidate;
    }
  }
  return bestGrid;
}

export function renderQrSvg(text, sizePx = 220) {
  const grid = encodeQrMatrix(text);
  const n = grid.length;
  const quiet = 3;
  const viewSize = n + quiet * 2;
  const rects = [];
  for (let r = 0; r < n; r++) {
    for (let c = 0; c < n; c++) {
      if (grid[r][c]) {
        rects.push(`<rect x="${c + quiet}" y="${r + quiet}" width="1" height="1"/>`);
      }
    }
  }
  return `
    <svg width="${sizePx}" height="${sizePx}" viewBox="0 0 ${viewSize} ${viewSize}" shape-rendering="crispEdges" role="img" aria-label="Scannable QR code to join room" style="background:#FFFFFF; border-radius:16px; display:block;">
      <rect width="${viewSize}" height="${viewSize}" fill="#FFFFFF"/>
      <g fill="#23212C">${rects.join("")}</g>
    </svg>
  `;
}
