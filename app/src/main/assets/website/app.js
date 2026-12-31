(function () {
  "use strict";

  const GAME_URL = "https://ais-pre-n252x4hmtarjhf34lg65ma-297842788638.asia-northeast1.run.app";

  const TRAILS = {
    sunburst: { name: "Sunburst Ridge", startGap: 320, escapeGap: 900, curveAmp: 1.0, curveFreq: 1.3, rampKm: 3.2 },
    crimson: { name: "Crimson Canyons", startGap: 390, escapeGap: 940, curveAmp: 1.35, curveFreq: 1.6, rampKm: 2.55 },
    mirage: { name: "Mirage Dunes", startGap: 450, escapeGap: 980, curveAmp: 1.65, curveFreq: 1.9, rampKm: 2.1 },
  };

  const FOX_BASE = 10;
  const FOX_NITRO = 85;
  const OSTRICH_MIN = 20;
  const OSTRICH_MAX = 80;
  const OSTRICH_BOOST = 105;
  const CATCH_GAP = 30;
  const DISPLAY_TIME_SCALE = 36;
  const GAP_SCALE = 0.08;
  const VISIBLE_KM = 0.52;

  // Safe localStorage wrapper for restricted WebView contexts
  function loadBestTime(trailKey) {
    try {
      const val = window.localStorage.getItem("dune_chase_best_" + trailKey);
      return val ? parseFloat(val) : null;
    } catch (_) {
      return null;
    }
  }
  function saveBestTime(trailKey, sec) {
    try {
      const prev = loadBestTime(trailKey);
      if (prev === null || sec < prev) {
        window.localStorage.setItem("dune_chase_best_" + trailKey, sec.toFixed(1));
        return true;
      }
    } catch (_) {
      // Ignore storage failures
    }
    return false;
  }

  // Copy link button
  const copyLinkBtn = document.getElementById("copyLinkBtn");
  const copyStatus = document.getElementById("copyStatus");
  if (copyLinkBtn && copyStatus) {
    copyLinkBtn.addEventListener("click", function () {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(GAME_URL).then(
          function () {
            copyStatus.textContent = "Game link copied: " + GAME_URL;
          },
          function () {
            copyStatus.textContent = GAME_URL;
          }
        );
      } else {
        copyStatus.textContent = GAME_URL;
      }
    });
  }

  // Nitro exchange calculator
  const calcCoins = document.getElementById("calcCoins");
  const calcDiamonds = document.getElementById("calcDiamonds");
  const calcCoinsVal = document.getElementById("calcCoinsVal");
  const calcDiamondsVal = document.getElementById("calcDiamondsVal");
  const calcTotalNitros = document.getElementById("calcTotalNitros");
  const calcBreakdown = document.getElementById("calcBreakdown");

  function updateCalculator() {
    if (!calcCoins || !calcDiamonds) return;
    const coins = parseInt(calcCoins.value, 10) || 0;
    const diamonds = parseInt(calcDiamonds.value, 10) || 0;
    const fromCoins = Math.floor(coins / 50);
    const coinsLeft = coins % 50;
    const fromDiamonds = Math.floor(diamonds / 20);
    const diamondsLeft = diamonds % 20;
    calcCoinsVal.textContent = String(coins);
    calcDiamondsVal.textContent = String(diamonds);
    calcTotalNitros.textContent = String(fromCoins + fromDiamonds);
    calcBreakdown.textContent =
      fromCoins + " from coins (" + coinsLeft + " left) · " +
      fromDiamonds + " from diamonds (" + diamondsLeft + " left)";
  }
  if (calcCoins) calcCoins.addEventListener("input", updateCalculator);
  if (calcDiamonds) calcDiamonds.addEventListener("input", updateCalculator);
  updateCalculator();

  // Playable Canvas Game
  const canvas = document.getElementById("gameCanvas");
  if (!canvas) return;
  const ctx = canvas.getContext("2d");

  const hudFoxSpeed = document.getElementById("hudFoxSpeed");
  const hudOstrichSpeed = document.getElementById("hudOstrichSpeed");
  const hudOstrichTag = document.getElementById("hudOstrichTag");
  const hudDist = document.getElementById("hudDist");
  const hudGap = document.getElementById("hudGap");
  const hudGapFill = document.getElementById("hudGapFill");
  const hudTrailLabel = document.getElementById("hudTrailLabel");
  const hudNextGate = document.getElementById("hudNextGate");
  const hudCoins = document.getElementById("hudCoins");
  const hudDiamonds = document.getElementById("hudDiamonds");
  const hudNitros = document.getElementById("hudNitros");
  const gameCallout = document.getElementById("gameCallout");
  const gameOverlay = document.getElementById("gameOverlay");
  const overlayTitle = document.getElementById("overlayTitle");
  const overlayDesc = document.getElementById("overlayDesc");
  const overlayBest = document.getElementById("overlayBest");
  const startGameBtn = document.getElementById("startGameBtn");
  const btnNitro = document.getElementById("btnNitro");
  const btnTradeCoins = document.getElementById("btnTradeCoins");
  const btnTradeDiamonds = document.getElementById("btnTradeDiamonds");
  const btnLeft = document.getElementById("btnLeft");
  const btnRight = document.getElementById("btnRight");
  const trailCards = Array.prototype.slice.call(document.querySelectorAll(".trail-card"));

  const state = {
    trailKey: "sunburst",
    running: false,
    distKm: 0,
    elapsed: 0,
    laneX: 0,
    targetLaneX: 0,
    foxSpeed: FOX_BASE,
    ostrichSpeed: OSTRICH_MIN,
    gap: TRAILS.sunburst.startGap,
    coins: 0,
    diamonds: 0,
    nitros: 0,
    nitroTimer: 0,
    ostrichBoostTimer: 0,
    nextGate: 1,
    nextOstrichBoost: 1,
    nextCoin: 1,
    nextDiamond: 1,
    nextRockKm: 0.3,
    stumbleTimer: 0,
    frameTime: 0,
    stride: 0,
    calloutText: "",
    calloutTone: "",
    calloutTimer: 0,
    props: [],
    keys: { left: false, right: false },
  };

  function showCallout(text, tone, sec) {
    state.calloutText = text;
    state.calloutTone = tone || "";
    state.calloutTimer = sec || 1.3;
    gameCallout.textContent = text;
    gameCallout.className = "game-callout" + (tone ? " " + tone : "");
  }

  function curveAt(d) {
    const t = TRAILS[state.trailKey];
    return (
      Math.sin(d * 3.1 * t.curveFreq) +
      0.5 * Math.sin(d * 6.2 * t.curveFreq + 1.0)
    ) * 0.62 * t.curveAmp;
  }

  function ostrichLaneAt(d) {
    const t = TRAILS[state.trailKey];
    const v = curveAt(d) * 0.22 + 0.4 * Math.sin(d * 5.0 * t.curveFreq + 0.5);
    return Math.max(-0.62, Math.min(0.62, v));
  }

  function spawnAhead() {
    const limit = state.distKm + VISIBLE_KM + 0.3;
    while (state.nextCoin * 0.1 <= limit) {
      const d = state.nextCoin * 0.1;
      state.props.push({ d: d, lane: ostrichLaneAt(d), kind: "coin", hit: false });
      state.nextCoin++;
    }
    while (state.nextDiamond * 0.5 <= limit) {
      const d = state.nextDiamond * 0.5;
      state.props.push({ d: d, lane: Math.max(-0.7, Math.min(0.7, ostrichLaneAt(d) + 0.22)), kind: "diamond", hit: false });
      state.nextDiamond++;
    }
    while (state.nextRockKm < limit) {
      state.nextRockKm += 0.16 + Math.random() * 0.16;
      const side = Math.random() < 0.5 ? -1 : 1;
      state.props.push({ d: state.nextRockKm, lane: side * (0.28 + Math.random() * 0.5), kind: "rock", hit: false });
    }
  }

  function resetGame(startNow) {
    const t = TRAILS[state.trailKey];
    state.running = !!startNow;
    state.distKm = 0;
    state.elapsed = 0;
    state.laneX = 0;
    state.targetLaneX = 0;
    state.foxSpeed = FOX_BASE;
    state.ostrichSpeed = OSTRICH_MIN;
    state.gap = t.startGap;
    state.coins = 0;
    state.diamonds = 0;
    state.nitros = 0;
    state.nitroTimer = 0;
    state.ostrichBoostTimer = 0;
    state.nextGate = 1;
    state.nextOstrichBoost = 1;
    state.nextCoin = 1;
    state.nextDiamond = 1;
    state.nextRockKm = 0.28;
    state.stumbleTimer = 0;
    state.calloutTimer = 0;
    state.props = [];
    spawnAhead();
    gameCallout.classList.add("hidden");
    hudTrailLabel.textContent = t.name;
    const best = loadBestTime(state.trailKey);
    overlayBest.textContent = best !== null ? "Best catch on " + t.name + ": " + best.toFixed(1) + "s" : "";
    if (startNow) {
      gameOverlay.classList.add("hidden");
    } else {
      gameOverlay.classList.remove("hidden");
    }
    updateHud();
  }

  function fireNitro() {
    if (!state.running || state.nitros <= 0 || state.nitroTimer > 0) return;
    state.nitros--;
    state.nitroTimer = 3.9;
    state.stumbleTimer = 0;
    showCallout("NITRO BOOST! 85 KM/H", "cyan", 1.5);
  }

  function tradeCoins() {
    if (state.coins >= 50 && state.nitros < 5) {
      state.coins -= 50;
      state.nitros++;
      showCallout("50 COINS → +1 NITRO!", "cyan", 1.2);
      updateHud();
    }
  }

  function tradeDiamonds() {
    if (state.diamonds >= 20 && state.nitros < 5) {
      state.diamonds -= 20;
      state.nitros++;
      showCallout("20 DIAMONDS → +1 NITRO!", "cyan", 1.2);
      updateHud();
    }
  }

  function updateHud() {
    const t = TRAILS[state.trailKey];
    hudFoxSpeed.textContent = String(Math.round(state.foxSpeed));
    hudOstrichSpeed.textContent = String(Math.round(state.ostrichSpeed));
    hudDist.textContent = state.distKm.toFixed(2) + " KM";
    hudGap.textContent = Math.round(state.gap) + "M";
    const closeness = Math.max(0, Math.min(1, 1 - (state.gap - CATCH_GAP) / (t.escapeGap - CATCH_GAP)));
    hudGapFill.style.width = (closeness * 100).toFixed(1) + "%";
    const distToGate = Math.max(0, state.nextGate * 2 - state.distKm);
    hudNextGate.textContent = state.nitros >= 5 ? "NITRO FULL" : "NITRO " + distToGate.toFixed(1) + " KM";
    hudCoins.textContent = String(state.coins);
    hudDiamonds.textContent = String(state.diamonds);
    hudNitros.textContent = String(state.nitros);

    hudOstrichTag.textContent = state.ostrichBoostTimer > 0 ? "BOOST!" : "OSTRICH";
    hudFoxSpeed.parentElement.classList.toggle("hot", state.nitroTimer > 0);
    hudOstrichSpeed.parentElement.classList.toggle("boost", state.ostrichBoostTimer > 0);

    btnNitro.disabled = !state.running || state.nitros <= 0 || state.nitroTimer > 0;
    btnNitro.classList.toggle("active", state.nitroTimer > 0);
    btnNitro.textContent = state.nitroTimer > 0 ? "⚡ BOOSTING" : "⚡ NITRO (" + state.nitros + ")";
    btnTradeCoins.disabled = state.coins < 50 || state.nitros >= 5;
    btnTradeDiamonds.disabled = state.diamonds < 20 || state.nitros >= 5;
  }

  function stepSim(dt) {
    state.frameTime += dt;
    if (!state.running) return;
    const t = TRAILS[state.trailKey];
    state.elapsed += dt;

    if (state.keys.left) state.targetLaneX -= dt * 2.2;
    if (state.keys.right) state.targetLaneX += dt * 2.2;
    state.targetLaneX = Math.max(-1.15, Math.min(1.15, state.targetLaneX));
    state.laneX += (state.targetLaneX - state.laneX) * Math.min(1, dt * 10);

    if (state.nitroTimer > 0) state.nitroTimer = Math.max(0, state.nitroTimer - dt);
    if (state.ostrichBoostTimer > 0) state.ostrichBoostTimer = Math.max(0, state.ostrichBoostTimer - dt);
    if (state.stumbleTimer > 0) state.stumbleTimer = Math.max(0, state.stumbleTimer - dt);
    if (state.calloutTimer > 0) {
      state.calloutTimer -= dt;
      if (state.calloutTimer <= 0) gameCallout.classList.add("hidden");
    }

    const ostrichDist = state.distKm + state.gap / 1000;
    if (ostrichDist >= state.nextOstrichBoost * 5) {
      state.nextOstrichBoost++;
      state.ostrichBoostTimer = 3.2;
      showCallout("OSTRICH TURBO BOOST! 105 KM/H", "red", 1.7);
    }

    const ramp = Math.max(0, Math.min(1, state.distKm / t.rampKm));
    const targetOstrich = state.ostrichBoostTimer > 0
      ? OSTRICH_BOOST
      : OSTRICH_MIN + (OSTRICH_MAX - OSTRICH_MIN) * ramp;
    state.ostrichSpeed += (targetOstrich - state.ostrichSpeed) * Math.min(1, dt * 5);

    const targetFox = state.nitroTimer > 0 ? FOX_NITRO : (state.stumbleTimer > 0 ? 5 : FOX_BASE);
    state.foxSpeed += (targetFox - state.foxSpeed) * Math.min(1, dt * 8);

    const factor = DISPLAY_TIME_SCALE / 3600;
    state.distKm += state.foxSpeed * factor * dt;
    const net = state.foxSpeed - state.ostrichSpeed;
    const bonus = (state.nitroTimer > 0 && net > 0) ? 4.2 : 1.0;
    state.gap = Math.max(0, state.gap - net * factor * 1000 * GAP_SCALE * bonus * dt);
    state.stride += dt * (state.foxSpeed + 22) * 0.25;

    if (state.distKm >= state.nextGate * 2) {
      state.nextGate++;
      if (state.nitros < 5) state.nitros++;
      showCallout("2 KM GATE — NITRO +1!", "cyan", 1.6);
    }

    for (let i = 0; i < state.props.length; i++) {
      const p = state.props[i];
      if (p.hit) continue;
      const dz = p.d - state.distKm;
      if (dz >= -0.02 && dz <= 0.026) {
        const hitW = p.kind === "rock" ? 0.24 : 0.45;
        if (Math.abs(state.laneX - p.lane) <= hitW) {
          p.hit = true;
          if (p.kind === "coin") {
            state.coins++;
            showCallout("+1 COIN", "", 0.65);
          } else if (p.kind === "diamond") {
            state.diamonds++;
            showCallout("+1 DIAMOND", "cyan", 0.9);
          } else if (state.nitroTimer <= 0) {
            state.stumbleTimer = 0.6;
            showCallout("STUMBLED!", "red", 0.85);
          }
        }
      }
    }

    spawnAhead();
    state.props = state.props.filter(function (p) { return p.d >= state.distKm - 0.04; });

    if (state.gap <= CATCH_GAP) {
      state.running = false;
      const isBest = saveBestTime(state.trailKey, state.elapsed);
      overlayTitle.textContent = "Prey Caught!";
      overlayDesc.textContent = "Caught in " + state.elapsed.toFixed(1) + "s over " + state.distKm.toFixed(2) + " km.";
      overlayBest.textContent = isBest ? "New Best Time on " + t.name + "!" : "";
      startGameBtn.textContent = "Hunt Again";
      gameOverlay.classList.remove("hidden");
    } else if (state.gap >= t.escapeGap) {
      state.running = false;
      overlayTitle.textContent = "Ostrich Escaped!";
      overlayDesc.textContent = "It vanished past the sunlit dunes. Grab Nitro sooner next run!";
      startGameBtn.textContent = "Try Again";
      gameOverlay.classList.remove("hidden");
    }

    updateHud();
  }

  function render() {
    const w = canvas.width;
    const h = canvas.height;
    const horizonY = h * 0.41;

    // Sky
    const sky = ctx.createLinearGradient(0, 0, 0, horizonY);
    sky.addColorStop(0, "#237bb5");
    sky.addColorStop(0.6, "#78c6dc");
    sky.addColorStop(1, "#ffe5a3");
    ctx.fillStyle = sky;
    ctx.fillRect(0, 0, w, horizonY + 4);

    // Sun & glow
    const sunX = w * 0.74;
    const sunY = h * 0.16;
    const sunGlow = ctx.createRadialGradient(sunX, sunY, 12, sunX, sunY, 160);
    sunGlow.addColorStop(0, "#fffbe0");
    sunGlow.addColorStop(0.35, "rgba(255, 224, 130, 0.55)");
    sunGlow.addColorStop(1, "rgba(255, 224, 130, 0)");
    ctx.fillStyle = sunGlow;
    ctx.beginPath();
    ctx.arc(sunX, sunY, 160, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = "#fff8d2";
    ctx.beginPath();
    ctx.arc(sunX, sunY, 34, 0, Math.PI * 2);
    ctx.fill();

    // Far mesas
    ctx.fillStyle = "#c97a49";
    ctx.beginPath();
    ctx.moveTo(0, horizonY);
    ctx.lineTo(w * 0.12, horizonY - 38);
    ctx.lineTo(w * 0.28, horizonY - 38);
    ctx.lineTo(w * 0.36, horizonY - 12);
    ctx.lineTo(w * 0.58, horizonY - 46);
    ctx.lineTo(w * 0.72, horizonY - 46);
    ctx.lineTo(w * 0.82, horizonY - 14);
    ctx.lineTo(w, horizonY - 26);
    ctx.lineTo(w, horizonY);
    ctx.closePath();
    ctx.fill();

    // Curved black asphalt road slices (reusable typed arrays)
    const slices = 38;
    const dz = VISIBLE_KM / slices;
    const camY = h * 1.04;
    const perspK = 0.095;
    const minP = 1 / (1 + VISIBLE_KM / perspK);
    if (!render._ys || render._ys.length !== slices + 1) {
      render._ys = new Float32Array(slices + 1);
      render._hws = new Float32Array(slices + 1);
      render._cxs = new Float32Array(slices + 1);
    }
    const ys = render._ys;
    const hws = render._hws;
    const cxs = render._cxs;
    let slope = 0;
    let offset = 0;

    for (let i = 0; i <= slices; i++) {
      const z = i * dz;
      const p = 1 / (1 + z / perspK);
      const pn = Math.max(0, Math.min(1, (p - minP) / (1 - minP)));
      ys[i] = horizonY + (camY - horizonY) * pn;
      hws[i] = w * (0.04 + 0.48 * pn);
      slope += curveAt(state.distKm + z) * dz;
      offset += slope * dz * 3.8;
      cxs[i] = w * 0.5 - state.laneX * w * 0.11 + offset * w * 0.42;
    }

    for (let i = slices - 1; i >= 0; i--) {
      const yF = ys[i + 1];
      const yN = ys[i];
      const cxF = cxs[i + 1];
      const cxN = cxs[i];
      const hwF = hws[i + 1];
      const hwN = hws[i];
      const alt = (Math.floor((state.distKm + i * dz) / 0.024) & 1) === 0;

      ctx.fillStyle = alt ? "#efbf73" : "#e3ab5d";
      ctx.fillRect(0, yF - 1, w, yN - yF + 2);

      // Shoulder
      ctx.fillStyle = alt ? "#45403d" : "#34302e";
      ctx.beginPath();
      ctx.moveTo(cxF - hwF * 1.16, yF);
      ctx.lineTo(cxF + hwF * 1.16, yF);
      ctx.lineTo(cxN + hwN * 1.16, yN + 1);
      ctx.lineTo(cxN - hwN * 1.16, yN + 1);
      ctx.closePath();
      ctx.fill();

      // Black asphalt highway
      ctx.fillStyle = alt ? "#26282e" : "#17181c";
      ctx.beginPath();
      ctx.moveTo(cxF - hwF, yF);
      ctx.lineTo(cxF + hwF, yF);
      ctx.lineTo(cxN + hwN, yN + 1);
      ctx.lineTo(cxN - hwN, yN + 1);
      ctx.closePath();
      ctx.fill();

      // Yellow-gold dashes
      if (alt) {
        ctx.fillStyle = "rgba(255, 224, 130, 0.92)";
        ctx.beginPath();
        ctx.moveTo(cxF - hwF * 0.045, yF);
        ctx.lineTo(cxF + hwF * 0.045, yF);
        ctx.lineTo(cxN + hwN * 0.045, yN + 1);
        ctx.lineTo(cxN - hwN * 0.045, yN + 1);
        ctx.closePath();
        ctx.fill();
      }
    }

    function project(distKm, lane) {
      const relZ = distKm - state.distKm;
      if (relZ < 0.008 || relZ > VISIBLE_KM) return null;
      const idxF = relZ / dz;
      const idx = Math.max(0, Math.min(slices - 1, Math.floor(idxF)));
      const frac = idxF - idx;
      const y = ys[idx] + (ys[idx + 1] - ys[idx]) * frac;
      const cx = cxs[idx] + (cxs[idx + 1] - cxs[idx]) * frac;
      const hw = hws[idx] + (hws[idx + 1] - hws[idx]) * frac;
      const sc = Math.max(0.14, Math.min(1.25, (y - horizonY) / (camY - horizonY)));
      return { x: cx + lane * hw, y: y, s: sc };
    }

    // Draw props far to near
    const sorted = state.props.slice().sort(function (a, b) { return b.d - a.d; });
    for (let i = 0; i < sorted.length; i++) {
      const prop = sorted[i];
      if (prop.hit) continue;
      const pt = project(prop.d, prop.lane);
      if (!pt) continue;
      const s = pt.s;
      if (prop.kind === "coin") {
        const r = Math.max(16, 60 * s);
        const hover = Math.sin(state.frameTime * 6 + i) * 8 * s;
        ctx.fillStyle = "rgba(247, 201, 72, 0.32)";
        ctx.beginPath();
        ctx.arc(pt.x, pt.y - r - 6 * s + hover, r * 1.32, 0, Math.PI * 2);
        ctx.fill();
        ctx.fillStyle = "#f7c948";
        ctx.beginPath();
        ctx.arc(pt.x, pt.y - r - 6 * s + hover, r, 0, Math.PI * 2);
        ctx.fill();
      } else if (prop.kind === "diamond") {
        const rw = Math.max(18, 60 * s);
        const rh = Math.max(22, 78 * s);
        const cy = pt.y - rh - 8 * s + Math.sin(state.frameTime * 5) * 10 * s;
        ctx.fillStyle = "#00d2ff";
        ctx.strokeStyle = "#ffffff";
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.moveTo(pt.x, cy - rh);
        ctx.lineTo(pt.x + rw, cy);
        ctx.lineTo(pt.x, cy + rh);
        ctx.lineTo(pt.x - rw, cy);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      } else {
        ctx.fillStyle = "#a0512d";
        ctx.beginPath();
        ctx.moveTo(pt.x - 18 * s, pt.y);
        ctx.lineTo(pt.x - 12 * s, pt.y - 24 * s);
        ctx.lineTo(pt.x + 12 * s, pt.y - 20 * s);
        ctx.lineTo(pt.x + 18 * s, pt.y);
        ctx.closePath();
        ctx.fill();
      }
    }

    // 2 km Nitro Gate
    const gateDist = state.nextGate * 2;
    const gL = project(gateDist, -1.08);
    const gR = project(gateDist, 1.08);
    if (gL && gR) {
      const gh = 110 * gL.s;
      ctx.fillStyle = "#5c341d";
      ctx.fillRect(gL.x - 5, gL.y - gh, 10, gh);
      ctx.fillRect(gR.x - 5, gR.y - gh, 10, gh);
      ctx.fillStyle = "#00d2ff";
      ctx.fillRect(gL.x - 4, gL.y - gh, gR.x - gL.x + 8, Math.max(8, 22 * gL.s));
    }

    // Enlarged ostrich prey
    const ostRel = Math.max(0.03, Math.min(VISIBLE_KM - 0.01, state.gap / 1000));
    const ostPt = project(state.distKm + ostRel, ostrichLaneAt(state.distKm + ostRel));
    if (ostPt) {
      const os = Math.max(0.48, Math.min(2.15, ostPt.s * 1.95));
      const bob = Math.abs(Math.sin(state.stride * 1.4)) * 7 * os;
      if (state.ostrichBoostTimer > 0) {
        ctx.fillStyle = "rgba(255, 107, 43, 0.72)";
        ctx.beginPath();
        ctx.arc(ostPt.x, ostPt.y - 10 * os, 28 * os, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.fillStyle = "rgba(255, 244, 216, 0.8)";
      ctx.beginPath();
      ctx.arc(ostPt.x - 10 * os, ostPt.y - 4 * os, 10 * os, 0, Math.PI * 2);
      ctx.arc(ostPt.x + 12 * os, ostPt.y - 3 * os, 8 * os, 0, Math.PI * 2);
      ctx.fill();
      // Body + neck + head
      ctx.fillStyle = "#2b2a2f";
      ctx.beginPath();
      ctx.ellipse(ostPt.x, ostPt.y - 26 * os - bob, 19 * os, 14 * os, 0, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = "#d9a28c";
      ctx.fillRect(ostPt.x - 4 * os, ostPt.y - 62 * os - bob, 8 * os, 32 * os);
      ctx.beginPath();
      ctx.arc(ostPt.x, ostPt.y - 64 * os - bob, 9 * os, 0, Math.PI * 2);
      ctx.fill();
    }

    // Enlarged fox player in foreground
    const foxX = cxs[4] + state.laneX * hws[4];
    const foxY = h * 0.89;
    const fBob = Math.abs(Math.sin(state.stride)) * 6;
    ctx.save();
    ctx.translate(foxX, foxY);
    ctx.scale(1.32, 1.32);
    if (state.nitroTimer > 0) {
      ctx.fillStyle = "rgba(0, 210, 255, 0.72)";
      ctx.beginPath();
      ctx.moveTo(-24, -8);
      ctx.lineTo(0, 46);
      ctx.lineTo(24, -8);
      ctx.closePath();
      ctx.fill();
    }
    // Fox tail
    ctx.fillStyle = "#d95f27";
    ctx.beginPath();
    ctx.ellipse(Math.sin(state.stride) * 14, -12 - fBob, 14, 24, 0.15, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = "#fff5df";
    ctx.beginPath();
    ctx.arc(Math.sin(state.stride) * 16, 6 - fBob, 10, 0, Math.PI * 2);
    ctx.fill();
    // Fox body & ears
    ctx.fillStyle = "#d95f27";
    ctx.strokeStyle = "#2b160c";
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.ellipse(0, -38 - fBob, 26, 22, 0, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
    ctx.beginPath();
    ctx.arc(0, -64 - fBob, 19, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
    // Left & right fox ears
    ctx.beginPath();
    ctx.moveTo(-18, -70 - fBob);
    ctx.lineTo(-30, -102 - fBob);
    ctx.lineTo(-4, -78 - fBob);
    ctx.closePath();
    ctx.fill();
    ctx.stroke();
    ctx.beginPath();
    ctx.moveTo(18, -70 - fBob);
    ctx.lineTo(30, -102 - fBob);
    ctx.lineTo(4, -78 - fBob);
    ctx.closePath();
    ctx.fill();
    ctx.stroke();
    ctx.restore();
  }

  let lastTs = 0;
  function loop(ts) {
    if (!lastTs) lastTs = ts;
    const dt = Math.min(0.05, Math.max(0, (ts - lastTs) / 1000));
    lastTs = ts;
    stepSim(dt);
    render();
    window.requestAnimationFrame(loop);
  }

  // Controls
  startGameBtn.addEventListener("click", function () { resetGame(true); });
  btnNitro.addEventListener("click", fireNitro);
  btnTradeCoins.addEventListener("click", tradeCoins);
  btnTradeDiamonds.addEventListener("click", tradeDiamonds);

  btnLeft.addEventListener("pointerdown", function () { state.keys.left = true; });
  btnLeft.addEventListener("pointerup", function () { state.keys.left = false; });
  btnLeft.addEventListener("pointerleave", function () { state.keys.left = false; });
  btnRight.addEventListener("pointerdown", function () { state.keys.right = true; });
  btnRight.addEventListener("pointerup", function () { state.keys.right = false; });
  btnRight.addEventListener("pointerleave", function () { state.keys.right = false; });

  window.addEventListener("keydown", function (e) {
    if (e.key === "ArrowLeft" || e.key === "a" || e.key === "A") state.keys.left = true;
    if (e.key === "ArrowRight" || e.key === "d" || e.key === "D") state.keys.right = true;
    if (e.code === "Space" && state.running) {
      e.preventDefault();
      fireNitro();
    }
  });
  window.addEventListener("keyup", function (e) {
    if (e.key === "ArrowLeft" || e.key === "a" || e.key === "A") state.keys.left = false;
    if (e.key === "ArrowRight" || e.key === "d" || e.key === "D") state.keys.right = false;
  });

  // Pointer drag on canvas
  let dragging = false;
  let lastX = 0;
  canvas.addEventListener("pointerdown", function (e) {
    dragging = true;
    lastX = e.clientX;
  });
  window.addEventListener("pointermove", function (e) {
    if (!dragging || !state.running) return;
    const dx = e.clientX - lastX;
    lastX = e.clientX;
    state.targetLaneX = Math.max(-1.15, Math.min(1.15, state.targetLaneX + dx / (canvas.clientWidth * 0.42)));
  });
  window.addEventListener("pointerup", function () { dragging = false; });

  // Trail switcher cards
  trailCards.forEach(function (card) {
    card.addEventListener("click", function () {
      const key = card.getAttribute("data-trail");
      if (!key || !TRAILS[key]) return;
      state.trailKey = key;
      trailCards.forEach(function (c) {
        const active = c.getAttribute("data-trail") === key;
        c.classList.toggle("active", active);
        const cta = c.querySelector(".trail-cta");
        if (cta) cta.textContent = active ? "Selected in Demo" : "Load in Demo";
      });
      resetGame(false);
    });
  });

  resetGame(false);
  window.requestAnimationFrame(loop);
})();
