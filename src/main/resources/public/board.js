import { cellKey, hexDist, identifyRayIndex } from './geometry.js';

function hexToRgb(hex) {
    const clean = hex.replace('#', '');
    const num = parseInt(clean, 16);
    return {
        r: (num >> 16) & 255,
        g: (num >> 8) & 255,
        b: num & 255,
    };
}

function rgba(hex, alpha) {
    const { r, g, b } = hexToRgb(hex);
    return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function mixHex(a, b, t) {
    const c1 = hexToRgb(a);
    const c2 = hexToRgb(b);
    const r = Math.round(c1.r + (c2.r - c1.r) * t);
    const g = Math.round(c1.g + (c2.g - c1.g) * t);
    const bl = Math.round(c1.b + (c2.b - c1.b) * t);
    return `rgb(${r}, ${g}, ${bl})`;
}

function easeOutCubic(t) {
    return 1 - Math.pow(1 - t, 3);
}

function clamp(v, min, max) {
    return Math.max(min, Math.min(max, v));
}

export class BoardRenderer {
    constructor(canvas, callbacks) {
        this.canvas = canvas;
        this.ctx = canvas.getContext('2d');
        this.callbacks = callbacks;

        this.mode = 'setup';
        this.geometry = null;
        this.width = 1;
        this.height = 1;
        this.step = 24;
        this.originX = 0;
        this.originY = 0;

        this.setupState = null;
        this.gameState = null;
        this.glowIntensity = 1.0;
        this.glowSpeed = 1.0;

        this.hoveredCellKey = null;
        this.hoveredRayIndex = -1;
        this.animation = null;
        this.lastMove = null;
        this.rafId = null;

        this.bindEvents();
        this.handleResize();
        this.startLoop();
    }

    bindEvents() {
        this.onResizeBound = () => this.handleResize();
        window.addEventListener('resize', this.onResizeBound);

        if (window.ResizeObserver) {
            this.resizeObserver = new ResizeObserver(() => this.handleResize());
            if (this.canvas.parentElement) {
                this.resizeObserver.observe(this.canvas.parentElement);
            }
        }

        this.canvas.addEventListener('pointermove', (e) => this.handlePointerMove(e));
        this.canvas.addEventListener('pointerleave', () => {
            this.hoveredCellKey = null;
            this.hoveredRayIndex = -1;
            this.canvas.style.cursor = 'default';
        });
        this.canvas.addEventListener('click', (e) => this.handleClick(e));
    }

    handleResize() {
        const parent = this.canvas.parentElement;
        if (!parent) return;
        const rect = parent.getBoundingClientRect();
        const width = Math.max(200, Math.floor(rect.width - 32));
        const height = Math.max(200, Math.floor(rect.height - 32));
        const dpr = Math.min(window.devicePixelRatio || 1, 2);

        this.width = width;
        this.height = height;
        this.canvas.width = Math.floor(width * dpr);
        this.canvas.height = Math.floor(height * dpr);
        this.canvas.style.width = `${width}px`;
        this.canvas.style.height = `${height}px`;
        this.ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

        this.updateTransform();
    }

    updateTransform() {
        if (!this.geometry) return;
        const { minU, maxU, minV, maxV } = this.geometry.bounds;
        const spanU = maxU - minU;
        const spanV = maxV - minV;
        const pad = 48;
        const availW = Math.max(120, this.width - pad * 2);
        const availH = Math.max(120, this.height - pad * 2);
        this.step = Math.min(availW / spanU, availH / spanV);
        const centerU = (minU + maxU) / 2;
        const centerV = (minV + maxV) / 2;
        this.originX = this.width / 2 - centerU * this.step;
        this.originY = this.height / 2 - centerV * this.step;
    }

    unitToScreen(u, v) {
        return {
            x: this.originX + u * this.step,
            y: this.originY + v * this.step,
        };
    }

    cellToScreen(cell) {
        const mapped = this.geometry.cellMap.get(cellKey(cell));
        if (mapped) {
            return this.unitToScreen(mapped.u, mapped.v);
        }
        return this.unitToScreen(cell.x + cell.y * 0.5, -cell.y * (Math.sqrt(3) / 2));
    }

    setSetupState(geometry, setupState) {
        this.mode = 'setup';
        this.geometry = geometry;
        this.setupState = setupState;
        this.animation = null;
        this.lastMove = null;
        this.hoveredCellKey = null;
        this.updateTransform();
    }

    setGameState(geometry, gameState, moveDiff = null) {
        const radiusChanged = !this.geometry || this.geometry.radius !== geometry.radius;
        const modeChanged = this.mode !== 'game';
        this.mode = 'game';
        this.geometry = geometry;
        this.gameState = gameState;
        this.updateTransform();

        if (moveDiff) {
            this.lastMove = {
                from: moveDiff.from,
                to: moveDiff.to,
                color: gameState.colors[moveDiff.player] || '#38bdf8',
                player: moveDiff.player,
            };
            this.animation = {
                fromKey: cellKey(moveDiff.from),
                toKey: cellKey(moveDiff.to),
                fromCell: moveDiff.from,
                toCell: moveDiff.to,
                color: gameState.colors[moveDiff.player] || '#38bdf8',
                start: performance.now(),
                duration: moveDiff.duration || 360,
            };
        } else if (radiusChanged || modeChanged) {
            this.animation = null;
        }
    }

    setGlowSettings({ intensity, speed }) {
        if (typeof intensity === 'number') this.glowIntensity = clamp(intensity, 0.2, 2.0);
        if (typeof speed === 'number') this.glowSpeed = clamp(speed, 0.3, 3.0);
    }

    setLastMove(lastMove) {
        this.lastMove = lastMove;
    }

    getPointerPosition(event) {
        const rect = this.canvas.getBoundingClientRect();
        return {
            x: event.clientX - rect.left,
            y: event.clientY - rect.top,
        };
    }

    pickCell(x, y) {
        if (!this.geometry) return null;
        const maxDist = Math.max(14, this.step * 0.52);
        let best = null;
        let bestDistSq = maxDist * maxDist;

        for (const cell of this.geometry.cells) {
            const p = this.unitToScreen(cell.u, cell.v);
            const dx = x - p.x;
            const dy = y - p.y;
            const dSq = dx * dx + dy * dy;
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                best = cell;
            }
        }
        return best;
    }

    pickRay(x, y) {
        if (!this.geometry) return -1;
        const hit = this.pickCell(x, y);
        if (hit) {
            const ray = this.geometry.rayOfCell.get(hit.key);
            if (ray !== undefined) return ray;
        }

        const fallbackRadius = this.step * (this.geometry.radius * 0.95);
        let bestRay = -1;
        let bestDistSq = fallbackRadius * fallbackRadius;
        for (const meta of this.geometry.rayMeta) {
            const c = this.unitToScreen(meta.centerUnit.u, meta.centerUnit.v);
            const dx = x - c.x;
            const dy = y - c.y;
            const dSq = dx * dx + dy * dy;
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                bestRay = meta.index;
            }
        }
        return bestRay;
    }

    handlePointerMove(event) {
        if (!this.geometry) return;
        const { x, y } = this.getPointerPosition(event);

        if (this.mode === 'setup') {
            this.hoveredRayIndex = this.pickRay(x, y);
            this.hoveredCellKey = null;
            this.canvas.style.cursor = this.hoveredRayIndex >= 0 ? 'pointer' : 'default';
            return;
        }

        const hit = this.pickCell(x, y);
        this.hoveredCellKey = hit ? hit.key : null;
        this.hoveredRayIndex = -1;

        let interactive = false;
        if (hit && this.gameState && this.gameState.canInteract) {
            if (this.gameState.selectableKeys.has(hit.key) || this.gameState.selectedTargets.has(hit.key)) {
                interactive = true;
            }
        }
        this.canvas.style.cursor = interactive ? 'pointer' : 'default';
    }

    handleClick(event) {
        if (!this.geometry) return;
        const { x, y } = this.getPointerPosition(event);

        if (this.mode === 'setup') {
            const ray = this.pickRay(x, y);
            if (ray >= 0 && this.callbacks.onRayClick) {
                this.callbacks.onRayClick(ray);
            }
            return;
        }

        const hit = this.pickCell(x, y);
        if (this.callbacks.onCellClick) {
            this.callbacks.onCellClick(hit);
        }
    }

    startLoop() {
        const tick = (now) => {
            this.render(now);
            this.rafId = requestAnimationFrame(tick);
        };
        this.rafId = requestAnimationFrame(tick);
    }

    render(now) {
        const ctx = this.ctx;
        ctx.clearRect(0, 0, this.width, this.height);
        if (!this.geometry) return;

        let accentColor = '#38bdf8';
        if (this.mode === 'game' && this.gameState) {
            const snap = this.gameState.snapshot;
            const focusPlayer = snap.winner || snap.currentPlayer;
            accentColor = this.gameState.colors[focusPlayer] || '#38bdf8';
        } else if (this.mode === 'setup' && this.setupState) {
            const active = this.setupState.players.find((p) => p.id === this.setupState.activePlayerId);
            if (active) accentColor = active.color;
        }

        this.drawStarBase(ctx, accentColor);

        if (this.mode === 'setup') {
            this.renderSetup(ctx, now);
        } else if (this.gameState) {
            this.renderGame(ctx, now);
        }
    }

    drawStarBase(ctx, accentColor) {
        const verts = this.geometry.starVertices.map((v) => this.unitToScreen(v.u, v.v));
        const cx = this.width / 2;
        const cy = this.height / 2;
        const expand = this.step * 0.92;

        const outer = verts.map((v) => {
            const dx = v.x - cx;
            const dy = v.y - cy;
            const len = Math.hypot(dx, dy) || 1;
            return { x: v.x + (dx / len) * expand, y: v.y + (dy / len) * expand };
        });

        ctx.save();
        // Distant soft atmosphere behind the floating star (no literal stars).
        const auraR = this.step * (this.geometry.radius * 3.15);
        const aura = ctx.createRadialGradient(cx, cy, this.step * 0.4, cx, cy, auraR);
        aura.addColorStop(0, rgba(accentColor, 0.065));
        aura.addColorStop(0.55, rgba(accentColor, 0.02));
        aura.addColorStop(1, rgba(accentColor, 0));
        ctx.fillStyle = aura;
        ctx.beginPath();
        ctx.arc(cx, cy, auraR, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();

        ctx.save();
        ctx.beginPath();
        outer.forEach((p, idx) => {
            if (idx === 0) ctx.moveTo(p.x, p.y);
            else ctx.lineTo(p.x, p.y);
        });
        ctx.closePath();

        const baseGrad = ctx.createRadialGradient(
            cx - this.step * 1.6,
            cy - this.step * 1.6,
            this.step * 0.5,
            cx,
            cy,
            this.step * (this.geometry.radius * 2.65)
        );
        baseGrad.addColorStop(0, '#131722');
        baseGrad.addColorStop(0.65, '#0b0e17');
        baseGrad.addColorStop(1, '#070910');

        ctx.shadowColor = 'rgba(0, 0, 0, 0.78)';
        ctx.shadowBlur = 52;
        ctx.shadowOffsetY = 18;
        ctx.fillStyle = baseGrad;
        ctx.fill();

        ctx.shadowBlur = 14;
        ctx.shadowOffsetY = 0;
        ctx.shadowColor = rgba(accentColor, 0.16);
        ctx.strokeStyle = rgba(accentColor, 0.2);
        ctx.lineWidth = 1.1;
        ctx.stroke();
        ctx.restore();

        // Whisper-thin structural lattice.
        ctx.save();
        ctx.strokeStyle = 'rgba(226, 232, 240, 0.065)';
        ctx.lineWidth = 0.9;
        ctx.beginPath();
        for (const [a, b] of this.geometry.edges) {
            const p1 = this.unitToScreen(a.u, a.v);
            const p2 = this.unitToScreen(b.u, b.v);
            ctx.moveTo(p1.x, p1.y);
            ctx.lineTo(p2.x, p2.y);
        }
        ctx.stroke();
        ctx.restore();
    }

    drawRayHalo(ctx, rayIndex, color, alpha, dashed = false) {
        const meta = this.geometry.rayMeta[rayIndex];
        if (!meta) return;

        // Convex triangle corners: tip + two base extreme cells (farthest from tip).
        const byDistFromTip = [...meta.cells].sort(
            (a, b) => hexDist(b, meta.tip) - hexDist(a, meta.tip)
        );
        const cornerA = meta.tip;
        const baseCandidates = byDistFromTip.filter(
            (c) => hexDist(c, meta.tip) === this.geometry.radius - 1
        );
        let cornerB = baseCandidates[0];
        let cornerC = baseCandidates[baseCandidates.length - 1];
        if (baseCandidates.length > 2) {
            let maxPair = -1;
            for (let i = 0; i < baseCandidates.length; i++) {
                for (let j = i + 1; j < baseCandidates.length; j++) {
                    const d = hexDist(baseCandidates[i], baseCandidates[j]);
                    if (d > maxPair) {
                        maxPair = d;
                        cornerB = baseCandidates[i];
                        cornerC = baseCandidates[j];
                    }
                }
            }
        }

        const pts = [cornerA, cornerB, cornerC].map((c) => this.cellToScreen(c));
        const mx = (pts[0].x + pts[1].x + pts[2].x) / 3;
        const my = (pts[0].y + pts[1].y + pts[2].y) / 3;
        const pad = this.step * 0.56;
        const expanded = pts.map((p) => {
            const dx = p.x - mx;
            const dy = p.y - my;
            const len = Math.hypot(dx, dy) || 1;
            return { x: p.x + (dx / len) * pad, y: p.y + (dy / len) * pad };
        });

        ctx.save();
        ctx.beginPath();
        expanded.forEach((p, idx) => {
            if (idx === 0) ctx.moveTo(p.x, p.y);
            else ctx.lineTo(p.x, p.y);
        });
        ctx.closePath();

        if (!dashed) {
            ctx.fillStyle = rgba(color, alpha);
            ctx.fill();
            ctx.strokeStyle = rgba(color, Math.min(0.9, alpha * 2.6));
            ctx.lineWidth = 1.4;
            ctx.stroke();
        } else {
            ctx.fillStyle = rgba(color, alpha * 0.45);
            ctx.fill();
            ctx.setLineDash([6, 5]);
            ctx.strokeStyle = rgba(color, 0.72);
            ctx.lineWidth = 1.8;
            ctx.stroke();
        }
        ctx.restore();
    }

    drawHole(ctx, x, y, r, tint = null) {
        ctx.save();
        ctx.beginPath();
        ctx.arc(x, y, r, 0, Math.PI * 2);
        const grad = ctx.createRadialGradient(x - r * 0.22, y - r * 0.22, r * 0.08, x, y, r);
        grad.addColorStop(0, '#07090f');
        grad.addColorStop(0.76, '#101624');
        grad.addColorStop(1, '#1b2436');
        ctx.fillStyle = grad;
        ctx.fill();

        if (tint) {
            ctx.strokeStyle = rgba(tint, 0.22);
            ctx.lineWidth = 0.9;
            ctx.stroke();
        }
        ctx.restore();
    }

    drawOrbBody(ctx, x, y, r, color, options = {}) {
        const {
            lift = 0,
            scale = 1,
            brighten = 0,
        } = options;

        const orbR = r * scale;
        const drawY = y - lift;

        ctx.save();

        // Soft contact shadow under the sphere.
        ctx.beginPath();
        ctx.ellipse(x, y + orbR * 0.26, orbR * 0.84, orbR * 0.44, 0, 0, Math.PI * 2);
        ctx.fillStyle = 'rgba(0, 0, 0, 0.34)';
        ctx.fill();

        // Sphere body without any dark rim or stroke.
        ctx.beginPath();
        ctx.arc(x, drawY, orbR, 0, Math.PI * 2);
        const hi = mixHex(color, '#ffffff', clamp(0.42 + brighten * 0.36, 0, 0.92));
        const mid = mixHex(color, '#ffffff', clamp(brighten * 0.28, 0, 0.65));
        const edge = mixHex(color, '#1b2438', Math.max(0.08, 0.3 - brighten * 0.22));
        const coreGrad = ctx.createRadialGradient(
            x - orbR * 0.3,
            drawY - orbR * 0.34,
            orbR * 0.08,
            x,
            drawY,
            orbR
        );
        coreGrad.addColorStop(0, hi);
        coreGrad.addColorStop(0.42, mid);
        coreGrad.addColorStop(1, edge);
        ctx.fillStyle = coreGrad;
        ctx.fill();

        // Soft glossy highlight.
        ctx.beginPath();
        ctx.ellipse(
            x - orbR * 0.28,
            drawY - orbR * 0.32,
            orbR * 0.32,
            orbR * 0.18,
            -0.62,
            0,
            Math.PI * 2
        );
        ctx.fillStyle = 'rgba(255, 255, 255, 0.48)';
        ctx.fill();

        // Subtle lower bounce light.
        ctx.beginPath();
        ctx.arc(x + orbR * 0.2, drawY + orbR * 0.3, orbR * 0.15, 0, Math.PI * 2);
        ctx.fillStyle = rgba(mixHex(color, '#ffffff', 0.55), 0.22);
        ctx.fill();

        ctx.restore();
    }

    drawLightBloom(ctx, x, y, orbR, color, t, wave = 1) {
        const intensity = this.glowIntensity;
        const gain = (0.48 + t * 0.52) * intensity;
        if (gain <= 0.01) return;

        const whiteMix = 0.13 + t * 0.52;

        ctx.save();
        ctx.globalCompositeOperation = 'lighter';

        // 1. Outer ambient spill: tight colored glow at +2, wide neon aura at +7+.
        const outerR = orbR * (1.54 + t * 1.23 + wave * (0.16 + t * 0.21));
        const outerAlpha = clamp((0.06 + 0.18 * wave) * gain, 0, 0.45);
        const g1 = ctx.createRadialGradient(x, y, orbR * 0.25, x, y, outerR);
        g1.addColorStop(0, rgba(color, outerAlpha));
        g1.addColorStop(0.45, rgba(color, outerAlpha * 0.42));
        g1.addColorStop(0.8, rgba(color, outerAlpha * 0.1));
        g1.addColorStop(1, rgba(color, 0));
        ctx.fillStyle = g1;
        ctx.beginPath();
        ctx.arc(x, y, outerR, 0, Math.PI * 2);
        ctx.fill();

        // 2. Main halo: gets brighter and hotter (whiter) as t grows.
        const midR = orbR * (1.05 + t * 0.55 + wave * (0.08 + t * 0.16));
        const midAlpha = clamp((0.08 + 0.26 * wave) * gain, 0, 0.65);
        const g2 = ctx.createRadialGradient(x, y, orbR * 0.08, x, y, midR);
        g2.addColorStop(0, rgba(mixHex(color, '#ffffff', whiteMix), midAlpha));
        g2.addColorStop(0.45, rgba(color, midAlpha * 0.58));
        g2.addColorStop(1, rgba(color, 0));
        ctx.fillStyle = g2;
        ctx.beginPath();
        ctx.arc(x, y, midR, 0, Math.PI * 2);
        ctx.fill();

        // 3. Hot inner core: subtle at +2, intensifies smoothly toward +7+.
        const coreFactor = 0.18 + t * 0.82;
        const innerR = orbR * (0.78 + t * 0.28 + wave * 0.08);
        const innerAlpha = clamp(coreFactor * (0.08 + 0.22 * wave) * intensity, 0, 0.48);
        const g3 = ctx.createRadialGradient(x, y, 0, x, y, innerR);
        g3.addColorStop(0, rgba('#ffffff', innerAlpha));
        g3.addColorStop(0.55, rgba(color, innerAlpha * 0.35));
        g3.addColorStop(1, rgba(color, 0));
        ctx.fillStyle = g3;
        ctx.beginPath();
        ctx.arc(x, y, innerR, 0, Math.PI * 2);
        ctx.fill();

        ctx.restore();
    }

    drawWhiteSelectionLight(ctx, x, y, orbR, now) {
        const intensity = this.glowIntensity;
        const wave = 0.82 + 0.18 * Math.sin((now / 1000) * Math.PI * 2 * 1.15 * this.glowSpeed);

        ctx.save();
        ctx.globalCompositeOperation = 'lighter';

        const outerR = orbR * 2.45 * (0.78 + intensity * 0.22);
        const outerA = clamp(0.36 * intensity * wave, 0, 0.72);
        const g1 = ctx.createRadialGradient(x, y, orbR * 0.2, x, y, outerR);
        g1.addColorStop(0, `rgba(255, 255, 255, ${outerA})`);
        g1.addColorStop(0.4, `rgba(226, 238, 255, ${outerA * 0.48})`);
        g1.addColorStop(0.75, `rgba(186, 214, 255, ${outerA * 0.14})`);
        g1.addColorStop(1, 'rgba(255, 255, 255, 0)');
        ctx.fillStyle = g1;
        ctx.beginPath();
        ctx.arc(x, y, outerR, 0, Math.PI * 2);
        ctx.fill();

        const innerR = orbR * 1.5;
        const innerA = clamp(0.58 * intensity * wave, 0, 0.9);
        const g2 = ctx.createRadialGradient(x, y, orbR * 0.1, x, y, innerR);
        g2.addColorStop(0, `rgba(255, 255, 255, ${innerA})`);
        g2.addColorStop(0.55, `rgba(240, 246, 255, ${innerA * 0.35})`);
        g2.addColorStop(1, 'rgba(255, 255, 255, 0)');
        ctx.fillStyle = g2;
        ctx.beginPath();
        ctx.arc(x, y, innerR, 0, Math.PI * 2);
        ctx.fill();

        ctx.restore();
    }

    drawRayBadge(ctx, rayIndex, text, subtext, color, isActive) {
        const meta = this.geometry.rayMeta[rayIndex];
        if (!meta) return;
        const p = this.unitToScreen(meta.centerUnit.u, meta.centerUnit.v);

        ctx.save();
        ctx.font = '600 11px Inter, -apple-system, sans-serif';
        const w1 = ctx.measureText(text).width;
        ctx.font = '500 10px Inter, -apple-system, sans-serif';
        const w2 = subtext ? ctx.measureText(subtext).width : 0;
        const boxW = Math.max(w1, w2) + 18;
        const boxH = subtext ? 34 : 22;

        ctx.beginPath();
        ctx.roundRect(p.x - boxW / 2, p.y - boxH / 2, boxW, boxH, 9);
        ctx.fillStyle = 'rgba(9, 12, 22, 0.84)';
        ctx.fill();
        ctx.strokeStyle = isActive ? color : rgba(color, 0.65);
        ctx.lineWidth = isActive ? 1.8 : 1.1;
        ctx.stroke();

        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillStyle = '#f8fafc';
        ctx.font = '600 11px Inter, -apple-system, sans-serif';
        ctx.fillText(text, p.x, subtext ? p.y - 6 : p.y);

        if (subtext) {
            ctx.fillStyle = color;
            ctx.font = '500 9.5px Inter, -apple-system, sans-serif';
            ctx.fillText(subtext, p.x, p.y + 8);
        }
        ctx.restore();
    }

    renderSetup(ctx, now) {
        const state = this.setupState;
        if (!state) return;

        const rayOwner = new Map();
        for (const p of state.players) {
            if (p.rayIndex !== null) {
                rayOwner.set(p.rayIndex, p);
            }
        }
        const activePlayer = state.players.find((p) => p.id === state.activePlayerId);

        // Ray halos.
        for (let i = 0; i < 6; i++) {
            const owner = rayOwner.get(i);
            const isHover = i === this.hoveredRayIndex;
            if (owner) {
                this.drawRayHalo(ctx, i, owner.color, isHover ? 0.24 : 0.14, false);
            } else if (isHover && activePlayer) {
                this.drawRayHalo(ctx, i, activePlayer.color, 0.16, true);
            } else {
                this.drawRayHalo(ctx, i, '#64748b', 0.08, true);
            }
        }

        const holeR = this.step * 0.24;
        const orbR = this.step * 0.34;

        // Holes first.
        for (const cell of this.geometry.cells) {
            const p = this.unitToScreen(cell.u, cell.v);
            const rIdx = this.geometry.rayOfCell.get(cell.key);
            const owner = rIdx !== undefined ? rayOwner.get(rIdx) : null;
            this.drawHole(ctx, p.x, p.y, holeR, owner ? owner.color : null);
        }

        // Preview orbs inside assigned rays.
        for (const [rIdx, owner] of rayOwner.entries()) {
            const meta = this.geometry.rayMeta[rIdx];
            const isHover = this.hoveredRayIndex === rIdx;
            for (const c of meta.cells) {
                const p = this.cellToScreen(c);
                this.drawOrbBody(ctx, p.x, p.y, orbR, owner.color, {
                    scale: 0.94,
                    brighten: isHover ? 0.25 : 0,
                });
            }
        }

        // Badges over each ray center.
        for (let i = 0; i < 6; i++) {
            const owner = rayOwner.get(i);
            if (owner) {
                const shortName = owner.id.replace('PLAYER_', 'P');
                const roleLabel = owner.bot ? owner.bot : 'ЧЕЛОВЕК';
                this.drawRayBadge(ctx, i, shortName, roleLabel, owner.color, owner.id === state.activePlayerId);
            } else {
                const meta = this.geometry.rayMeta[i];
                const isHover = i === this.hoveredRayIndex;
                const pulse = 0.5 + 0.5 * Math.sin(now * 0.004);
                const hintColor = isHover && activePlayer ? activePlayer.color : '#64748b';
                this.drawRayBadge(
                    ctx,
                    i,
                    meta.label,
                    isHover && activePlayer ? `→ ${activePlayer.id.replace('PLAYER_', 'P')}` : '+',
                    hintColor,
                    isHover && pulse > 0.3
                );
            }
        }
    }

    renderGame(ctx, now) {
        const gs = this.gameState;
        const snap = gs.snapshot;
        const currentColor = gs.colors[snap.currentPlayer] || '#38bdf8';

        // Home ray soft tint for each player.
        for (const player of snap.turnOrder) {
            const setup = snap.playersSetups[player];
            if (!setup) continue;
            const rayIdx = identifyRayIndex(this.geometry, setup.cells);
            if (rayIdx >= 0) {
                const isCur = snap.winner === null && player === snap.currentPlayer;
                this.drawRayHalo(ctx, rayIdx, gs.colors[player] || '#38bdf8', isCur ? 0.14 : 0.075, false);
            }
        }

        // Target ray dashed outline for the current player.
        if (snap.winner === null) {
            const curSetup = snap.playersSetups[snap.currentPlayer];
            if (curSetup) {
                const targetRay = identifyRayIndex(this.geometry, curSetup.targetCells);
                if (targetRay >= 0) {
                    this.drawRayHalo(ctx, targetRay, currentColor, 0.16, true);
                }
            }
        }

        const holeR = this.step * 0.24;
        const orbR = this.step * 0.34;

        // Draw holes.
        for (const cell of this.geometry.cells) {
            const p = this.unitToScreen(cell.u, cell.v);
            this.drawHole(ctx, p.x, p.y, holeR, null);
        }

        // Last move trail.
        if (this.lastMove) {
            const fromP = this.cellToScreen(this.lastMove.from);
            const toP = this.cellToScreen(this.lastMove.to);
            ctx.save();
            ctx.beginPath();
            ctx.moveTo(fromP.x, fromP.y);
            ctx.lineTo(toP.x, toP.y);
            ctx.strokeStyle = rgba(this.lastMove.color, 0.42);
            ctx.lineWidth = 2.4;
            ctx.setLineDash([5, 5]);
            ctx.stroke();

            ctx.setLineDash([]);
            ctx.beginPath();
            ctx.arc(fromP.x, fromP.y, holeR * 1.18, 0, Math.PI * 2);
            ctx.strokeStyle = rgba(this.lastMove.color, 0.52);
            ctx.lineWidth = 1.6;
            ctx.stroke();
            ctx.restore();
        }

        // Selected piece targets (soft light points, no harsh rings).
        const selectedKey = gs.selectedKey;
        const targetDeltas = gs.selectedTargetDeltas;
        if (selectedKey && gs.selectedTargets.size > 0) {
            for (const key of gs.selectedTargets) {
                const cell = this.geometry.cellMap.get(key);
                if (!cell) continue;
                const p = this.unitToScreen(cell.u, cell.v);
                const delta = targetDeltas.get(key) || 0;
                const isStrong = delta >= 2;
                const isHover = key === this.hoveredCellKey;
                const wave = 0.5 + 0.5 * Math.sin((now / 1000) * Math.PI * 2 * 1.4 * this.glowSpeed);

                ctx.save();
                ctx.globalCompositeOperation = 'lighter';
                if (isStrong) {
                    const glowR = holeR * (1.55 + wave * 0.45 + (isHover ? 0.4 : 0));
                    const g = ctx.createRadialGradient(p.x, p.y, holeR * 0.1, p.x, p.y, glowR);
                    const a = clamp((0.36 + wave * 0.28 + (isHover ? 0.2 : 0)) * this.glowIntensity, 0, 0.9);
                    g.addColorStop(0, rgba(mixHex(currentColor, '#ffffff', 0.45), a));
                    g.addColorStop(0.45, rgba(currentColor, a * 0.45));
                    g.addColorStop(1, rgba(currentColor, 0));
                    ctx.fillStyle = g;
                    ctx.beginPath();
                    ctx.arc(p.x, p.y, glowR, 0, Math.PI * 2);
                    ctx.fill();
                } else {
                    const glowR = holeR * (isHover ? 1.5 : 1.05);
                    const g = ctx.createRadialGradient(p.x, p.y, 0, p.x, p.y, glowR);
                    g.addColorStop(0, rgba(currentColor, isHover ? 0.72 : 0.42));
                    g.addColorStop(1, rgba(currentColor, 0));
                    ctx.fillStyle = g;
                    ctx.beginPath();
                    ctx.arc(p.x, p.y, glowR, 0, Math.PI * 2);
                    ctx.fill();
                }

                ctx.beginPath();
                ctx.arc(p.x, p.y, holeR * (isStrong ? 0.32 : 0.24), 0, Math.PI * 2);
                ctx.fillStyle = isStrong ? '#ffffff' : mixHex(currentColor, '#ffffff', 0.4);
                ctx.fill();
                ctx.restore();
            }

            // Hover preview arc.
            if (this.hoveredCellKey && gs.selectedTargets.has(this.hoveredCellKey)) {
                const srcCell = this.geometry.cellMap.get(selectedKey);
                const trgCell = this.geometry.cellMap.get(this.hoveredCellKey);
                if (srcCell && trgCell) {
                    const p1 = this.unitToScreen(srcCell.u, srcCell.v);
                    const p2 = this.unitToScreen(trgCell.u, trgCell.v);
                    const dist = Math.hypot(p2.x - p1.x, p2.y - p1.y);
                    const midX = (p1.x + p2.x) / 2;
                    const midY = (p1.y + p2.y) / 2 - Math.min(48, dist * 0.22);

                    ctx.save();
                    ctx.beginPath();
                    ctx.moveTo(p1.x, p1.y);
                    ctx.quadraticCurveTo(midX, midY, p2.x, p2.y);
                    ctx.strokeStyle = rgba(mixHex(currentColor, '#ffffff', 0.35), 0.75);
                    ctx.lineWidth = 2;
                    ctx.setLineDash([6, 6]);
                    ctx.shadowColor = currentColor;
                    ctx.shadowBlur = 12;
                    ctx.stroke();
                    ctx.restore();

                    const delta = targetDeltas.get(this.hoveredCellKey) || 0;
                    if (delta >= 2) {
                        ctx.save();
                        const label = `+${delta}`;
                        ctx.font = '700 11px Inter, sans-serif';
                        const w = ctx.measureText(label).width + 12;
                        const bx = midX;
                        const by = midY - 12;
                        ctx.beginPath();
                        ctx.roundRect(bx - w / 2, by - 10, w, 20, 8);
                        ctx.fillStyle = 'rgba(9, 12, 22, 0.88)';
                        ctx.fill();
                        ctx.fillStyle = mixHex(currentColor, '#ffffff', 0.35);
                        ctx.textAlign = 'center';
                        ctx.textBaseline = 'middle';
                        ctx.fillText(label, bx, by);
                        ctx.restore();
                    }
                }
            }
        }

        // Advance move animation if active.
        let animProgress = 1;
        let animatingToKey = null;
        if (this.animation) {
            const elapsed = now - this.animation.start;
            animProgress = clamp(elapsed / this.animation.duration, 0, 1);
            if (animProgress < 1) {
                animatingToKey = this.animation.toKey;
            } else {
                this.animation = null;
            }
        }

        // Collect light emitters so real additive light draws on top of bodies and neighbors.
        const neonLights = [];
        let deferredSelected = null;

        // Pass 1: calm orb bodies (no glow without jump >= 2, no dark rim).
        for (const [player, cells] of Object.entries(snap.playerToCells)) {
            const color = gs.colors[player] || '#94a3b8';
            for (const cell of cells) {
                const key = cellKey(cell);
                if (key === animatingToKey) continue;

                const isSelected = key === selectedKey;
                if (isSelected) {
                    deferredSelected = { cell, color, key };
                    continue;
                }

                const p = this.cellToScreen(cell);
                let brighten = 0;

                // Strictly only for the current human player when bestDelta >= 2.
                if (gs.showHints && player === snap.currentPlayer) {
                    const bestDelta = gs.hintDeltas.get(key) || 0;
                    if (bestDelta >= 2) {
                        const t = clamp((bestDelta - 2) / 5, 0, 1);
                        const freqHz = (0.75 + t * 0.85) * this.glowSpeed;
                        const raw = 0.5 + 0.5 * Math.sin((now / 1000) * Math.PI * 2 * freqHz);
                        const wave = Math.pow(raw, 1.35);
                        brighten = clamp(wave * (0.26 + t * 0.44) * this.glowIntensity, 0, 0.8);
                        neonLights.push({ x: p.x, y: p.y, color, t, wave });
                    }
                }

                const isHover = gs.canInteract && key === this.hoveredCellKey && gs.selectableKeys.has(key);
                this.drawOrbBody(ctx, p.x, p.y, orbR, color, {
                    lift: isHover ? orbR * 0.14 : 0,
                    scale: isHover ? 1.06 : 1,
                    brighten: Math.max(brighten, isHover ? 0.22 : 0),
                });
            }
        }

        // Pass 2: additive neon light for jump hints (>= 2).
        for (const emitter of neonLights) {
            this.drawLightBloom(ctx, emitter.x, emitter.y, orbR, emitter.color, emitter.t, emitter.wave);
        }

        // Pass 3: selected piece with soft white light (no white outline).
        if (deferredSelected) {
            const p = this.cellToScreen(deferredSelected.cell);
            const lift = orbR * 0.22;
            this.drawOrbBody(ctx, p.x, p.y, orbR, deferredSelected.color, {
                lift,
                scale: 1.08,
                brighten: 0.45,
            });
            this.drawWhiteSelectionLight(ctx, p.x, p.y - lift, orbR * 1.08, now);
        }

        // Pass 4: moving piece animation with subtle trailing light.
        if (this.animation && animatingToKey) {
            const t = easeOutCubic(animProgress);
            const fromP = this.cellToScreen(this.animation.fromCell);
            const toP = this.cellToScreen(this.animation.toCell);
            const x = fromP.x + (toP.x - fromP.x) * t;
            const arc = Math.sin(animProgress * Math.PI) * Math.min(44, this.step * 1.1);
            const y = fromP.y + (toP.y - fromP.y) * t - arc;
            const scale = 1 + 0.16 * Math.sin(animProgress * Math.PI);

            ctx.save();
            ctx.globalCompositeOperation = 'lighter';
            ctx.beginPath();
            ctx.moveTo(fromP.x, fromP.y);
            ctx.lineTo(x, y);
            ctx.strokeStyle = rgba(this.animation.color, 0.28 * (1 - animProgress * 0.4));
            ctx.lineWidth = orbR * 0.55;
            ctx.lineCap = 'round';
            ctx.stroke();
            ctx.restore();

            this.drawOrbBody(ctx, x, y, orbR, this.animation.color, {
                scale,
                brighten: 0.35,
            });
            this.drawLightBloom(ctx, x, y, orbR * scale, this.animation.color, 0.35, 1 - animProgress * 0.5);
        }
    }

    destroy() {
        if (this.rafId !== null) cancelAnimationFrame(this.rafId);
        if (this.onResizeBound) window.removeEventListener('resize', this.onResizeBound);
        if (this.resizeObserver) this.resizeObserver.disconnect();
    }
}
