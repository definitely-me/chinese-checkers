export const DIRECTIONS = [
    { name: 'NORTH_WEST', dx: -1, dy: 1 },
    { name: 'NORTH_EAST', dx: 0, dy: 1 },
    { name: 'EAST', dx: 1, dy: 0 },
    { name: 'SOUTH_EAST', dx: 1, dy: -1 },
    { name: 'SOUTH_WEST', dx: 0, dy: -1 },
    { name: 'WEST', dx: -1, dy: 0 },
];

export const RAY_LABELS = ['С', 'СВ', 'ЮВ', 'Ю', 'ЮЗ', 'СЗ'];

export const DEFAULT_RAYS = {
    2: [0, 3],
    3: [0, 2, 4],
    4: [0, 1, 3, 4],
    6: [0, 1, 2, 3, 4, 5],
};

export const SQRT3_HALF = Math.sqrt(3) / 2;

export function cellKey(cell) {
    return `${cell.x},${cell.y}`;
}

export function diff(a, b) {
    return { x: a.x - b.x, y: a.y - b.y };
}

export function normalizeDiff(a, b) {
    return { x: Math.sign(a.x - b.x), y: Math.sign(a.y - b.y) };
}

export function hexDist(a, b) {
    const dx = a.x - b.x;
    const dy = a.y - b.y;
    return (Math.abs(dx) + Math.abs(dy) + Math.abs(dx + dy)) / 2;
}

export function mirrorRay(rayIndex) {
    return (rayIndex + 3) % 6;
}

export function axialToUnit(x, y) {
    return {
        u: x + y * 0.5,
        v: -y * SQRT3_HALF,
    };
}

export function generateTriangle(triangle) {
    let base1 = triangle[0];
    let base2 = triangle[1];
    const top = triangle[2];

    const vec1Raw = diff(top, base1);
    const vec2Raw = diff(top, base2);
    const vecBetweenRaw = diff(base2, base1);
    const maxDy = Math.max(Math.abs(vec1Raw.y), Math.abs(vec2Raw.y), Math.abs(vecBetweenRaw.y));

    const vec1 = normalizeDiff(top, base1);
    const vec2 = normalizeDiff(top, base2);
    const vecBetween = normalizeDiff(base2, base1);

    const seen = new Set();
    const cells = [];
    const add = (cell) => {
        const key = cellKey(cell);
        if (!seen.has(key)) {
            seen.add(key);
            cells.push(cell);
        }
    };

    for (let i = 0; i <= maxDy; i++) {
        add(base1);
        add(base2);
        for (let j = 1; j < maxDy - i; j++) {
            add({
                x: base1.x + vecBetween.x * j,
                y: base1.y + vecBetween.y * j,
            });
        }
        base1 = { x: base1.x + vec1.x, y: base1.y + vec1.y };
        base2 = { x: base2.x + vec2.x, y: base2.y + vec2.y };
    }

    return cells;
}

export function generateTriangles(radius) {
    const triangles = [];
    for (let i = 0; i < DIRECTIONS.length; i++) {
        const dir = DIRECTIONS[i];
        const nextDir = DIRECTIONS[(i + 1) % DIRECTIONS.length];
        const triangle = [
            { x: dir.dx * radius + nextDir.dx, y: dir.dy * radius + nextDir.dy },
            { x: nextDir.dx * radius + dir.dx, y: nextDir.dy * radius + dir.dy },
            { x: (dir.dx + nextDir.dx) * radius, y: (dir.dy + nextDir.dy) * radius },
        ];
        triangles.push(generateTriangle(triangle));
    }
    return triangles;
}

export function buildBoardGeometry(radius) {
    const rays = generateTriangles(radius);
    const cellMap = new Map();
    const rayOfCell = new Map();
    const add = (cell, rayIndex = null) => {
        const key = cellKey(cell);
        if (!cellMap.has(key)) {
            cellMap.set(key, { x: cell.x, y: cell.y, key, ...axialToUnit(cell.x, cell.y) });
        }
        if (rayIndex !== null) {
            rayOfCell.set(key, rayIndex);
        }
    };

    for (let x = -radius; x <= radius; x++) {
        for (let y = -radius; y <= radius; y++) {
            if (Math.abs(x + y) <= radius) {
                add({ x, y }, null);
            }
        }
    }

    rays.forEach((rayCells, rayIndex) => {
        rayCells.forEach((c) => add(c, rayIndex));
    });

    const cells = Array.from(cellMap.values());
    const edges = [];
    const seenEdges = new Set();

    for (const cell of cells) {
        for (const dir of DIRECTIONS) {
            const nKey = `${cell.x + dir.dx},${cell.y + dir.dy}`;
            if (!cellMap.has(nKey)) continue;
            const edgeKey = cell.key < nKey ? `${cell.key}|${nKey}` : `${nKey}|${cell.key}`;
            if (!seenEdges.has(edgeKey)) {
                seenEdges.add(edgeKey);
                edges.push([cell, cellMap.get(nKey)]);
            }
        }
    }

    const rayMeta = rays.map((rayCells, index) => {
        let sumU = 0;
        let sumV = 0;
        let tip = rayCells[0];
        let maxDist = -1;
        for (const c of rayCells) {
            const p = axialToUnit(c.x, c.y);
            sumU += p.u;
            sumV += p.v;
            const d = hexDist(c, { x: 0, y: 0 });
            if (d > maxDist) {
                maxDist = d;
                tip = c;
            }
        }
        const centerU = sumU / rayCells.length;
        const centerV = sumV / rayCells.length;
        const tipUnit = axialToUnit(tip.x, tip.y);
        return {
            index,
            label: RAY_LABELS[index],
            cells: rayCells,
            keys: new Set(rayCells.map(cellKey)),
            tip,
            tipUnit,
            centerUnit: { u: centerU, v: centerV },
        };
    });

    // Polygon vertices for the star silhouette (in unit coordinates).
    const starVertices = [];
    for (let i = 0; i < 6; i++) {
        const dir = DIRECTIONS[i];
        const nextDir = DIRECTIONS[(i + 1) % 6];
        const cornerInner = axialToUnit(dir.dx * radius, dir.dy * radius);
        const cornerTip = axialToUnit((dir.dx + nextDir.dx) * radius, (dir.dy + nextDir.dy) * radius);
        starVertices.push(cornerInner, cornerTip);
    }

    let minU = Infinity;
    let maxU = -Infinity;
    let minV = Infinity;
    let maxV = -Infinity;
    for (const c of cells) {
        if (c.u < minU) minU = c.u;
        if (c.u > maxU) maxU = c.u;
        if (c.v < minV) minV = c.v;
        if (c.v > maxV) maxV = c.v;
    }

    return {
        radius,
        cells,
        cellMap,
        rayOfCell,
        edges,
        rays,
        rayMeta,
        starVertices,
        bounds: { minU, maxU, minV, maxV },
    };
}

export function findApex(targetCells) {
    let best = targetCells[0];
    let bestDist = -1;
    for (const c of targetCells) {
        const d = hexDist(c, { x: 0, y: 0 });
        if (d > bestDist) {
            bestDist = d;
            best = c;
        }
    }
    return best;
}

export function identifyRayIndex(geometry, cells) {
    if (!cells || cells.length === 0) return -1;
    const sampleKey = cellKey(cells[0]);
    for (const meta of geometry.rayMeta) {
        if (meta.keys.has(sampleKey)) {
            return meta.index;
        }
    }
    return -1;
}
