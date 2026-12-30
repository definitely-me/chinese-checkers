import { BoardRenderer } from './board.js?v=6';
import {
    DEFAULT_RAYS,
    RAY_LABELS,
    buildBoardGeometry,
    cellKey,
    findApex,
    hexDist,
    identifyRayIndex,
    mirrorRay,
} from './geometry.js';

const PALETTE = [
    '#67e8f9', // ice cyan
    '#fda4af', // rose quartz
    '#bef264', // soft chartreuse
    '#d8b4fe', // pale violet
    '#fcd34d', // solar amber
    '#6ee7b7', // seafoam
    '#93c5fd', // sky
    '#f9a8d4', // dusty pink
];

const ROLE_CYCLE = [null, 'POTATO', 'SMARTASS', 'SKYNET'];
const HISTORY_RAIL_ENABLED = false;
const COLORS_STORAGE_KEY = 'cc_player_colors_v1';
const SETTINGS_STORAGE_KEY = 'cc_ui_settings_v1';

const el = {
    modeSubtitle: document.getElementById('mode-subtitle'),
    btnBackSetup: document.getElementById('btn-back-setup'),
    btnExport: document.getElementById('btn-export'),
    btnImport: document.getElementById('btn-import'),
    importFile: document.getElementById('import-file'),
    wsBadge: document.getElementById('ws-badge'),
    wsText: document.getElementById('ws-text'),
    workspace: document.getElementById('workspace'),
    historyRail: document.getElementById('history-rail'),
    historyCount: document.getElementById('history-count'),
    historyList: document.getElementById('history-list'),
    btnHistoryLive: document.getElementById('btn-history-live'),
    btnRollback: document.getElementById('btn-rollback'),
    previewPill: document.getElementById('preview-pill'),
    previewText: document.getElementById('preview-text'),
    canvas: document.getElementById('board-canvas'),
    stageHint: document.getElementById('stage-hint'),
    winnerBanner: document.getElementById('winner-banner'),
    winnerSwatch: document.getElementById('winner-swatch'),
    winnerTitle: document.getElementById('winner-title'),
    winnerSub: document.getElementById('winner-sub'),
    btnRematch: document.getElementById('btn-rematch'),
    btnWinnerSetup: document.getElementById('btn-winner-setup'),
    setupPanel: document.getElementById('setup-panel'),
    gamePanel: document.getElementById('game-panel'),
    sizeSelector: document.getElementById('size-selector'),
    countSelector: document.getElementById('count-selector'),
    setupPlayersList: document.getElementById('setup-players-list'),
    btnResetAngles: document.getElementById('btn-reset-angles'),
    btnDefaultAngles: document.getElementById('btn-default-angles'),
    btnStartGame: document.getElementById('btn-start-game'),
    turnOrb: document.getElementById('turn-orb'),
    turnName: document.getElementById('turn-name'),
    turnMeta: document.getElementById('turn-meta'),
    gamePlayersList: document.getElementById('game-players-list'),
    ctrlGlowIntensity: document.getElementById('ctrl-glow-intensity'),
    valGlowIntensity: document.getElementById('val-glow-intensity'),
    ctrlGlowSpeed: document.getElementById('ctrl-glow-speed'),
    valGlowSpeed: document.getElementById('val-glow-speed'),
    ctrlBotDelay: document.getElementById('ctrl-bot-delay'),
    ctrlBotDelayNum: document.getElementById('ctrl-bot-delay-num'),
    toast: document.getElementById('toast'),
};

const state = {
    mode: 'setup', // 'setup' | 'game'
    ws: null,
    wsConnected: false,
    reconnectTimer: null,
    checkedExistingSession: false,

    setup: {
        radius: 4,
        count: 2,
        players: [],
        activePlayerId: 'PLAYER_1',
    },

    geometry: buildBoardGeometry(4),
    colors: loadStoredColors(),
    settings: loadStoredSettings(),
    snapshot: null,
    history: [],
    previewIndex: null,
    pendingInitialPayload: null,
    awaitingRollbackSnapshot: false,
    rollbackPending: false,
    lastWinner: null,
    pendingWinner: null,
    snapshotQueue: [],
    queueTimer: null,
    awaitingInitialSnapshot: false,
    selectedKey: null,
    movePending: false,
    lastSnapshotPayload: null,
    toastTimer: null,
};

function loadStoredSettings() {
    const defaults = {
        glowIntensity: 1.0,
        glowSpeed: 1.0,
        botDelayMs: 450,
    };
    try {
        const raw = localStorage.getItem(SETTINGS_STORAGE_KEY);
        if (!raw) return defaults;
        const parsed = JSON.parse(raw);
        return {
            glowIntensity: Math.max(0.2, Math.min(2.0, Number(parsed.glowIntensity) || defaults.glowIntensity)),
            glowSpeed: Math.max(0.3, Math.min(3.0, Number(parsed.glowSpeed) || defaults.glowSpeed)),
            botDelayMs: Math.max(0, Math.min(5000, Number.isFinite(Number(parsed.botDelayMs)) ? Number(parsed.botDelayMs) : defaults.botDelayMs)),
        };
    } catch {
        return defaults;
    }
}

function saveSettings(settings) {
    try {
        localStorage.setItem(SETTINGS_STORAGE_KEY, JSON.stringify(settings));
    } catch {
        // Ignore storage errors.
    }
}

function resetHistory() {
    state.history = [];
    state.previewIndex = null;
    state.pendingInitialPayload = null;
    state.awaitingRollbackSnapshot = false;
    state.rollbackPending = false;
    if (el.historyList) {
        el.historyList.innerHTML = '';
    }
}

function getDisplayedSnapshot() {
    if (state.previewIndex !== null && state.history[state.previewIndex]) {
        return state.history[state.previewIndex].snapshot;
    }
    return state.snapshot;
}

function computeMoveDelta(snapshot, moveDiff) {
    if (!moveDiff || !snapshot) return 0;
    const setup = snapshot.playersSetups?.[moveDiff.player];
    if (!setup?.targetCells?.length) return 0;
    const apex = findApex(setup.targetCells);
    return hexDist(moveDiff.from, apex) - hexDist(moveDiff.to, apex);
}

function recordSnapshotInHistory(snapshot, moveDiff, isInitial, isRollback) {
    if (isRollback) {
        if (state.history.length > 0) {
            const last = state.history[state.history.length - 1];
            state.history[state.history.length - 1] = { ...last, snapshot };
        } else {
            state.history = [{ index: 0, player: null, from: null, to: null, delta: 0, snapshot }];
        }
        return;
    }

    if (isInitial || state.history.length === 0) {
        state.history = [{ index: 0, player: null, from: null, to: null, delta: 0, snapshot }];
        state.previewIndex = null;
        return;
    }

    if (moveDiff) {
        state.history.push({
            index: state.history.length,
            player: moveDiff.player,
            from: moveDiff.from,
            to: moveDiff.to,
            delta: computeMoveDelta(snapshot, moveDiff),
            snapshot,
        });
    } else {
        const last = state.history[state.history.length - 1];
        state.history[state.history.length - 1] = { ...last, snapshot };
    }
}

function resetSnapshotQueue() {
    state.snapshotQueue = [];
    state.pendingWinner = null;
    if (state.queueTimer !== null) {
        clearTimeout(state.queueTimer);
        state.queueTimer = null;
    }
}

function scheduleNextQueuedSnapshot() {
    if (state.queueTimer !== null || state.snapshotQueue.length === 0) return;

    const delay = Math.max(0, state.settings.botDelayMs);
    state.queueTimer = setTimeout(() => {
        state.queueTimer = null;
        const nextSnap = state.snapshotQueue.shift();
        if (!nextSnap) return;

        const isBotFrame = true;
        applySnapshot(nextSnap, true, isBotFrame);

        if (state.snapshotQueue.length > 0) {
            scheduleNextQueuedSnapshot();
        } else if (state.pendingWinner && state.snapshot && !state.snapshot.winner) {
            state.snapshot = { ...state.snapshot, winner: state.pendingWinner };
            if (state.history.length > 0) {
                const last = state.history[state.history.length - 1];
                state.history[state.history.length - 1] = { ...last, snapshot: state.snapshot };
            }
            state.pendingWinner = null;
            if (state.previewIndex === null) {
                syncGameView(null);
            } else {
                renderHistoryRail();
            }
        }
    }, delay);
}

function enqueueOrApplySnapshot(nextSnap) {
    if (state.awaitingRollbackSnapshot) {
        state.awaitingRollbackSnapshot = false;
        applySnapshot(nextSnap, false, false, true);
        return;
    }

    if (state.awaitingInitialSnapshot || !state.snapshot) {
        const seed = state.pendingInitialPayload;
        state.awaitingInitialSnapshot = false;
        state.pendingInitialPayload = null;
        const firstDiff = seed ? computeMoveDiff(seed, nextSnap) : null;
        if (firstDiff) {
            state.history = [{ index: 0, player: null, from: null, to: null, delta: 0, snapshot: seed }];
            state.snapshot = seed;
            applySnapshot(nextSnap, true, true, false);
        } else {
            applySnapshot(nextSnap, false, false, false);
        }
        return;
    }

    const tail = state.snapshotQueue.length > 0
        ? state.snapshotQueue[state.snapshotQueue.length - 1]
        : state.snapshot;
    const prevWasBot = Boolean(tail.bots && tail.bots[tail.currentPlayer]);

    if (prevWasBot && state.settings.botDelayMs > 0) {
        state.snapshotQueue.push(nextSnap);
        scheduleNextQueuedSnapshot();
        if (state.mode === 'game') {
            renderGameSidebar(buildGameDerivedState(state.snapshot));
        }
        return;
    }

    if (state.snapshotQueue.length > 0) {
        state.snapshotQueue.push(nextSnap);
        scheduleNextQueuedSnapshot();
        return;
    }

    applySnapshot(nextSnap, true, prevWasBot);
}

function loadStoredColors() {
    const defaults = {};
    for (let i = 0; i < 6; i++) {
        defaults[`PLAYER_${i + 1}`] = PALETTE[i];
    }
    try {
        const raw = localStorage.getItem(COLORS_STORAGE_KEY);
        if (!raw) return defaults;
        const parsed = JSON.parse(raw);
        return { ...defaults, ...parsed };
    } catch {
        return defaults;
    }
}

function saveColors(colors) {
    try {
        localStorage.setItem(COLORS_STORAGE_KEY, JSON.stringify(colors));
    } catch {
        // Ignore storage errors.
    }
}

function playerLabel(playerId) {
    const num = playerId.replace('PLAYER_', '');
    return `Игрок ${num}`;
}

function roleText(bot) {
    return bot ? `Бот · ${bot}` : 'Человек';
}

function showToast(message) {
    el.toast.textContent = message;
    el.toast.classList.add('visible');
    clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(() => {
        el.toast.classList.remove('visible');
    }, 3600);
}

function initSetupPlayers(count, preserve = true) {
    const defaultRays = DEFAULT_RAYS[count] || [];
    const prevById = new Map(state.setup.players.map((p) => [p.id, p]));
    const next = [];
    const usedRays = new Set();

    for (let i = 0; i < count; i++) {
        const id = `PLAYER_${i + 1}`;
        const prev = preserve ? prevById.get(id) : null;
        let rayIndex = defaultRays[i] ?? null;

        if (preserve && prev && prev.rayIndex !== null && !usedRays.has(prev.rayIndex)) {
            rayIndex = prev.rayIndex;
        } else if (rayIndex !== null && usedRays.has(rayIndex)) {
            rayIndex = null;
        }
        if (rayIndex !== null) usedRays.add(rayIndex);

        next.push({
            id,
            rayIndex,
            color: prev ? prev.color : state.colors[id] || PALETTE[i % PALETTE.length],
            bot: prev ? prev.bot : null,
        });
    }

    state.setup.count = count;
    state.setup.players = next;
    if (!next.some((p) => p.id === state.setup.activePlayerId)) {
        state.setup.activePlayerId = next[0].id;
    }
}

const renderer = new BoardRenderer(el.canvas, {
    onRayClick: (rayIndex) => handleRayClick(rayIndex),
    onCellClick: (cell) => handleCellClick(cell),
});

function setWsStatus(status, text) {
    el.wsBadge.classList.remove('connected', 'disconnected', 'connecting');
    el.wsBadge.classList.add(status);
    el.wsText.textContent = text;
    state.wsConnected = status === 'connected';
    updateStartButtonState();
    if (state.mode === 'game') {
        renderHistoryRail();
    }
}

function connectWebSocket() {
    clearTimeout(state.reconnectTimer);
    const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
    const wsUrl = `${protocol}//${location.host}/game`;
    setWsStatus('connecting', 'Подключение…');

    const ws = new WebSocket(wsUrl);
    state.ws = ws;

    ws.addEventListener('open', () => {
        setWsStatus('connected', 'Онлайн');
        if (!state.checkedExistingSession) {
            state.checkedExistingSession = true;
            trySyncExistingSession();
        }
    });

    ws.addEventListener('message', (event) => {
        let data;
        try {
            data = JSON.parse(event.data);
        } catch {
            return;
        }
        handleWsMessage(data);
    });

    ws.addEventListener('close', () => {
        setWsStatus('disconnected', 'Нет связи');
        state.reconnectTimer = setTimeout(connectWebSocket, 1800);
    });

    ws.addEventListener('error', () => {
        ws.close();
    });
}

async function trySyncExistingSession() {
    try {
        const res = await fetch('/snapshot', { method: 'POST' });
        if (!res.ok) return;
        const snapshot = await res.json();
        if (snapshot && snapshot.playerToCells) {
            applySnapshot(snapshot, false);
        }
    } catch {
        // Ignore when no session exists yet.
    }
}

function handleWsMessage(data) {
    if (data && data.playerToCells) {
        enqueueOrApplySnapshot(data);
        return;
    }
    if (data && 'winner' in data && data.winner) {
        if (state.snapshotQueue.length > 0 || state.queueTimer !== null) {
            state.pendingWinner = data.winner;
            return;
        }
        state.lastWinner = data.winner;
        if (state.snapshot && !state.snapshot.winner) {
            state.snapshot = { ...state.snapshot, winner: data.winner };
            if (state.history.length > 0) {
                const last = state.history[state.history.length - 1];
                state.history[state.history.length - 1] = { ...last, snapshot: state.snapshot };
            }
            if (state.previewIndex === null) {
                syncGameView(null);
            } else {
                renderHistoryRail();
            }
        }
        return;
    }
    if (data && data.error) {
        showToast(formatError(data.error));
    }
}

function formatError(err) {
    if (typeof err === 'string') return err;
    if (err && typeof err === 'object') {
        return err.reason || JSON.stringify(err);
    }
    return 'Ошибка сервера';
}

function computeMoveDiff(prevSnap, nextSnap) {
    if (!prevSnap || !nextSnap) return null;
    if (prevSnap.hexagonRadius !== nextSnap.hexagonRadius) return null;

    for (const player of nextSnap.turnOrder) {
        const prevSet = new Set((prevSnap.playerToCells[player] || []).map(cellKey));
        const nextList = nextSnap.playerToCells[player] || [];
        const nextSet = new Set(nextList.map(cellKey));

        const removed = (prevSnap.playerToCells[player] || []).filter((c) => !nextSet.has(cellKey(c)));
        const added = nextList.filter((c) => !prevSet.has(cellKey(c)));

        if (removed.length === 1 && added.length === 1) {
            return { player, from: removed[0], to: added[0] };
        }
    }
    return null;
}

function ensureColorsForSnapshot(snapshot) {
    let changed = false;
    snapshot.turnOrder.forEach((player, idx) => {
        if (!state.colors[player]) {
            state.colors[player] = PALETTE[idx % PALETTE.length];
            changed = true;
        }
    });
    if (changed) saveColors(state.colors);
}

function applySnapshot(snapshot, animate, isBotMove = false, isRollback = false) {
    const prev = state.snapshot;
    const isInitial = !prev && !isRollback;
    let moveDiff = computeMoveDiff(prev, snapshot);
    let animDiff = animate ? moveDiff : null;
    if (animDiff && isBotMove) {
        const delay = state.settings.botDelayMs;
        animDiff = {
            ...animDiff,
            duration: delay > 0 ? Math.min(360, Math.max(70, delay * 0.85)) : 0,
        };
        if (delay === 0) animDiff = null;
    }

    if (!state.geometry || state.geometry.radius !== snapshot.hexagonRadius) {
        state.geometry = buildBoardGeometry(snapshot.hexagonRadius);
    }

    ensureColorsForSnapshot(snapshot);
    state.snapshot = snapshot;
    state.lastWinner = snapshot.winner || null;
    state.selectedKey = null;
    state.movePending = false;
    state.mode = 'game';

    recordSnapshotInHistory(snapshot, moveDiff, isInitial, isRollback);

    if (isRollback) {
        const last = state.history[state.history.length - 1];
        renderer.setLastMove(
            last && last.from && last.to
                ? { from: last.from, to: last.to, color: state.colors[last.player] || '#a5d8ff', player: last.player }
                : null
        );
    }

    if (state.previewIndex !== null && !isRollback) {
        renderHistoryRail();
        return;
    }

    syncGameView(animDiff);
}

function buildGameDerivedState(snapshot) {
    const isPreview = state.previewIndex !== null;
    const hasQueuedMoves = state.snapshotQueue.length > 0 || state.queueTimer !== null;
    const isBotTurn = Boolean(snapshot.bots && snapshot.bots[snapshot.currentPlayer]);
    const isFinished = snapshot.winner !== null && snapshot.winner !== undefined;
    const canInteract = !isPreview && !isFinished && !isBotTurn && !state.movePending && !state.rollbackPending && !hasQueuedMoves;
    const showHints = !isPreview && !isFinished && !isBotTurn && !hasQueuedMoves;

    const pathByCellKey = new Map();
    const selectableKeys = new Set();

    for (const path of snapshot.availablePaths || []) {
        const key = cellKey(path.cell);
        pathByCellKey.set(key, path.targets || []);
        if ((path.targets || []).length > 0) {
            selectableKeys.add(key);
        }
    }

    const hintDeltas = new Map();
    const curSetup = snapshot.playersSetups[snapshot.currentPlayer];
    const apex = curSetup && curSetup.targetCells && curSetup.targetCells.length > 0
        ? findApex(curSetup.targetCells)
        : null;

    if (showHints && apex) {
        for (const path of snapshot.availablePaths || []) {
            const srcDist = hexDist(path.cell, apex);
            let bestDelta = 0;
            for (const trg of path.targets || []) {
                const delta = srcDist - hexDist(trg, apex);
                if (delta > bestDelta) bestDelta = delta;
            }
            // Strictly exclude single-step advances and backward moves.
            if (bestDelta >= 2) {
                hintDeltas.set(cellKey(path.cell), bestDelta);
            }
        }
    }

    const selectedTargets = new Set();
    const selectedTargetDeltas = new Map();
    if (canInteract && state.selectedKey && pathByCellKey.has(state.selectedKey)) {
        const srcCell = state.geometry.cellMap.get(state.selectedKey);
        const srcDist = apex && srcCell ? hexDist(srcCell, apex) : 0;
        for (const trg of pathByCellKey.get(state.selectedKey)) {
            const key = cellKey(trg);
            selectedTargets.add(key);
            if (apex && srcCell) {
                selectedTargetDeltas.set(key, srcDist - hexDist(trg, apex));
            }
        }
    }

    return {
        snapshot,
        colors: state.colors,
        canInteract,
        showHints,
        selectableKeys,
        pathByCellKey,
        hintDeltas,
        selectedKey: canInteract ? state.selectedKey : null,
        selectedTargets,
        selectedTargetDeltas,
        apex,
    };
}

function renderHistoryRail() {
    if (!HISTORY_RAIL_ENABLED) {
        el.historyRail.classList.add('hidden');
        el.previewPill.classList.add('hidden');
        return;
    }
    const liveIndex = state.history.length - 1;
    const isPreview = state.previewIndex !== null && state.previewIndex < liveIndex;
    const activeIndex = isPreview ? state.previewIndex : liveIndex;

    el.historyCount.textContent = String(Math.max(0, liveIndex));
    const wasAtBottom = el.historyList.scrollHeight - el.historyList.scrollTop - el.historyList.clientHeight < 36;

    // Trim extra nodes if history shrunk (rollback / new game).
    while (el.historyList.children.length > state.history.length) {
        el.historyList.lastElementChild.remove();
    }

    let appended = false;
    for (let i = 0; i < state.history.length; i++) {
        const entry = state.history[i];
        let btn = el.historyList.children[i];

        if (!btn) {
            btn = document.createElement('button');
            btn.type = 'button';
            btn.className = i > 0 ? 'history-item entering' : 'history-item';

            const idxEl = document.createElement('span');
            idxEl.className = 'history-idx';
            idxEl.textContent = String(entry.index);

            const orb = document.createElement('span');
            orb.className = 'history-orb';
            if (entry.player) {
                const color = state.colors[entry.player] || '#a5d8ff';
                orb.style.background = color;
                orb.style.boxShadow = `0 0 8px ${color}`;
            }

            const moveWrap = document.createElement('div');
            moveWrap.className = 'history-move';

            const playerEl = document.createElement('span');
            playerEl.className = 'history-player';
            playerEl.textContent = entry.player ? playerLabel(entry.player) : 'Старт';
            moveWrap.appendChild(playerEl);

            if (entry.from && entry.to) {
                const coordsEl = document.createElement('span');
                coordsEl.className = 'history-coords';
                coordsEl.textContent = `${entry.from.x},${entry.from.y} → ${entry.to.x},${entry.to.y}`;
                moveWrap.appendChild(coordsEl);
            }

            btn.append(idxEl, orb, moveWrap);

            if (entry.delta >= 2) {
                const deltaEl = document.createElement('span');
                deltaEl.className = 'history-delta jump';
                deltaEl.textContent = `+${entry.delta}`;
                btn.appendChild(deltaEl);
            }

            const entryIndex = entry.index;
            btn.dataset.index = String(entryIndex);
            btn.addEventListener('click', () => selectHistoryIndex(entryIndex));
            el.historyList.appendChild(btn);
            appended = true;
        } else if (btn.dataset.index !== String(entry.index) || btn.dataset.player !== (entry.player || '')) {
            // Reset item if history was replaced (e.g. new game).
            el.historyList.innerHTML = '';
            renderHistoryRail();
            return;
        }

        btn.dataset.player = entry.player || '';
        btn.classList.toggle('selected', entry.index === activeIndex);
        btn.classList.toggle('latest', entry.index === liveIndex);
        btn.classList.toggle('future', isPreview && entry.index > activeIndex);
    }

    if (appended && !isPreview && wasAtBottom) {
        el.historyList.scrollTop = el.historyList.scrollHeight;
    }

    el.btnHistoryLive.classList.toggle('hidden', !isPreview);
    el.btnRollback.disabled = !isPreview || state.rollbackPending || !state.wsConnected;
    el.btnRollback.textContent = state.rollbackPending
        ? 'Перемещение…'
        : isPreview
            ? `Переместиться к #${activeIndex}`
            : 'Переместиться';

    el.previewPill.classList.toggle('hidden', !isPreview);
    if (isPreview) {
        el.previewText.textContent = activeIndex === 0 ? 'Просмотр: старт партии' : `Просмотр хода #${activeIndex}`;
    }
}

function selectHistoryIndex(index) {
    if (index < 0 || index >= state.history.length) return;
    const liveIndex = state.history.length - 1;
    state.selectedKey = null;

    if (index === liveIndex) {
        state.previewIndex = null;
    } else {
        state.previewIndex = index;
    }

    const entry = state.history[index];
    renderer.setLastMove(
        entry && entry.from && entry.to
            ? { from: entry.from, to: entry.to, color: state.colors[entry.player] || '#a5d8ff', player: entry.player }
            : null
    );
    syncGameView(null);
}

async function rollbackToPreview() {
    const liveIndex = state.history.length - 1;
    if (state.previewIndex === null || state.previewIndex < 0 || state.previewIndex >= liveIndex) return;
    if (state.rollbackPending) return;
    if (!state.wsConnected) {
        showToast('Нет подключения к WebSocket');
        return;
    }

    const targetIndex = state.previewIndex;
    const prevHistory = state.history;
    const prevSnapshot = state.snapshot;
    const prevPreviewIndex = state.previewIndex;
    const prevLastWinner = state.lastWinner;

    // Prepare state BEFORE fetch so WS frames (rollback + withBots moves)
    // arriving while awaiting the HTTP response are handled in the exact right order.
    resetSnapshotQueue();
    state.rollbackPending = true;
    state.awaitingRollbackSnapshot = true;
    state.history = state.history.slice(0, targetIndex + 1);
    state.previewIndex = null;
    state.selectedKey = null;
    state.movePending = false;

    const targetEntry = state.history[targetIndex];
    state.snapshot = targetEntry.snapshot;
    state.lastWinner = targetEntry.snapshot.winner || null;
    renderer.setLastMove(
        targetEntry.from && targetEntry.to
            ? {
                from: targetEntry.from,
                to: targetEntry.to,
                color: state.colors[targetEntry.player] || '#a5d8ff',
                player: targetEntry.player,
            }
            : null
    );
    syncGameView(null);

    try {
        const res = await fetch(`/rollback/${targetIndex}`, { method: 'POST' });
        if (!res.ok) {
            const err = await res.json().catch(() => ({ error: `HTTP ${res.status}` }));
            showToast(formatError(err.error));
            state.awaitingRollbackSnapshot = false;
            state.history = prevHistory;
            state.snapshot = prevSnapshot;
            state.previewIndex = prevPreviewIndex;
            state.lastWinner = prevLastWinner;
            syncGameView(null);
            return;
        }
    } catch {
        showToast('Не удалось выполнить откат');
        state.awaitingRollbackSnapshot = false;
        state.history = prevHistory;
        state.snapshot = prevSnapshot;
        state.previewIndex = prevPreviewIndex;
        state.lastWinner = prevLastWinner;
        syncGameView(null);
    } finally {
        state.rollbackPending = false;
        if (state.snapshot) {
            const gs = buildGameDerivedState(getDisplayedSnapshot());
            renderer.setGameState(state.geometry, gs, null);
            renderHistoryRail();
            renderGameSidebar(gs);
            renderWinnerBanner(gs.snapshot);
            updateStageHint(gs);
        }
    }
}

function syncGameView(moveDiff) {
    const displayedSnap = getDisplayedSnapshot();
    if (!displayedSnap) return;

    el.workspace.classList.toggle('has-history', HISTORY_RAIL_ENABLED);
    el.historyRail.classList.toggle('hidden', !HISTORY_RAIL_ENABLED);
    el.setupPanel.classList.add('hidden');
    el.gamePanel.classList.remove('hidden');
    el.btnBackSetup.classList.remove('hidden');
    el.btnExport.classList.remove('hidden');
    el.modeSubtitle.textContent = `Поле r=${displayedSnap.hexagonRadius}`;

    const gs = buildGameDerivedState(displayedSnap);
    renderer.setGameState(state.geometry, gs, moveDiff);
    renderGameSidebar(gs);
    renderHistoryRail();
    renderWinnerBanner(displayedSnap);
    updateStageHint(gs);
}

function renderGameSidebar(gs) {
    const snap = gs.snapshot;
    const isFinished = snap.winner !== null && snap.winner !== undefined;
    const focusPlayer = isFinished ? snap.winner : snap.currentPlayer;
    const focusColor = state.colors[focusPlayer] || '#38bdf8';
    const focusBot = snap.bots ? snap.bots[focusPlayer] : null;

    el.turnOrb.style.background = `radial-gradient(circle at 32% 30%, #ffffff, ${focusColor} 45%, #0a0e1a 100%)`;
    el.turnOrb.style.boxShadow = `0 0 16px ${focusColor}`;
    el.turnName.textContent = isFinished
        ? `Победил ${playerLabel(focusPlayer)}`
        : playerLabel(focusPlayer);

    if (isFinished) {
        el.turnMeta.textContent = roleText(focusBot);
    } else if (focusBot) {
        const queued = state.snapshotQueue.length;
        el.turnMeta.textContent = queued > 0
            ? `${roleText(focusBot)} · в очереди: ${queued}`
            : `${roleText(focusBot)} · думает…`;
    } else if (state.movePending) {
        el.turnMeta.textContent = 'Отправка хода…';
    } else {
        const jumpingCount = gs.hintDeltas.size;
        el.turnMeta.textContent = jumpingCount > 0
            ? `Твой ход · прыжков вперед: ${jumpingCount}`
            : 'Твой ход';
    }

    el.gamePlayersList.innerHTML = '';
    for (const player of snap.turnOrder) {
        const color = state.colors[player] || '#94a3b8';
        const bot = snap.bots ? snap.bots[player] : null;
        const setup = snap.playersSetups[player];
        const targetKeys = new Set((setup?.targetCells || []).map(cellKey));
        const total = targetKeys.size || 1;
        const inTarget = (snap.playerToCells[player] || []).filter((c) => targetKeys.has(cellKey(c))).length;
        const rayIdx = setup ? identifyRayIndex(state.geometry, setup.cells) : -1;
        const pct = Math.round((inTarget / total) * 100);

        const row = document.createElement('div');
        row.className = 'game-player-row';
        if (!isFinished && player === snap.currentPlayer) {
            row.classList.add('current');
        }
        row.style.setProperty('--player-color', color);

        const top = document.createElement('div');
        top.className = 'game-row-top';

        const ident = document.createElement('div');
        ident.className = 'player-ident';
        const orb = document.createElement('span');
        orb.className = 'player-orb';
        orb.style.background = color;
        orb.style.boxShadow = `0 0 10px ${color}`;
        const name = document.createElement('span');
        name.textContent = playerLabel(player);
        ident.append(orb, name);

        const tag = document.createElement('span');
        tag.className = `role-tag${bot ? ' bot' : ''}`;
        tag.textContent = bot ? bot : 'Человек';
        top.append(ident, tag);

        const track = document.createElement('div');
        track.className = 'progress-track';
        const fill = document.createElement('div');
        fill.className = 'progress-fill';
        fill.style.width = `${pct}%`;
        fill.style.background = color;
        fill.style.boxShadow = `0 0 8px ${color}`;
        track.appendChild(fill);

        const label = document.createElement('div');
        label.className = 'progress-label';
        const rayLabel = rayIdx >= 0 ? `луч ${RAY_LABELS[rayIdx]} · ` : '';
        label.textContent = `${rayLabel}в цели ${inTarget} / ${total}`;

        row.append(top, track, label);
        el.gamePlayersList.appendChild(row);
    }
}

function renderWinnerBanner(displayedSnap = getDisplayedSnapshot()) {
    const winner = displayedSnap?.winner;
    if (!winner) {
        el.winnerBanner.classList.add('hidden');
        return;
    }
    const color = state.colors[winner] || '#a5d8ff';
    const bot = displayedSnap.bots?.[winner] || null;
    el.winnerSwatch.style.background = color;
    el.winnerSwatch.style.boxShadow = `0 0 18px ${color}`;
    el.winnerTitle.textContent = `Победа: ${playerLabel(winner)}`;
    el.winnerSub.textContent = roleText(bot);
    el.winnerBanner.classList.remove('hidden');
}

function updateStageHint(gs = null) {
    if (state.mode === 'setup') {
        const missing = state.setup.players.filter((p) => p.rayIndex === null).length;
        if (missing > 0) {
            const active = state.setup.players.find((p) => p.id === state.setup.activePlayerId);
            el.stageHint.textContent = `Кликни по свободному лучу для ${playerLabel(active.id)} (осталось ${missing})`;
        } else {
            el.stageHint.textContent = 'Все углы назначены · клик по лучу переключает роль';
        }
        return;
    }

    if (!gs) return;
    if (state.previewIndex !== null) {
        el.stageHint.textContent = 'Режим просмотра · «Переместиться» откатит партию, Esc — к текущему';
    } else if (gs.snapshot.winner) {
        el.stageHint.textContent = 'Партия завершена';
    } else if (!gs.canInteract) {
        const bot = gs.snapshot.bots?.[gs.snapshot.currentPlayer];
        el.stageHint.textContent = bot ? `Ходит ${bot}…` : 'Ожидание ответа сервера…';
    } else if (gs.selectedKey) {
        el.stageHint.textContent = 'Выбери лунку для хода или кликни мимо';
    } else {
        el.stageHint.textContent = 'Выбери фишку текущего игрока';
    }
}

function enterSetupMode() {
    resetSnapshotQueue();
    resetHistory();
    state.awaitingInitialSnapshot = false;
    state.mode = 'setup';
    state.selectedKey = null;
    state.movePending = false;
    el.workspace.classList.remove('has-history');
    el.historyRail.classList.add('hidden');
    el.previewPill.classList.add('hidden');
    el.setupPanel.classList.remove('hidden');
    el.gamePanel.classList.add('hidden');
    el.btnBackSetup.classList.add('hidden');
    el.btnExport.classList.add('hidden');
    el.winnerBanner.classList.add('hidden');
    el.modeSubtitle.textContent = 'Настройка партии';
    syncSetupView();
}

function syncSetupView() {
    state.geometry = buildBoardGeometry(state.setup.radius);

    for (const btn of el.sizeSelector.querySelectorAll('.seg-btn')) {
        btn.classList.toggle('active', Number(btn.dataset.radius) === state.setup.radius);
    }
    for (const btn of el.countSelector.querySelectorAll('.seg-btn')) {
        btn.classList.toggle('active', Number(btn.dataset.count) === state.setup.count);
    }

    renderSetupPlayersList();
    renderer.setSetupState(state.geometry, state.setup);
    updateStartButtonState();
    updateStageHint();
}

function updateStartButtonState() {
    const allAssigned = state.setup.players.every((p) => p.rayIndex !== null);
    el.btnStartGame.disabled = !state.wsConnected || !allAssigned;
    if (!state.wsConnected) {
        el.btnStartGame.textContent = 'Нет подключения к WebSocket';
    } else if (!allAssigned) {
        el.btnStartGame.textContent = 'Назначь все углы на звезде';
    } else {
        el.btnStartGame.textContent = 'Начать партию';
    }
}

function renderSetupPlayersList() {
    const usedColors = new Map();
    for (const p of state.setup.players) {
        usedColors.set(p.color, p.id);
    }

    el.setupPlayersList.innerHTML = '';
    for (const player of state.setup.players) {
        const card = document.createElement('div');
        card.className = 'setup-player-card';
        if (player.id === state.setup.activePlayerId) card.classList.add('active');
        if (player.rayIndex === null) card.classList.add('unassigned');
        card.style.setProperty('--player-color', player.color);

        card.addEventListener('click', () => {
            state.setup.activePlayerId = player.id;
            syncSetupView();
        });

        const top = document.createElement('div');
        top.className = 'setup-card-top';

        const ident = document.createElement('div');
        ident.className = 'player-ident';
        const orb = document.createElement('span');
        orb.className = 'player-orb';
        orb.style.background = player.color;
        orb.style.boxShadow = `0 0 10px ${player.color}`;
        const label = document.createElement('span');
        label.textContent = playerLabel(player.id);
        ident.append(orb, label);

        const rayPill = document.createElement('span');
        rayPill.className = `ray-pill${player.rayIndex !== null ? ' assigned' : ''}`;
        rayPill.textContent = player.rayIndex !== null ? `Луч: ${RAY_LABELS[player.rayIndex]}` : 'Выбери луч';
        top.append(ident, rayPill);

        const controls = document.createElement('div');
        controls.className = 'setup-card-controls';

        const swatches = document.createElement('div');
        swatches.className = 'swatches';
        for (const color of PALETTE) {
            const sBtn = document.createElement('button');
            sBtn.type = 'button';
            sBtn.className = 'swatch-btn';
            sBtn.style.background = color;
            sBtn.style.boxShadow = player.color === color ? `0 0 10px ${color}` : 'none';
            if (player.color === color) sBtn.classList.add('selected');
            else if (usedColors.has(color) && usedColors.get(color) !== player.id) {
                sBtn.classList.add('taken');
            }
            sBtn.addEventListener('click', (e) => {
                e.stopPropagation();
                // Swap colors if another player already uses it.
                const other = state.setup.players.find((p) => p.id !== player.id && p.color === color);
                if (other) {
                    other.color = player.color;
                }
                player.color = color;
                state.colors[player.id] = color;
                if (other) state.colors[other.id] = other.color;
                saveColors(state.colors);
                syncSetupView();
            });
            swatches.appendChild(sBtn);
        }

        const roleSelect = document.createElement('select');
        roleSelect.className = 'role-select';
        for (const opt of ROLE_CYCLE) {
            const o = document.createElement('option');
            o.value = opt || '';
            o.textContent = opt || 'Человек';
            if ((player.bot || '') === (opt || '')) o.selected = true;
            roleSelect.appendChild(o);
        }
        roleSelect.addEventListener('click', (e) => e.stopPropagation());
        roleSelect.addEventListener('change', (e) => {
            e.stopPropagation();
            player.bot = roleSelect.value || null;
            syncSetupView();
        });

        controls.append(swatches, roleSelect);
        card.append(top, controls);
        el.setupPlayersList.appendChild(card);
    }
}

function handleRayClick(rayIndex) {
    const owner = state.setup.players.find((p) => p.rayIndex === rayIndex);
    if (owner) {
        const idx = ROLE_CYCLE.indexOf(owner.bot);
        owner.bot = ROLE_CYCLE[(idx + 1) % ROLE_CYCLE.length];
        state.setup.activePlayerId = owner.id;
        syncSetupView();
        return;
    }

    const active = state.setup.players.find((p) => p.id === state.setup.activePlayerId);
    if (!active) return;

    active.rayIndex = rayIndex;

    const nextUnassigned = state.setup.players.find((p) => p.rayIndex === null);
    if (nextUnassigned) {
        state.setup.activePlayerId = nextUnassigned.id;
    }
    syncSetupView();
}

function buildInitialSnapshotPayload() {
    const geometry = buildBoardGeometry(state.setup.radius);
    const turnOrder = [];
    const playersSetups = {};
    const playerToCells = {};
    const bots = {};

    for (const p of state.setup.players) {
        if (p.rayIndex === null) {
            throw new Error(`Не выбран угол для ${playerLabel(p.id)}`);
        }
        const cells = geometry.rays[p.rayIndex].map((c) => ({ x: c.x, y: c.y }));
        const targetCells = geometry.rays[mirrorRay(p.rayIndex)].map((c) => ({ x: c.x, y: c.y }));

        turnOrder.push(p.id);
        playersSetups[p.id] = { cells, targetCells };
        playerToCells[p.id] = cells;
        state.colors[p.id] = p.color;
        if (p.bot) {
            bots[p.id] = p.bot;
        }
    }
    saveColors(state.colors);

    return {
        hexagonRadius: state.setup.radius,
        currentPlayer: turnOrder[0],
        turnOrder,
        bots,
        playersSetups,
        playerToCells,
        availablePaths: null,
        winner: null,
    };
}

async function startSnapshot(payload) {
    if (!state.wsConnected) {
        showToast('Сначала дождитесь подключения WebSocket');
        return;
    }
    resetSnapshotQueue();
    resetHistory();
    state.pendingInitialPayload = payload;
    state.awaitingInitialSnapshot = true;
    state.snapshot = null;
    el.btnStartGame.disabled = true;
    try {
        const res = await fetch('/start/snapshot', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload),
        });
        if (!res.ok) {
            state.awaitingInitialSnapshot = false;
            const err = await res.json().catch(() => ({ error: `HTTP ${res.status}` }));
            showToast(formatError(err.error));
            updateStartButtonState();
            return;
        }
        state.lastSnapshotPayload = payload;
    } catch {
        state.awaitingInitialSnapshot = false;
        showToast('Не удалось связаться с сервером');
        updateStartButtonState();
    }
}

async function handleCellClick(cell) {
    if (!state.snapshot || state.previewIndex !== null) return;
    const gs = buildGameDerivedState(state.snapshot);
    if (!gs.canInteract) return;

    if (!cell) {
        state.selectedKey = null;
        syncGameView(null);
        return;
    }

    const key = cellKey(cell);

    if (state.selectedKey && gs.selectedTargets.has(key)) {
        const srcCell = state.geometry.cellMap.get(state.selectedKey);
        await submitMove(srcCell, cell);
        return;
    }

    if (gs.selectableKeys.has(key)) {
        state.selectedKey = state.selectedKey === key ? null : key;
        syncGameView(null);
        return;
    }

    if (state.selectedKey) {
        state.selectedKey = null;
        syncGameView(null);
    }
}

async function submitMove(src, trg) {
    state.movePending = true;
    syncGameView(null);

    try {
        const res = await fetch('/move', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                src: { x: src.x, y: src.y },
                trg: { x: trg.x, y: trg.y },
            }),
        });
        if (!res.ok) {
            const err = await res.json().catch(() => ({ error: `HTTP ${res.status}` }));
            showToast(formatError(err.error));
            state.movePending = false;
            syncGameView(null);
            return;
        }
        const data = await res.json().catch(() => null);
        if (data && data.winner && state.snapshot) {
            state.snapshot = { ...state.snapshot, winner: data.winner };
        }
        state.selectedKey = null;
    } catch {
        showToast('Ошибка отправки хода');
    } finally {
        if (state.movePending) {
            state.movePending = false;
            if (state.snapshot) {
                syncGameView(null);
            }
        }
    }
}

function bindUiEvents() {
    el.sizeSelector.addEventListener('click', (e) => {
        const btn = e.target.closest('.seg-btn');
        if (!btn) return;
        state.setup.radius = Number(btn.dataset.radius);
        syncSetupView();
    });

    el.countSelector.addEventListener('click', (e) => {
        const btn = e.target.closest('.seg-btn');
        if (!btn) return;
        const count = Number(btn.dataset.count);
        initSetupPlayers(count, false);
        syncSetupView();
    });

    el.btnResetAngles.addEventListener('click', () => {
        for (const p of state.setup.players) p.rayIndex = null;
        state.setup.activePlayerId = state.setup.players[0].id;
        syncSetupView();
    });

    el.btnDefaultAngles.addEventListener('click', () => {
        initSetupPlayers(state.setup.count, false);
        syncSetupView();
    });

    el.btnStartGame.addEventListener('click', () => {
        let payload;
        try {
            payload = buildInitialSnapshotPayload();
        } catch (err) {
            showToast(err.message);
            return;
        }
        startSnapshot(payload);
    });

    el.btnBackSetup.addEventListener('click', () => enterSetupMode());
    el.btnWinnerSetup.addEventListener('click', () => enterSetupMode());
    el.btnHistoryLive.addEventListener('click', () => selectHistoryIndex(state.history.length - 1));
    el.btnRollback.addEventListener('click', () => rollbackToPreview());

    window.addEventListener('keydown', (e) => {
        if (!HISTORY_RAIL_ENABLED || state.mode !== 'game' || state.history.length <= 1) return;
        const tag = document.activeElement?.tagName;
        if (tag === 'INPUT' || tag === 'SELECT' || tag === 'TEXTAREA') return;

        const liveIndex = state.history.length - 1;
        if (e.key === 'Escape' && state.previewIndex !== null) {
            selectHistoryIndex(liveIndex);
        } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            const cur = state.previewIndex ?? liveIndex;
            if (cur > 0) selectHistoryIndex(cur - 1);
        } else if (e.key === 'ArrowDown' && state.previewIndex !== null) {
            e.preventDefault();
            if (state.previewIndex < liveIndex) selectHistoryIndex(state.previewIndex + 1);
        }
    });

    el.btnRematch.addEventListener('click', () => {
        if (state.lastSnapshotPayload) {
            startSnapshot(state.lastSnapshotPayload);
        } else {
            enterSetupMode();
        }
    });

    el.btnExport.addEventListener('click', () => {
        if (!state.snapshot) return;
        const blob = new Blob([JSON.stringify(state.snapshot, null, 2)], { type: 'application/json' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `chinese-checkers-r${state.snapshot.hexagonRadius}.json`;
        a.click();
        URL.revokeObjectURL(url);
    });

    el.btnImport.addEventListener('click', () => {
        el.importFile.value = '';
        el.importFile.click();
    });

    el.importFile.addEventListener('change', async () => {
        const file = el.importFile.files?.[0];
        if (!file) return;
        try {
            const text = await file.text();
            const parsed = JSON.parse(text);
            if (!parsed || !parsed.playerToCells || !parsed.currentPlayer) {
                showToast('Неверный формат файла Snapshot');
                return;
            }
            if (!('availablePaths' in parsed)) {
                parsed.availablePaths = null;
            }
            await startSnapshot(parsed);
        } catch {
            showToast('Не удалось прочитать JSON');
        }
    });

    el.ctrlGlowIntensity.addEventListener('input', () => {
        state.settings.glowIntensity = Number(el.ctrlGlowIntensity.value);
        syncSettingsUi();
        saveSettings(state.settings);
    });

    el.ctrlGlowSpeed.addEventListener('input', () => {
        state.settings.glowSpeed = Number(el.ctrlGlowSpeed.value);
        syncSettingsUi();
        saveSettings(state.settings);
    });

    el.ctrlBotDelay.addEventListener('input', () => {
        state.settings.botDelayMs = Number(el.ctrlBotDelay.value);
        syncSettingsUi();
        saveSettings(state.settings);
    });

    el.ctrlBotDelayNum.addEventListener('input', () => {
        if (el.ctrlBotDelayNum.value === '') return;
        const val = Math.max(0, Math.min(5000, Number(el.ctrlBotDelayNum.value) || 0));
        state.settings.botDelayMs = val;
        el.ctrlBotDelay.value = String(Math.min(2000, val));
        saveSettings(state.settings);
    });

    el.ctrlBotDelayNum.addEventListener('blur', () => {
        const val = Math.max(0, Math.min(5000, Number(el.ctrlBotDelayNum.value) || 0));
        state.settings.botDelayMs = val;
        syncSettingsUi();
        saveSettings(state.settings);
    });
}

function syncSettingsUi() {
    el.ctrlGlowIntensity.value = String(state.settings.glowIntensity);
    el.valGlowIntensity.textContent = `${state.settings.glowIntensity.toFixed(2).replace(/\.?0+$/, '')}x`;

    el.ctrlGlowSpeed.value = String(state.settings.glowSpeed);
    el.valGlowSpeed.textContent = `${state.settings.glowSpeed.toFixed(2).replace(/\.?0+$/, '')}x`;

    el.ctrlBotDelay.value = String(Math.min(2000, state.settings.botDelayMs));
    el.ctrlBotDelayNum.value = String(state.settings.botDelayMs);

    renderer.setGlowSettings({
        intensity: state.settings.glowIntensity,
        speed: state.settings.glowSpeed,
    });
}

// Bootstrap.
initSetupPlayers(2, false);
syncSettingsUi();
bindUiEvents();
syncSetupView();
connectWebSocket();
