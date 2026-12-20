/* Strikers Dojo Tkd — Netlify Web Edition (Zero-build vanilla ES6) */

const ZONES = [
  { id: 'temple_left', name: 'Left Temple / Jaw', korean: 'Olgul Wi-Seon (L)', type: 'SCORING', pts: '+3 / +5 Spin', yaw: -48, x: -0.115, y: 0.77, z: 0.085, arc: 'HEAD_L', note: 'Unprotected by chest armor and exposed during wide front-leg cut kicks.', tip: 'Fake low to the body first to drop the guard, then whip a high Dollyo Chagi over the shoulder.' },
  { id: 'temple_right', name: 'Right Temple / Jaw', korean: 'Olgul Wi-Seon (R)', type: 'SCORING', pts: '+3 / +5 Spin', yaw: 48, x: 0.115, y: 0.77, z: 0.085, arc: 'HEAD_R', note: 'Open side against southpaw opponents or immediately after a wide rear kick.', tip: 'Score cleanly with instep contact on the headgear sensor.' },
  { id: 'head_crown', name: 'Crown / Forehead Line', korean: 'Olgul Jeong-Myeon', type: 'SCORING', pts: '+3 Head', yaw: 0, x: 0, y: 0.89, z: 0.04, arc: 'CROWN', note: 'Hard to shield when an opponent drops shoulders or ducks horizontal kicks.', tip: 'Chamber straight up and snap your heel down with Naeryo Chagi onto the crown.' },
  { id: 'chin_center', name: 'Jawline / Front Face', korean: 'Teok / Olgul', type: 'VULNERABILITY', pts: '+3 Open', yaw: 12, x: 0, y: 0.70, z: 0.135, arc: 'STRAIGHT', note: 'Wide open when opponents lean back with straight legs.', tip: 'Drive the ball of the foot upward quickly in closed stance.' },
  { id: 'solar_plexus', name: 'Solar Plexus (Center Hogu)', korean: 'Myeongchi / Momtong', type: 'SCORING', pts: '+2 / +4 Spin · +1 Punch', yaw: 0, x: 0, y: 0.30, z: 0.185, arc: 'STRAIGHT', note: 'Highest electronic Hogu sensor density and balance center.', tip: 'Stops forward pressure instantly with a timed Dwit Chagi or straight punch.' },
  { id: 'ribs_left', name: 'Left Floating Ribs', korean: 'Yeopguri (L)', type: 'SCORING', pts: '+2 / +4 Spin', yaw: -58, x: -0.20, y: 0.24, z: 0.115, arc: 'HOOK_L', note: 'Key flank over the spleen zone — opens whenever the lead arm swings high.', tip: 'Angle offline and snap Dollyo Chagi underneath the elbow.' },
  { id: 'ribs_right', name: 'Right Ribs / Liver Zone', korean: 'Yeopguri (R)', type: 'SCORING', pts: '+2 / +4 Spin', yaw: 58, x: 0.20, y: 0.24, z: 0.115, arc: 'HOOK_R', note: 'Prime open-side scoring flank with maximum Hogu pressure transfer.', tip: 'Pivot plant foot past 135° so your instep flattens cleanly on the sensor pad.' },
  { id: 'underarm_gap', name: 'Under-Arm Hogu Flank', korean: 'Gyeodeurangi Gap', type: 'VULNERABILITY', pts: 'Key Opening', yaw: 82, x: 0.24, y: 0.39, z: 0.04, arc: 'HOOK_R', note: 'Exposed when opponents repeatedly chamber their front leg for cut kicks.', tip: 'Step 30° offline during their chamber and slip your kick past the raised elbow.' },
  { id: 'rear_hogu_left', name: 'Back-Side Hogu Wrap (L)', korean: 'Deung-Yeop (L)', type: 'VULNERABILITY', pts: '+2 / +4 Spin', yaw: -135, x: -0.175, y: 0.27, z: -0.145, arc: 'BACK', note: 'Legal wrapped Hogu side when an opponent over-rotates on a missed spin.', tip: 'Never strike the bare spine; wrap your kick into the side armor.' },
  { id: 'rear_hogu_right', name: 'Back-Side Hogu Wrap (R)', korean: 'Deung-Yeop (R)', type: 'VULNERABILITY', pts: '+2 / +4 Spin', yaw: 135, x: 0.175, y: 0.27, z: -0.145, arc: 'BACK', note: 'Blind-spot counter angle when fighters bail out sideways.', tip: 'Track their rear shoulder turning past you and fire immediately.' },
  { id: 'spine_back', name: 'Center Spine / Back of Head', korean: 'Cheokchu (Illegal)', type: 'CAUTION', pts: 'Illegal · -1 GJ', yaw: 180, x: 0, y: 0.42, z: -0.165, arc: 'NONE', note: 'Unarmored dorsal spine and occipital region — forbidden in WT rules.', tip: 'Halt your kick immediately if an opponent turns their back to avoid a Gam-jeom.' },
  { id: 'below_belt', name: 'Below Belt / Groin & Thigh', korean: 'Hache (Illegal)', type: 'CAUTION', pts: 'Illegal · -1 GJ', yaw: 0, x: 0, y: -0.10, z: 0.15, arc: 'NONE', note: 'All kicks below the waist/belt line are strictly prohibited.', tip: 'Chamber at hip level or higher so fast cut kicks never dip below the Hogu.' },
];

const TIMER_PRESETS = [
  { id: 'wt_senior', title: 'WT Senior', sub: '3×2:00', round: 120, rest: 60, rounds: 3 },
  { id: 'wt_cadet', title: 'Cadet / Jr', sub: '3×1:30', round: 90, rest: 45, rounds: 3 },
  { id: 'heavy_bag', title: 'Heavy Bag', sub: '3×3:00', round: 180, rest: 60, rounds: 3 },
  { id: 'bag_hiit', title: 'Bag HIIT', sub: '5×2:00', round: 120, rest: 30, rounds: 5 },
];

const KOREAN_TERMS = [
  { id: 'charyeot', hangul: '차렷', rom: 'Charyeot', en: 'Attention', tip: 'chah-ryut' },
  { id: 'gyeongnye', hangul: '경례', rom: 'Gyeongnye', en: 'Bow', tip: 'kyung-neh' },
  { id: 'junbi', hangul: '준비', rom: 'Junbi', en: 'Ready Stance', tip: 'joon-bee' },
  { id: 'sijak', hangul: '시작', rom: 'Sijak', en: 'Begin / Start', tip: 'shee-jahk' },
  { id: 'geuman', hangul: '그만', rom: 'Geuman', en: 'Stop / Finish', tip: 'goo-mahn' },
  { id: 'kalyeo', hangul: '갈려', rom: 'Kalyeo', en: 'Break (Sparring)', tip: 'kahl-yuh' },
  { id: 'gyesok', hangul: '계속', rom: 'Gyesok', en: 'Continue', tip: 'geh-sohk' },
  { id: 'kihap', hangul: '기합', rom: 'Ki-hap', en: 'Spirit Shout', tip: 'kee-hahp' },
  { id: 'ap_chagi', hangul: '앞차기', rom: 'Ap Chagi', en: 'Front Kick', tip: 'ahp chah-gee' },
  { id: 'dollyo', hangul: '돌려차기', rom: 'Dollyo Chagi', en: 'Roundhouse Kick', tip: 'dohl-yuh chah-gee' },
  { id: 'yeop', hangul: '옆차기', rom: 'Yeop Chagi', en: 'Side Kick', tip: 'yup chah-gee' },
  { id: 'dwit', hangul: '뒷차기', rom: 'Dwit Chagi', en: 'Back Kick', tip: 'dweet chah-gee' },
  { id: 'naeryo', hangul: '내려차기', rom: 'Naeryo Chagi', en: 'Axe Kick', tip: 'neh-ryuh chah-gee' },
  { id: 'yeui', hangul: '예의', rom: 'Ye-ui', en: 'Courtesy (Tenet)', tip: 'yeh-ee' },
  { id: 'innae', hangul: '인내', rom: 'In-nae', en: 'Perseverance (Tenet)', tip: 'een-neh' },
  { id: 'baekjeol', hangul: '백절불굴', rom: 'Baek-jeol Bul-gul', en: 'Indomitable Spirit', tip: 'behk-juhl bool-gool' },
];

const BELTS = [
  { name: 'White Belt', rank: '10th Gup · Foundation', color: '#F8FAFC', days: 14, focus: 'Stances, basic punches, front kick, Taegeuk Il Jang basics.' },
  { name: 'Yellow Belt', rank: '8th Gup · Beginner', color: '#FACC15', days: 14, focus: 'Roundhouse kick, low/high blocks, Taegeuk Il Jang.' },
  { name: 'Green Belt', rank: '6th Gup · Intermediate', color: '#16A34A', days: 14, focus: 'Side kick chamber, knife-hand strikes, Taegeuk Sam Jang.' },
  { name: 'Blue Belt', rank: '4th Gup · Upper Int.', color: '#2563EB', days: 14, focus: 'Back kick timing, combination sparring, Taegeuk O Jang.' },
  { name: 'Red Belt', rank: '2nd Gup · Senior', color: '#DC2626', days: 14, focus: 'Axe & crescent kicks, WT ring strategy, Taegeuk Chil Jang.' },
  { name: 'Black Belt I', rank: '1st Dan · Mastery', color: '#0F172A', days: 21, focus: 'Spinning counters, Koryo Poomsae, championship conditioning.' },
];

const typeColor = (t) => t === 'SCORING' ? '#0EA5E9' : t === 'VULNERABILITY' ? '#F59E0B' : '#E11D48';

// --- Tab Navigation ---
document.querySelectorAll('.tab-btn').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab-btn').forEach(b => { b.classList.remove('active'); b.setAttribute('aria-selected', 'false'); });
    document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('active'));
    btn.classList.add('active');
    btn.setAttribute('aria-selected', 'true');
    document.getElementById(`tab-${btn.dataset.tab}`).classList.add('active');
  });
});

// --- 1. Interactive 3D Canvas Body Target Map ---
const targetCanvas = document.getElementById('target-canvas');
const tCtx = targetCanvas.getContext('2d');
let yaw = 0, targetYaw = 0, pitch = 6, zoom = 1.0, autoRotate = false;
let hoguMode = 'BLUE'; // BLUE | RED | OFF
let filterType = 'ALL';
let selectedZone = ZONES.find(z => z.id === 'solar_plexus');
let dragging = false, lastX = 0, lastY = 0;

function visibleZones() {
  return filterType === 'ALL' ? ZONES : ZONES.filter(z => z.type === filterType);
}
function shortestYaw(from, desired) {
  return from + (((desired - from + 540) % 360) - 180);
}
function selectZone(zone) {
  selectedZone = zone;
  autoRotate = false;
  document.getElementById('btn-autorotate').classList.remove('active-cobalt');
  targetYaw = shortestYaw(targetYaw, zone.yaw);
  updateInspector();
}
function updateInspector() {
  if (!selectedZone) return;
  const badge = document.getElementById('insp-type-badge');
  badge.textContent = selectedZone.type === 'SCORING' ? 'WT SCORING' : selectedZone.type === 'VULNERABILITY' ? 'VULNERABILITY' : 'ILLEGAL / AVOID';
  badge.className = 'badge ' + (selectedZone.type === 'SCORING' ? 'badge-cobalt' : selectedZone.type === 'VULNERABILITY' ? 'badge-gold' : 'badge-crimson');
  document.getElementById('insp-points').textContent = selectedZone.pts;
  document.getElementById('insp-name').textContent = selectedZone.name;
  document.getElementById('insp-korean').textContent = selectedZone.korean;
  document.getElementById('insp-note').textContent = selectedZone.note;
  document.getElementById('insp-tip').textContent = selectedZone.tip;
  document.getElementById('insp-tip-box').className = 'info-box ' + (selectedZone.type === 'CAUTION' ? 'danger-box' : 'success-box');
  document.getElementById('selected-zone-pill').textContent = `${selectedZone.name} · ${selectedZone.pts}`;
  document.getElementById('selected-zone-pill').style.borderColor = typeColor(selectedZone.type);

  const list = document.getElementById('zone-quick-list');
  list.innerHTML = '';
  visibleZones().forEach(z => {
    const b = document.createElement('button');
    b.className = 'quick-pill' + (z.id === selectedZone.id ? ' active' : '');
    b.textContent = z.name.split(' (')[0];
    b.onclick = () => selectZone(z);
    list.appendChild(b);
  });
}

document.querySelectorAll('.filter-chip').forEach(ch => {
  ch.onclick = () => {
    document.querySelectorAll('.filter-chip').forEach(c => c.classList.remove('active'));
    ch.classList.add('active');
    filterType = ch.dataset.filter;
    const vz = visibleZones();
    if (!vz.some(z => z.id === selectedZone.id)) selectedZone = vz[0];
    updateInspector();
  };
});
document.querySelectorAll('.cam-btn').forEach(b => {
  b.onclick = () => {
    document.querySelectorAll('.cam-btn').forEach(x => x.classList.remove('active'));
    b.classList.add('active');
    autoRotate = false;
    document.getElementById('btn-autorotate').classList.remove('active-cobalt');
    targetYaw = shortestYaw(targetYaw, parseFloat(b.dataset.yaw));
  };
});
document.getElementById('btn-autorotate').onclick = (e) => {
  autoRotate = !autoRotate;
  e.target.classList.toggle('active-cobalt', autoRotate);
};
document.getElementById('btn-hogu-toggle').onclick = (e) => {
  hoguMode = hoguMode === 'BLUE' ? 'RED' : hoguMode === 'RED' ? 'OFF' : 'BLUE';
  e.target.textContent = hoguMode === 'BLUE' ? 'Blue Hogu' : hoguMode === 'RED' ? 'Red Hogu' : 'No Hogu';
  e.target.style.borderColor = hoguMode === 'RED' ? '#E11D48' : hoguMode === 'BLUE' ? '#0EA5E9' : '#253858';
};
document.getElementById('btn-zoom-in').onclick = () => zoom = Math.min(1.5, zoom + 0.12);
document.getElementById('btn-zoom-out').onclick = () => zoom = Math.max(0.75, zoom - 0.12);

targetCanvas.addEventListener('pointerdown', (e) => {
  dragging = true; lastX = e.clientX; lastY = e.clientY;
  targetCanvas.setPointerCapture(e.pointerId);
});
targetCanvas.addEventListener('pointermove', (e) => {
  if (!dragging) return;
  autoRotate = false;
  targetYaw += (e.clientX - lastX) * 0.6;
  pitch = Math.max(-22, Math.min(36, pitch + (e.clientY - lastY) * 0.35));
  lastX = e.clientX; lastY = e.clientY;
});
targetCanvas.addEventListener('pointerup', (e) => {
  dragging = false;
  const rect = targetCanvas.getBoundingClientRect();
  const tx = (e.clientX - rect.left) * (targetCanvas.width / rect.width);
  const ty = (e.clientY - rect.top) * (targetCanvas.height / rect.height);
  let best = null, bestD = 34;
  visibleZones().forEach(z => {
    const p = projectPoint(z.x, z.y, z.z);
    const d = Math.hypot(tx - p.sx, ty - p.sy);
    if (d < bestD) { bestD = d; best = z; }
  });
  if (best) selectZone(best);
});

function projectPoint(x, y, z) {
  const w = targetCanvas.width, h = targetCanvas.height;
  const cx = w * 0.5, cy = h * 0.51, s = Math.min(w, h) * 0.43 * zoom;
  const yr = yaw * Math.PI / 180, pr = pitch * Math.PI / 180;
  const rx = x * Math.cos(yr) + z * Math.sin(yr);
  const rz = -x * Math.sin(yr) + z * Math.cos(yr);
  const ry = y * Math.cos(pr) - rz * Math.sin(pr);
  const fz = y * Math.sin(pr) + rz * Math.cos(pr);
  const persp = 3.25 / Math.max(0.85, 3.25 - fz);
  return { sx: cx + rx * s * persp, sy: cy - ry * s * persp, z: fz, scale: persp, s };
}

function draw3DTargetMap(now) {
  if (autoRotate) targetYaw += 0.45;
  yaw += (targetYaw - yaw) * 0.12;
  const norm = (((yaw % 360) + 540) % 360 - 180) | 0;
  const face = Math.abs(norm) <= 35 ? 'FRONT' : norm > 35 && norm <= 125 ? 'RIGHT FLANK' : norm < -35 && norm >= -125 ? 'LEFT FLANK' : 'BACK';
  document.getElementById('yaw-readout').textContent = `${face} · ${norm}°`;

  const w = targetCanvas.width, h = targetCanvas.height;
  tCtx.clearRect(0, 0, w, h);

  // Octagon mat
  const pFloor = (r, a) => projectPoint(Math.sin(a) * r, -0.96, Math.cos(a) * r);
  tCtx.beginPath();
  for (let i = 0; i < 8; i++) {
    const p = pFloor(0.84, (i * 45 + 22.5) * Math.PI / 180);
    i === 0 ? tCtx.moveTo(p.sx, p.sy) : tCtx.lineTo(p.sx, p.sy);
  }
  tCtx.closePath();
  tCtx.fillStyle = 'rgba(30,58,138,0.22)'; tCtx.fill();
  tCtx.strokeStyle = 'rgba(14,165,233,0.45)'; tCtx.lineWidth = 2; tCtx.stroke();

  const breath = Math.sin(now * 0.002) * 0.01;
  const items = [];
  const cap = (a, b, rA, rB, color, bw = true) => {
    const pa = projectPoint(a[0], a[1] + (bw && a[1] > -0.7 ? breath : 0), a[2]);
    const pb = projectPoint(b[0], b[1] + (bw && b[1] > -0.7 ? breath : 0), b[2]);
    items.push({ depth: (pa.z + pb.z) / 2, draw: () => {
      tCtx.beginPath(); tCtx.moveTo(pa.sx, pa.sy); tCtx.lineTo(pb.sx, pb.sy);
      tCtx.lineCap = 'round'; tCtx.lineWidth = (rA + rB) * pa.s * pa.scale;
      tCtx.strokeStyle = color; tCtx.stroke();
    }});
  };
  const dobok = '#DCE6F4', skin = '#E7B89A', belt = '#0F172A';
  cap([-0.145,-0.9,0.055], [-0.155,-0.94,0.19], 0.045, 0.04, skin, false);
  cap([0.155,-0.9,-0.065], [0.17,-0.94,0.07], 0.045, 0.04, skin, false);
  cap([-0.115,-0.11,0.015], [-0.15,-0.5,0.075], 0.09, 0.07, dobok);
  cap([-0.15,-0.5,0.075], [-0.145,-0.9,0.055], 0.07, 0.055, '#B0C4DE', false);
  cap([0.115,-0.11,-0.015], [0.15,-0.5,-0.02], 0.09, 0.07, dobok);
  cap([0.15,-0.5,-0.02], [0.155,-0.9,-0.065], 0.07, 0.055, '#B0C4DE', false);
  cap([-0.13,-0.09,0], [0.13,-0.09,0], 0.12, 0.12, dobok);
  cap([0,-0.07,0], [0,0.44,0.01], 0.155, 0.185, dobok);
  cap([-0.225,0.495,0.02], [0.225,0.495,-0.015], 0.082, 0.082, dobok);
  cap([-0.225,0.495,0.02], [-0.285,0.21,0.095], 0.066, 0.055, dobok);
  cap([-0.285,0.21,0.095], [-0.175,0.36,0.235], 0.052, 0.042, dobok);
  cap([0.225,0.495,-0.015], [0.275,0.23,0.07], 0.066, 0.055, dobok);
  cap([0.275,0.23,0.07], [0.185,0.39,0.205], 0.052, 0.042, dobok);
  cap([0,0.53,0.01], [0,0.65,0.02], 0.055, 0.052, skin);

  // Waist belt ring
  for (let i = 0; i < 12; i++) {
    const a0 = i / 12 * Math.PI * 2, a1 = (i + 1) / 12 * Math.PI * 2;
    cap([Math.sin(a0)*0.17, 0.025, Math.cos(a0)*0.135], [Math.sin(a1)*0.17, 0.025, Math.cos(a1)*0.135], 0.026, 0.026, belt);
  }
  cap([0,0.025,0.14], [-0.05,-0.15,0.17], 0.02, 0.015, belt);
  cap([0,0.025,0.14], [0.05,-0.16,0.16], 0.02, 0.015, belt);

  // Hogu armor overlay
  if (hoguMode !== 'OFF') {
    const hc = hoguMode === 'RED' ? 'rgba(185,28,28,0.52)' : 'rgba(29,78,216,0.52)';
    const hs = hoguMode === 'RED' ? 'rgba(252,165,165,0.5)' : 'rgba(125,211,252,0.5)';
    for (let i = 0; i < 10; i++) {
      const r0 = (-132 + i * 26.4) * Math.PI / 180;
      const r1 = (-132 + (i + 1) * 26.4) * Math.PI / 180;
      const pts = [
        projectPoint(Math.sin(r0)*0.214, 0.475 + breath, Math.cos(r0)*0.168),
        projectPoint(Math.sin(r1)*0.214, 0.475 + breath, Math.cos(r1)*0.168),
        projectPoint(Math.sin(r1)*0.194, 0.055 + breath, Math.cos(r1)*0.154),
        projectPoint(Math.sin(r0)*0.194, 0.055 + breath, Math.cos(r0)*0.154),
      ];
      const mz = pts.reduce((a, b) => a + b.z, 0) / 4;
      items.push({ depth: mz + 0.02, draw: () => {
        tCtx.beginPath(); pts.forEach((p, idx) => idx ? tCtx.lineTo(p.sx, p.sy) : tCtx.moveTo(p.sx, p.sy));
        tCtx.closePath(); tCtx.fillStyle = hc; tCtx.fill(); tCtx.strokeStyle = hs; tCtx.lineWidth = 1; tCtx.stroke();
      }});
    }
  }

  // Head
  const hp = projectPoint(0, 0.77 + breath, 0.02);
  items.push({ depth: hp.z, draw: () => {
    const r = 0.145 * hp.s * hp.scale;
    if (hoguMode !== 'OFF') {
      tCtx.beginPath(); tCtx.arc(hp.sx, hp.sy, r * 1.12, 0, Math.PI * 2);
      tCtx.strokeStyle = hoguMode === 'RED' ? 'rgba(225,29,72,0.8)' : 'rgba(14,165,233,0.8)'; tCtx.lineWidth = 3; tCtx.stroke();
    }
    const g = tCtx.createRadialGradient(hp.sx - r*0.3, hp.sy - r*0.3, r*0.1, hp.sx, hp.sy, r);
    g.addColorStop(0, '#FFE5D4'); g.addColorStop(1, '#C49074');
    tCtx.beginPath(); tCtx.arc(hp.sx, hp.sy, r, 0, Math.PI * 2); tCtx.fillStyle = g; tCtx.fill();
  }});

  // Target zones
  const pulse = (now % 1800) / 1800;
  visibleZones().forEach(z => {
    const zp = projectPoint(z.x, z.y + breath, z.z);
    const isSel = selectedZone && z.id === selectedZone.id;
    const col = typeColor(z.type);
    const alpha = zp.z >= -0.05 ? 1 : 0.42;
    items.push({ depth: zp.z + 0.08, draw: () => {
      const r = isSel ? 18 : 12;
      tCtx.save(); tCtx.globalAlpha = (1 - pulse) * alpha * (isSel ? 0.85 : 0.45);
      tCtx.beginPath(); tCtx.arc(zp.sx, zp.sy, r * (1 + pulse * 0.8), 0, Math.PI * 2);
      tCtx.strokeStyle = col; tCtx.lineWidth = isSel ? 3 : 2; tCtx.stroke();
      tCtx.restore();
      tCtx.save(); tCtx.globalAlpha = alpha;
      tCtx.beginPath(); tCtx.arc(zp.sx, zp.sy, isSel ? 9 : 6.5, 0, Math.PI * 2);
      tCtx.fillStyle = col; tCtx.fill(); tCtx.strokeStyle = '#fff'; tCtx.lineWidth = 2; tCtx.stroke();
      tCtx.restore();
    }});
  });

  items.sort((a, b) => a.depth - b.depth);
  items.forEach(i => i.draw());

  // Optimal trajectory arc
  if (selectedZone && selectedZone.arc !== 'NONE') {
    const t = (now % 2000) / 2000;
    const start = selectedZone.arc === 'HEAD_L' ? [-0.75,-0.35,0.45] : selectedZone.arc === 'HEAD_R' ? [0.75,-0.35,0.45] : selectedZone.arc === 'CROWN' ? [0.06,0.05,0.7] : selectedZone.arc === 'HOOK_L' ? [-0.76,-0.35,0.48] : selectedZone.arc === 'HOOK_R' ? [0.76,-0.35,0.48] : selectedZone.arc === 'BACK' ? [selectedZone.x >= 0 ? 0.65 : -0.65, -0.32, -0.58] : [0,-0.45,0.85];
    const ctrl = selectedZone.arc === 'HEAD_L' ? [-0.68,0.65,0.36] : selectedZone.arc === 'HEAD_R' ? [0.68,0.65,0.36] : selectedZone.arc === 'CROWN' ? [0.04,1.25,0.38] : selectedZone.arc === 'HOOK_L' ? [-0.6,0.16,0.42] : selectedZone.arc === 'HOOK_R' ? [0.6,0.16,0.42] : selectedZone.arc === 'BACK' ? [selectedZone.x >= 0 ? 0.6 : -0.6, 0.25, -0.45] : [0,0.18,0.68];
    const bez = (u) => projectPoint(
      (1-u)*(1-u)*start[0] + 2*(1-u)*u*ctrl[0] + u*u*selectedZone.x,
      (1-u)*(1-u)*start[1] + 2*(1-u)*u*ctrl[1] + u*u*(selectedZone.y + breath),
      (1-u)*(1-u)*start[2] + 2*(1-u)*u*ctrl[2] + u*u*selectedZone.z
    );
    tCtx.save();
    tCtx.setLineDash([8, 6]); tCtx.lineDashOffset = -t * 42;
    tCtx.beginPath();
    for (let i = 0; i <= 24; i++) { const p = bez(i / 24); i === 0 ? tCtx.moveTo(p.sx, p.sy) : tCtx.lineTo(p.sx, p.sy); }
    tCtx.strokeStyle = typeColor(selectedZone.type); tCtx.lineWidth = 3; tCtx.stroke();
    tCtx.restore();
    const head = bez(t);
    tCtx.beginPath(); tCtx.arc(head.sx, head.sy, 6.5, 0, Math.PI * 2);
    tCtx.fillStyle = '#fff'; tCtx.fill();
  }

  requestAnimationFrame(draw3DTargetMap);
}
updateInspector();
requestAnimationFrame(draw3DTargetMap);

// --- 2. Web Audio Brass Bell & Sparring Timer ---
let audioOn = true;
const AudioCtx = window.AudioContext || window.webkitAudioContext;
let actx = null;
function ensureAudio() { if (!actx && AudioCtx) actx = new AudioCtx(); if (actx && actx.state === 'suspended') actx.resume(); }
function playBell(strikes = 1) {
  if (!audioOn) return; ensureAudio(); if (!actx) return;
  for (let s = 0; s < strikes; s++) {
    const start = actx.currentTime + s * 0.28;
    [520, 1042, 1590, 2110].forEach((f, idx) => {
      const o = actx.createOscillator(), g = actx.createGain();
      o.type = idx % 2 === 0 ? 'sine' : 'triangle'; o.frequency.value = f;
      g.gain.setValueAtTime(0.18 / (idx + 1), start);
      g.gain.exponentialRampToValueAtTime(0.0008, start + 1.15);
      o.connect(g); g.connect(actx.destination); o.start(start); o.stop(start + 1.2);
    });
  }
}
function playBeep(high = false) {
  if (!audioOn) return; ensureAudio(); if (!actx) return;
  const o = actx.createOscillator(), g = actx.createGain();
  o.frequency.value = high ? 1020 : 720; g.gain.setValueAtTime(0.14, actx.currentTime);
  g.gain.exponentialRampToValueAtTime(0.001, actx.currentTime + 0.14);
  o.connect(g); g.connect(actx.destination); o.start(); o.stop(actx.currentTime + 0.16);
}
function speak(text) {
  if (!audioOn || !('speechSynthesis' in window)) return;
  window.speechSynthesis.cancel();
  const u = new SpeechSynthesisUtterance(text); u.rate = 1.04;
  window.speechSynthesis.speak(u);
}

let activePreset = TIMER_PRESETS[0], curRound = 1, secsLeft = activePreset.round, timerPhase = 'READY', timerHandle = null;
let blueScore = 0, redScore = 0, blueGj = 0, redGj = 0;
const scoreHistory = [];

function fmtClock(s) { return `${String(Math.floor(s/60)).padStart(2,'0')}:${String(s%60).padStart(2,'0')}`; }
function renderTimer() {
  document.getElementById('timer-clock').textContent = fmtClock(secsLeft);
  document.getElementById('timer-round-badge').textContent = `ROUND ${curRound} / ${activePreset.rounds}`;
  document.getElementById('timer-phase-badge').textContent = timerPhase;
  const total = timerPhase === 'REST' ? activePreset.rest : activePreset.round;
  const frac = Math.max(0, Math.min(1, secsLeft / total));
  const ring = document.getElementById('timer-ring-progress');
  ring.style.strokeDashoffset = (590.6 * (1 - frac)).toFixed(1);
  ring.style.stroke = timerPhase === 'REST' ? '#10B981' : (secsLeft <= 10 && timerPhase === 'ROUND') ? '#E11D48' : '#0EA5E9';
  document.getElementById('blue-score').textContent = blueScore;
  document.getElementById('red-score').textContent = redScore;
  document.getElementById('blue-gj').textContent = blueGj;
  document.getElementById('red-gj').textContent = redGj;
}
function buildPresets() {
  const row = document.getElementById('timer-presets'); row.innerHTML = '';
  TIMER_PRESETS.forEach(p => {
    const b = document.createElement('button');
    b.className = 'chip-btn' + (p.id === activePreset.id ? ' active-cobalt' : '');
    b.textContent = `${p.title} (${p.sub})`;
    b.onclick = () => {
      activePreset = p; clearInterval(timerHandle); timerHandle = null;
      curRound = 1; timerPhase = 'READY'; secsLeft = p.round;
      document.getElementById('btn-timer-start').textContent = '▶ Start Round';
      buildPresets(); renderTimer();
    };
    row.appendChild(b);
  });
}
document.getElementById('btn-audio-toggle').onclick = (e) => {
  audioOn = !audioOn; e.target.textContent = audioOn ? '🔊 Bells & Voice ON' : '🔇 Audio Muted';
  e.target.classList.toggle('active-cobalt', audioOn);
};
document.getElementById('btn-test-bell').onclick = () => playBell(1);
document.getElementById('btn-timer-reset').onclick = () => {
  clearInterval(timerHandle); timerHandle = null; curRound = 1; secsLeft = activePreset.round; timerPhase = 'READY';
  blueScore = redScore = blueGj = redGj = 0; scoreHistory.length = 0;
  document.getElementById('btn-timer-start').textContent = '▶ Start Round'; renderTimer();
};
document.getElementById('btn-timer-start').onclick = (e) => {
  ensureAudio();
  if (timerHandle) { clearInterval(timerHandle); timerHandle = null; e.target.textContent = '▶ Resume'; return; }
  if (timerPhase === 'READY' || timerPhase === 'FINISHED') {
    if (timerPhase === 'FINISHED') { curRound = 1; blueScore = redScore = blueGj = redGj = 0; }
    timerPhase = 'ROUND'; secsLeft = activePreset.round;
    playBell(1); speak(`Round ${curRound}. Sijak!`);
  }
  e.target.textContent = '⏸ Pause';
  timerHandle = setInterval(() => {
    secsLeft--;
    if (timerPhase === 'ROUND' && secsLeft === 10) { playBeep(false); speak('Ten seconds!'); }
    else if (secsLeft > 0 && secsLeft <= 3) { playBeep(secsLeft === 1); speak(String(secsLeft)); }
    if (secsLeft <= 0) {
      if (timerPhase === 'ROUND') {
        playBell(3);
        if (curRound >= activePreset.rounds) {
          timerPhase = 'FINISHED'; secsLeft = 0; clearInterval(timerHandle); timerHandle = null;
          e.target.textContent = '▶ Start Round'; speak('Time! Match complete.');
        } else { timerPhase = 'REST'; secsLeft = activePreset.rest; speak(`Round ${curRound} complete. Rest.`); }
      } else {
        curRound++; timerPhase = 'ROUND'; secsLeft = activePreset.round; playBell(1); speak(`Round ${curRound}. Begin!`);
      }
    }
    renderTimer();
  }, 1000);
  renderTimer();
};
document.querySelectorAll('[data-score]').forEach(b => {
  b.onclick = () => {
    const [side, ptsStr] = b.dataset.score.split(':'); const pts = parseInt(ptsStr, 10);
    if (side === 'blue') blueScore += pts; else redScore += pts;
    scoreHistory.push({ side, pts, gj: false }); renderTimer();
  };
});
document.querySelectorAll('[data-gj]').forEach(b => {
  b.onclick = () => {
    const side = b.dataset.gj;
    if (side === 'blue') { blueGj++; redScore++; } else { redGj++; blueScore++; }
    scoreHistory.push({ side, pts: 1, gj: true }); renderTimer();
  };
});
document.getElementById('btn-undo-score').onclick = () => {
  const last = scoreHistory.pop(); if (!last) return;
  if (last.gj) { if (last.side === 'blue') { blueGj--; redScore--; } else { redGj--; blueScore--; } }
  else { if (last.side === 'blue') blueScore -= last.pts; else redScore -= last.pts; }
  renderTimer();
};
buildPresets(); renderTimer();

// --- 3. Real Browser Accelerometer Power Meter ---
const gCanvas = document.getElementById('gauge-canvas'), gCtx = gCanvas.getContext('2d');
const wCanvas = document.getElementById('wave-canvas'), wCtx = wCanvas.getContext('2d');
let threshG = 1.45, fullScaleG = 11.5, liveG = 0, peakG = 0, peakSpd = 0, peakScore = 0, strikes = 0, lastStrikeMs = 0;
const wave = new Array(50).fill(0);
document.querySelectorAll('.mount-btn').forEach(b => {
  b.onclick = () => {
    document.querySelectorAll('.mount-btn').forEach(x => x.classList.remove('active-cobalt'));
    b.classList.add('active-cobalt');
    threshG = parseFloat(b.dataset.thresh); fullScaleG = parseFloat(b.dataset.scale);
  };
});
function drawPowerGauge() {
  const w = gCanvas.width, h = gCanvas.height, cx = w / 2, cy = h * 0.78, r = 132;
  gCtx.clearRect(0, 0, w, h);
  gCtx.beginPath(); gCtx.arc(cx, cy, r, Math.PI * 0.85, Math.PI * 2.15);
  gCtx.strokeStyle = '#1E293B'; gCtx.lineWidth = 18; gCtx.lineCap = 'round'; gCtx.stroke();
  const ratio = Math.min(1, liveG / fullScaleG);
  if (ratio > 0.01) {
    gCtx.beginPath(); gCtx.arc(cx, cy, r, Math.PI * 0.85, Math.PI * (0.85 + 1.3 * ratio));
    gCtx.strokeStyle = ratio > 0.8 ? '#E11D48' : ratio > 0.55 ? '#F59E0B' : '#0EA5E9';
    gCtx.lineWidth = 18; gCtx.lineCap = 'round'; gCtx.stroke();
  }
  wCtx.clearRect(0, 0, wCanvas.width, wCanvas.height);
  const maxW = Math.max(threshG * 2.4, peakG * 1.15, 4);
  const ty = wCanvas.height - (threshG / maxW) * (wCanvas.height - 10) - 5;
  wCtx.setLineDash([6, 6]); wCtx.strokeStyle = 'rgba(225,29,72,0.55)';
  wCtx.beginPath(); wCtx.moveTo(0, ty); wCtx.lineTo(wCanvas.width, ty); wCtx.stroke(); wCtx.setLineDash([]);
  wCtx.strokeStyle = '#0EA5E9'; wCtx.lineWidth = 2.5; wCtx.beginPath();
  wave.forEach((v, i) => {
    const x = (i / (wave.length - 1)) * wCanvas.width;
    const y = wCanvas.height - Math.min(1, v / maxW) * (wCanvas.height - 10) - 5;
    i === 0 ? wCtx.moveTo(x, y) : wCtx.lineTo(x, y);
  });
  wCtx.stroke();
  requestAnimationFrame(drawPowerGauge);
}
function handleMotion(e) {
  const a = e.acceleration && (e.acceleration.x !== null) ? e.acceleration : e.accelerationIncludingGravity;
  if (!a || a.x === null) return;
  const raw = Math.hypot(a.x || 0, a.y || 0, a.z || 0);
  const g = Math.max(0, (e.acceleration && e.acceleration.x !== null ? raw : Math.abs(raw - 9.80665)) / 9.80665);
  liveG = g; wave.shift(); wave.push(g);
  document.getElementById('power-big').textContent = g.toFixed(1);
  const now = performance.now();
  if (g >= threshG && now - lastStrikeMs > 300) {
    lastStrikeMs = now; strikes++;
    const spdKmh = Math.min(88, Math.sqrt(2 * g * 9.80665 * 0.24) * 3.6);
    const score = Math.min(100, Math.max(5, Math.round((Math.log10(1 + g * 1.4) / Math.log10(1 + fullScaleG * 1.4)) * 100)));
    const tier = score >= 85 ? 'KO POWER' : score >= 68 ? 'HEAVY' : score >= 48 ? 'SOLID' : 'SNAP';
    if (g > peakG) peakG = g; if (spdKmh > peakSpd) peakSpd = spdKmh; if (score > peakScore) peakScore = score;
    document.getElementById('kpi-peak-g').textContent = `${peakG.toFixed(1)}G`;
    document.getElementById('kpi-peak-spd').textContent = `${Math.round(peakSpd)} km/h`;
    document.getElementById('kpi-strikes').textContent = strikes;
    document.getElementById('kpi-best-score').textContent = peakScore;
    document.getElementById('power-tier').textContent = tier;
    const feed = document.getElementById('strike-feed');
    if (strikes === 1) feed.innerHTML = '';
    const item = document.createElement('div'); item.className = 'strike-item mono';
    item.innerHTML = `<span>#${strikes} · ${g.toFixed(1)}G · ${Math.round(spdKmh)} km/h</span><span style="color:#F59E0B">${tier}</span>`;
    feed.prepend(item);
  }
}
document.getElementById('btn-sensor-arm').onclick = async () => {
  const status = document.getElementById('sensor-status');
  if (typeof DeviceMotionEvent === 'undefined') {
    status.textContent = 'NO ACCELEROMETER DETECTED — Open on an HTTPS phone for live strikes.';
    return;
  }
  try {
    if (typeof DeviceMotionEvent.requestPermission === 'function') {
      const res = await DeviceMotionEvent.requestPermission();
      if (res !== 'granted') { status.textContent = 'Motion sensor permission denied.'; return; }
    }
    window.addEventListener('devicemotion', handleMotion);
    status.textContent = 'LIVE · Phone accelerometer streaming (strap tightly to bag)';
    status.style.color = '#10B981';
  } catch { status.textContent = 'Could not access motion sensor on this device.'; }
};
document.getElementById('btn-power-reset').onclick = () => {
  peakG = peakSpd = peakScore = strikes = 0; wave.fill(0);
  document.getElementById('kpi-peak-g').textContent = '0.0G';
  document.getElementById('kpi-peak-spd').textContent = '0 km/h';
  document.getElementById('kpi-strikes').textContent = '0';
  document.getElementById('kpi-best-score').textContent = '0';
  document.getElementById('power-tier').textContent = 'READY';
  document.getElementById('strike-feed').innerHTML = '<p class="muted small">Session reset. Ready for next round.</p>';
};
drawPowerGauge();

// --- 4. Korean Command Studio ---
const masteredSet = new Set(JSON.parse(localStorage.getItem('tkd_mastered_terms') || '[]'));
function renderKorean() {
  document.getElementById('korean-progress').textContent = `${masteredSet.size} / ${KOREAN_TERMS.length} Mastered`;
  const grid = document.getElementById('korean-grid'); grid.innerHTML = '';
  KOREAN_TERMS.forEach(term => {
    const mastered = masteredSet.has(term.id);
    const card = document.createElement('div');
    card.className = 'flashcard' + (mastered ? ' mastered' : '');
    card.innerHTML = `
      <div class="hangul">${term.hangul}</div>
      <div class="rom">${term.rom}</div>
      <div class="muted small">${term.en} · <em>${term.tip}</em></div>
      <div class="actions">
        <button class="mini-btn" data-speak="${term.rom}. ${term.en}">🔊 Hear</button>
        <button class="mini-btn" data-master="${term.id}">${mastered ? '✓ Mastered' : 'Mark Learned'}</button>
      </div>`;
    card.querySelector('[data-speak]').onclick = (e) => { e.stopPropagation(); speak(e.target.dataset.speak); };
    card.querySelector('[data-master]').onclick = (e) => {
      e.stopPropagation();
      masteredSet.has(term.id) ? masteredSet.delete(term.id) : masteredSet.add(term.id);
      localStorage.setItem('tkd_mastered_terms', JSON.stringify([...masteredSet]));
      renderKorean();
    };
    grid.appendChild(card);
  });
}
renderKorean();

// --- 5. Belt Roadmap ---
const beltList = document.getElementById('belt-list');
BELTS.forEach(b => {
  const el = document.createElement('div');
  el.className = 'belt-card';
  el.innerHTML = `
    <div class="belt-stripe" style="background:${b.color}"></div>
    <span class="badge badge-cobalt" style="width:fit-content">${b.rank}</span>
    <h3>${b.name}</h3>
    <p class="muted small">${b.focus}</p>
    <span class="mono small" style="color:#F59E0B">${b.days}-day program</span>`;
  beltList.appendChild(el);
});
