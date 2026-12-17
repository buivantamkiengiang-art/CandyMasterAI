/* Candy Master AI - Move Overlay */
(function (global) {
  'use strict';

  function drawMoveOverlay(canvas, boardRect, move) {
    if (!canvas || !boardRect || !move) return;

    const dpr = Math.max(1, global.devicePixelRatio || 1);
    const rect = canvas.getBoundingClientRect();
    canvas.width = Math.round(rect.width * dpr);
    canvas.height = Math.round(rect.height * dpr);

    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, rect.width, rect.height);

    const cw = boardRect.width / 8;
    const ch = boardRect.height / 8;

    function center(p) {
      return {
        x: boardRect.x + (p.col + 0.5) * cw,
        y: boardRect.y + (p.row + 0.5) * ch
      };
    }

    const from = center(move.from);
    const to = center(move.to);
    const r = Math.min(cw, ch) * 0.38;

    function ring(p, color) {
      ctx.beginPath();
      ctx.arc(p.x, p.y, r, 0, Math.PI * 2);
      ctx.fillStyle = color + '30';
      ctx.fill();
      ctx.lineWidth = 4;
      ctx.strokeStyle = color;
      ctx.stroke();
    }

    ring(from, '#39e879');
    ring(to, '#35c8ff');

    const angle = Math.atan2(to.y - from.y, to.x - from.x);
    const sx = from.x + Math.cos(angle) * r;
    const sy = from.y + Math.sin(angle) * r;
    const ex = to.x - Math.cos(angle) * r;
    const ey = to.y - Math.sin(angle) * r;

    ctx.strokeStyle = '#ffffff';
    ctx.lineWidth = 4;
    ctx.beginPath();
    ctx.moveTo(sx, sy);
    ctx.lineTo(ex, ey);
    ctx.stroke();

    ctx.fillStyle = '#ffffff';
    ctx.beginPath();
    ctx.arc(ex, ey, 5, 0, Math.PI * 2);
    ctx.fill();
  }

  function drawHammerTarget(canvas, boardRect, target) {
    if (!canvas || !boardRect || !target) return;

    const dpr = Math.max(1, global.devicePixelRatio || 1);
    const rect = canvas.getBoundingClientRect();
    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

    const cw = boardRect.width / 8;
    const ch = boardRect.height / 8;
    const x = boardRect.x + (target.col + 0.5) * cw;
    const y = boardRect.y + (target.row + 0.5) * ch;

    ctx.beginPath();
    ctx.arc(x, y, Math.min(cw, ch) * 0.4, 0, Math.PI * 2);
    ctx.strokeStyle = '#ff4055';
    ctx.lineWidth = 5;
    ctx.stroke();

    ctx.fillStyle = '#ff4055';
    ctx.font = 'bold 14px sans-serif';
    ctx.fillText('BÚA', x - 12, y - ch * 0.4 - 5);
  }

  global.CandyMoveOverlay = {
    drawMoveOverlay,
    drawHammerTarget
  };
})(window);
