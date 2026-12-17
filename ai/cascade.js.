
/*
 * Candy Master AI - Cascade simulator prototype
 * Board: 8x8 by default. Coordinates are zero-based internally.
 * This is a configurable prototype, not a verified clone of the game.
 */

export const COLORS = ["G", "Y", "O", "P", "R", "B"]; // green, yellow, orange, purple, red, blue

export function cloneBoard(board) {
  return board.map(row => row.slice());
}

export function findMatches(board, minRun = 3) {
  const rows = board.length, cols = board[0].length;
  const matched = new Set();

  // Horizontal runs
  for (let r = 0; r < rows; r++) {
    let c = 0;
    while (c < cols) {
      const color = board[r][c];
      if (!color) { c++; continue; }
      let end = c + 1;
      while (end < cols && board[r][end] === color) end++;
      if (end - c >= minRun) {
        for (let x = c; x < end; x++) matched.add(`${r},${x}`);
      }
      c = end;
    }
  }

  // Vertical runs
  for (let c = 0; c < cols; c++) {
    let r = 0;
    while (r < rows) {
      const color = board[r][c];
      if (!color) { r++; continue; }
      let end = r + 1;
      while (end < rows && board[end][c] === color) end++;
      if (end - r >= minRun) {
        for (let x = r; x < end; x++) matched.add(`${x},${c}`);
      }
      r = end;
    }
  }

  return [...matched].map(key => key.split(",").map(Number));
}

export function applyGravityAndRefill(board, randomColor) {
  const rows = board.length, cols = board[0].length;
  for (let c = 0; c < cols; c++) {
    const kept = [];
    for (let r = rows - 1; r >= 0; r--) {
      if (board[r][c] != null) kept.push(board[r][c]);
    }
    let i = 0;
    for (let r = rows - 1; r >= 0; r--) {
      board[r][c] = i < kept.length ? kept[i++] : randomColor();
    }
  }
}

export function resolveCascade(inputBoard, options = {}) {
  const {
    randomColor = () => COLORS[Math.floor(Math.random() * COLORS.length)],
    maxWaves = 20
  } = options;

  const board = cloneBoard(inputBoard);
  const waves = [];
  for (let wave = 1; wave <= maxWaves; wave++) {
    const cells = findMatches(board);
    if (!cells.length) break;

    const colors = {};
    for (const [r, c] of cells) {
      const color = board[r][c];
      colors[color] = (colors[color] || 0) + 1;
      board[r][c] = null;
    }
    waves.push({ wave, cells, removed: cells.length, colors });
    applyGravityAndRefill(board, randomColor);
  }

  return {
    board,
    waves,
    totalRemoved: waves.reduce((sum, w) => sum + w.removed, 0),
    stoppedByWaveLimit: waves.length === maxWaves && findMatches(board).length > 0
  };
}

export function legalSwaps(board) {
  const rows = board.length, cols = board[0].length;
  const swaps = [];
  for (let r = 0; r < rows; r++) {
    for (let c = 0; c < cols; c++) {
      if (c + 1 < cols) swaps.push({ from: [r, c], to: [r, c + 1] });
      if (r + 1 < rows) swaps.push({ from: [r, c], to: [r + 1, c] });
    }
  }
  return swaps;
}

export function swapBoard(board, move) {
  const out = cloneBoard(board);
  const [r1, c1] = move.from, [r2, c2] = move.to;
  [out[r1][c1], out[r2][c2]] = [out[r2][c2], out[r1][c1]];
  return out;
}

export function evaluateMoveMonteCarlo(board, move, options = {}) {
  const {
    trials = 100,
    randomColor = () => COLORS[Math.floor(Math.random() * COLORS.length)],
    // Only first two combo-wave values are empirically reported by user.
    // Later waves are deliberately left unknown, not silently extrapolated.
    damageByWave = [11, 13],
    unknownWaveDamage = 0
  } = options;

  const swapped = swapBoard(board, move);
  if (findMatches(swapped).length === 0) {
    return { move, legal: false, expectedDamage: 0, confidence: "high", reason: "No match after swap" };
  }

  let totalDamage = 0, totalWaves = 0, totalRemoved = 0, unknownWaves = 0;
  for (let i = 0; i < trials; i++) {
    const result = resolveCascade(swapped, { randomColor });
    totalWaves += result.waves.length;
    totalRemoved += result.totalRemoved;
    result.waves.forEach((wave, index) => {
      if (index < damageByWave.length) totalDamage += damageByWave[index];
      else { totalDamage += unknownWaveDamage; unknownWaves++; }
    });
  }

  const avgUnknown = unknownWaves / trials;
  return {
    move,
    legal: true,
    expectedDamage: totalDamage / trials,
    averageWaves: totalWaves / trials,
    averageRemoved: totalRemoved / trials,
    unknownExtraWavesPerTrial: avgUnknown,
    confidence: avgUnknown > 0 ? "low: damage for later combo waves is unknown" : "provisional",
    trials
  };
}

export function rankMoves(board, options = {}) {
  return legalSwaps(board)
    .map(move => evaluateMoveMonteCarlo(board, move, options))
    .filter(result => result.legal)
    .sort((a, b) => b.expectedDamage - a.expectedDamage);
}
