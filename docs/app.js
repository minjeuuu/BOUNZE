/* BOUNZE! Ultra Neo-Brutalist Interactive Script */

(() => {
  const REPO = 'minjeuuu/BOUNZE';
  const FALLBACK_URL = `https://github.com/${REPO}/releases/latest`;

  const SITE_SKINS = [
    { id: 'paper', label: 'PAPER', dot: '#CCFF00', dark: false },
    { id: 'obsidian', label: 'DARK', dot: '#141620', dark: true },
    { id: 'pop', label: 'POP', dot: '#FF9DE2', dark: false },
    { id: 'cyber', label: 'MINT', dot: '#7CD4FF', dark: false }
  ];

  const KINETIC_WORDS = [
    { text: 'BOUNZE!', bg: '#CCFF00' },
    { text: 'SING LOUD.', bg: '#FF9DE2' },
    { text: 'LOCK SYNC.', bg: '#7CD4FF' },
    { text: 'THROW BEATS.', bg: '#FFD84D' },
    { text: 'SPIN VINYL.', bg: '#C7B8FF' }
  ];

  const VIBES = [
    {
      id: 'hype',
      label: 'HYPE POP',
      title: 'Hype Groove',
      sub: 'FLAC 24-BIT',
      bpm: 124,
      mood: 'DANCING_GROOVE',
      accent: '#CCFF00',
      spinSec: 3.4,
      notes: [220, 261.6, 329.6, 392],
      lyric: 'Feel the bass kick right through the studio floor'
    },
    {
      id: 'ballad',
      label: 'SAD BALLAD',
      title: 'Midnight Echo',
      sub: 'ALAC LOSSLESS',
      bpm: 72,
      mood: 'EMOTIONAL_TEARS',
      accent: '#7CD4FF',
      spinSec: 8.2,
      notes: [174.6, 220, 261.6, 329.6],
      lyric: 'Holding onto every quiet midnight echo tonight'
    },
    {
      id: 'rock',
      label: 'ROCK STAGE',
      title: 'Amp Breaker',
      sub: 'WAV 96KHZ',
      bpm: 146,
      mood: 'DRUMMER_BEAT',
      accent: '#FF5A36',
      spinSec: 2.5,
      notes: [164.8, 196, 246.9, 329.6],
      lyric: 'Turn the amps up till the whole room shakes'
    },
    {
      id: 'karaoke',
      label: 'KARAOKE',
      title: 'Stage Instrumental',
      sub: '4-STEM DSP',
      bpm: 112,
      mood: 'SINGING_KARAOKE',
      accent: '#FF9DE2',
      spinSec: 4.5,
      notes: [246.9, 293.7, 369.9, 440],
      lyric: 'Zero center vocals pure stereo instrumental live'
    },
    {
      id: 'club',
      label: 'DJ CLUB',
      title: 'Open Aux Drop',
      sub: 'SPEAKER ARRAY',
      bpm: 132,
      mood: 'DJ_SCRATCH',
      accent: '#FFD84D',
      spinSec: 3.0,
      notes: [196, 233.1, 293.7, 392],
      lyric: 'Spinning synced drops across the speaker array'
    },
    {
      id: 'lofi',
      label: 'ZEN LO-FI',
      title: 'Rain Desk Focus',
      sub: 'AMBIENT MIX',
      bpm: 82,
      mood: 'SLEEPY_ZZZ',
      accent: '#C7B8FF',
      spinSec: 9.2,
      notes: [196, 246.9, 293.7, 349.2],
      lyric: 'Warm rain subtle tape hiss focus timer locked'
    }
  ];

  const REPLAY_PERIODS = {
    weekly: {
      badge: 'WEEKLY BOUNCEBACK',
      hours: '18.4 HRS',
      plays: '142 PLAYS | 24-BIT LOSSLESS',
      track: 'Starlight Overdrive',
      artist: 'Midnight Collective',
      bg: '#CCFF00'
    },
    monthly: {
      badge: 'MONTHLY BOUNCEBACK',
      hours: '74.2 HRS',
      plays: '598 PLAYS | 14 KARAOKE SESSIONS',
      track: 'Velvet Tape Memories',
      artist: 'Neon Arcade',
      bg: '#FF9DE2'
    },
    quarterly: {
      badge: 'QUARTERLY BOUNCEBACK',
      hours: '219.8 HRS',
      plays: '1,820 PLAYS | 48 ARTISTS',
      track: 'Electric Skyline',
      artist: 'Chrome Pulse',
      bg: '#7CD4FF'
    },
    yearly: {
      badge: 'YEARLY BOUNCEBACK',
      hours: '864.5 HRS',
      plays: '7,412 PLAYS | TOP 1% AUDIOPHILE',
      track: 'Midnight Encore (Live)',
      artist: 'Studio Session',
      bg: '#FFD84D'
    }
  };

  const PLAYGROUND_MOODS = [
    { id: 'DANCING_GROOVE', label: 'Dance', bg: '#CCFF00' },
    { id: 'SINGING_KARAOKE', label: 'Karaoke', bg: '#FF9DE2' },
    { id: 'DRUMMER_BEAT', label: 'Rock Drums', bg: '#FF785A' },
    { id: 'EMOTIONAL_TEARS', label: 'Sad Ballad', bg: '#7CD4FF' },
    { id: 'DJ_SCRATCH', label: 'DJ Scratch', bg: '#FFD84D' },
    { id: 'BREAKDANCE_SPIN', label: 'Breakdance', bg: '#CCFF00' },
    { id: 'SYNTH_KEYTAR', label: 'Synth Solo', bg: '#FF9DE2' },
    { id: 'DISCO_FEVER', label: 'Disco Fever', bg: '#FFD84D' },
    { id: 'CROWN_CHAMPION', label: 'Champion', bg: '#FFD84D' },
    { id: 'SHADES_COOL', label: 'Shades Cool', bg: '#B7F0B1' },
    { id: 'HEART_EYES_LOVE', label: 'Heart Eyes', bg: '#FF9DE2' },
    { id: 'SLEEPY_ZZZ', label: 'Lo-Fi Sleep', bg: '#C7B8FF' },
    { id: 'PARTY_JAM_HOST', label: 'Open Aux', bg: '#CCFF00' },
    { id: 'BEAM_THROW_SEND', label: 'Ricochet', bg: '#7CD4FF' },
    { id: 'EUROVISION_STAGE_DIVA', label: 'Stage Diva', bg: '#FFD84D' },
    { id: 'KPOP_LIGHTSTICK_WAVE', label: 'Lightstick', bg: '#FF9DE2' },
    { id: 'MIDNIGHT_CITY_POP', label: 'City Pop', bg: '#C7B8FF' },
    { id: 'SYNTHWAVE_CRUISE', label: 'Synthwave', bg: '#FF785A' },
    { id: 'LOFI_CAT_NAP', label: 'Lo-Fi Nap', bg: '#B7F0B1' },
    { id: 'REPLAY_HYPE_REVEAL', label: 'Bounceback', bg: '#CCFF00' }
  ];

  const SHELF_BOOKS = [
    { title: 'STARLIGHT', artist: 'Midnight Pop', bg: '#CCFF00', ink: '#111111', h: 152 },
    { title: 'VELVET TAPE', artist: 'Lo-Fi Club', bg: '#FF9DE2', ink: '#111111', h: 140 },
    { title: 'NEON PULSE', artist: 'Synthwave', bg: '#7CD4FF', ink: '#111111', h: 160 },
    { title: 'OBSIDIAN', artist: 'Alt Rock', bg: '#1B1F2E', ink: '#CCFF00', h: 148 },
    { title: 'GOLDEN HOUR', artist: 'Acoustic', bg: '#FFD84D', ink: '#111111', h: 136 },
    { title: 'CHERRY POP', artist: 'Indie Dance', bg: '#FF4D6D', ink: '#FFFBF0', h: 156 },
    { title: 'DREAM CLOUD', artist: 'Ambient', bg: '#C7B8FF', ink: '#111111', h: 144 }
  ];

  const APP_ICONS = [
    { id: 'acid_wink', name: 'Acid B-Note', desc: 'Signature B monogram sculpted from an eighth music note on acid lime' },
    { id: 'pink_pop', name: 'Star Pop', desc: 'Bold four-point starburst framing an eighth note on bubblegum pink' },
    { id: 'cyan_wave', name: 'Cyan Wave', desc: 'Neo-Brutalist audio scope tracing an acid acoustic crest on electric cyan' },
    { id: 'obsidian', name: 'Obsidian B', desc: 'Acid-lime B-Note monogram with electric cyan offset shadow on obsidian' },
    { id: 'poster_gold', name: 'Gold B', desc: 'Jet-ink B-Note monogram with hot-pink offset shadow on poster gold' },
    { id: 'matcha', name: 'Matcha Synth', desc: 'Pocket hardware synthesizer deck with OLED wave, rotary knobs, and keys' },
    { id: 'lavender', name: 'Lavender Disc', desc: 'Prismatic compact disc with lime, cyan, and pink optical reflections' },
    { id: 'coral', name: 'Coral Bars', desc: 'Five-band tactile equalizer tower with crisp ink shadows on punchy coral' },
    { id: 'vinyl', name: 'Vinyl Press', desc: 'Grooved LP platter with acid lime center label and articulated tonearm' },
    { id: 'cyber', name: 'Cyber Tape', desc: 'Twin-reel carbon cassette tape with acid label and neon pink-cyan hubs' },
    { id: 'chrome', name: 'Chrome B', desc: 'High-contrast ink B-Note monogram with cyan offset shadow on studio chrome' },
    { id: 'cherry', name: 'Sonic Heart', desc: 'Bold warm-paper heart pulsing with a three-bar audio waveform on cherry red' },
    { id: 'studio', name: 'Studio Cans', desc: 'Over-ear studio headphones framing a tri-color acid spectrum' },
    { id: 'radio', name: 'Retro FM', desc: 'Pocket FM broadcast receiver with acid tuner dial and telescoping antenna' },
    { id: 'volt', name: 'Volt Surge', desc: 'High-voltage acid lime bolt with hot-pink offset shadow on pitch black' },
    { id: 'note', name: 'Beamed Note', desc: 'Chunky beamed double eighth-note in cobalt and acid lime on cream paper' }
  ];

  let activeSkinIdx = 0;
  let isSpinning = true;
  let isAudioOn = false;
  let audioCtx = null;
  let beatTimer = null;
  let beatStep = 0;
  let lyricWordTimer = null;
  let activeWordIdx = 0;
  let activeVibeIdx = 0;
  let activePlayMoodIdx = 0;
  let activeIconId = 'acid_wink';
  let kineticIdx = 0;
  let pulledBookIdx = 2;

  const root = document.documentElement;
  const scrollMeterFill = document.getElementById('scrollMeterFill');
  const sparkLayer = document.getElementById('sparkLayer');
  const themeCycleBtn = document.getElementById('themeCycleBtn');
  const themeSwatchDot = document.getElementById('themeSwatchDot');
  const themeCycleName = document.getElementById('themeCycleName');
  const kineticFlipWord = document.getElementById('kineticFlipWord');
  const heroBounzy = document.getElementById('heroBounzy');
  const playgroundBounzy = document.getElementById('playgroundBounzy');
  const creatorBounzy = document.getElementById('creatorBounzy');
  const heroQuip = document.getElementById('heroQuip');
  const vinylDisc = document.getElementById('vinylDisc');
  const vinylLabel = document.getElementById('vinylLabel');
  const tonearm = document.getElementById('tonearm');
  const deckSpinBtn = document.getElementById('deckSpinBtn');
  const deckSpinLabel = document.getElementById('deckSpinLabel');
  const deckAudioBtn = document.getElementById('deckAudioBtn');
  const deckAudioLabel = document.getElementById('deckAudioLabel');
  const deckBpmTag = document.getElementById('deckBpmTag');
  const deckLyricWords = document.getElementById('deckLyricWords');
  const deckEqBars = document.getElementById('deckEqBars');
  const vibePads = document.getElementById('vibePads');

  const widgetDisc = document.getElementById('widgetDisc');
  const widgetTrackTitle = document.getElementById('widgetTrackTitle');
  const widgetTrackSub = document.getElementById('widgetTrackSub');
  const widgetEqBars = document.getElementById('widgetEqBars');
  const widgetLyricPill = document.getElementById('widgetLyricPill');

  const karaokeFader = document.getElementById('karaokeFader');
  const karaokePct = document.getElementById('karaokePct');
  const nullDbValue = document.getElementById('nullDbValue');
  const instPresValue = document.getElementById('instPresValue');
  const karaokeModeValue = document.getElementById('karaokeModeValue');
  const vocalWaveBars = document.getElementById('vocalWaveBars');
  const instWaveBars = document.getElementById('instWaveBars');
  const bookStage = document.getElementById('bookStage');
  const shelfActiveInfo = document.getElementById('shelfActiveInfo');
  const radarScope = document.getElementById('radarScope');
  const demoRoomCode = document.getElementById('demoRoomCode');
  const radarStatusText = document.getElementById('radarStatusText');
  const throwBurstBtn = document.getElementById('throwBurstBtn');
  const newCodeBtn = document.getElementById('newCodeBtn');

  const replayCard = document.getElementById('replayCard');
  const replayPeriodBadge = document.getElementById('replayPeriodBadge');
  const replayHours = document.getElementById('replayHours');
  const replayPlays = document.getElementById('replayPlays');
  const replayTopTrack = document.getElementById('replayTopTrack');
  const replayTopArtist = document.getElementById('replayTopArtist');
  const replayPills = document.getElementById('replayPills');

  const playgroundStage = document.getElementById('playgroundStage');
  const playgroundMoodCode = document.getElementById('playgroundMoodCode');
  const playgroundQuip = document.getElementById('playgroundQuip');
  const playgroundMoodGrid = document.getElementById('playgroundMoodGrid');
  const pokeBounzyBtn = document.getElementById('pokeBounzyBtn');
  const iconsGrid = document.getElementById('iconsGrid');
  const previewBigIcon = document.getElementById('previewBigIcon');
  const activeIconName = document.getElementById('activeIconName');
  const activeIconDesc = document.getElementById('activeIconDesc');
  const deckBrandIcon = document.getElementById('deckBrandIcon');
  const footerIcon = document.getElementById('footerIcon');
  const siteFavicon = document.getElementById('siteFavicon');

  function burstSparks(x, y) {
    if (!sparkLayer || !x || !y) return;
    const colors = ['#CCFF00', '#FF9DE2', '#7CD4FF', '#FFD84D'];
    for (let i = 0; i < 8; i++) {
      const dot = document.createElement('span');
      dot.className = 'spark-dot';
      const ang = (Math.PI * 2 * i) / 8 + (Math.random() * 0.35);
      const dist = 26 + Math.random() * 34;
      dot.style.left = `${x}px`;
      dot.style.top = `${y}px`;
      dot.style.background = colors[i % colors.length];
      dot.style.setProperty('--tx', `${Math.round(Math.cos(ang) * dist)}px`);
      dot.style.setProperty('--ty', `${Math.round(Math.sin(ang) * dist)}px`);
      dot.style.setProperty('--rot', `${Math.round(Math.random() * 180 - 90)}deg`);
      sparkLayer.appendChild(dot);
      setTimeout(() => dot.remove(), 650);
    }
  }

  function applySkin(skinId) {
    const idx = SITE_SKINS.findIndex((s) => s.id === skinId);
    activeSkinIdx = idx >= 0 ? idx : 0;
    const spec = SITE_SKINS[activeSkinIdx];
    root.setAttribute('data-skin', spec.id);
    if (themeSwatchDot) themeSwatchDot.style.background = spec.dot;
    if (themeCycleName) themeCycleName.textContent = spec.label;
    document.querySelectorAll('.pal-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.skin === spec.id);
    });
    try {
      localStorage.setItem('bounze_site_skin', spec.id);
    } catch (_) {}
    if (window.BounzyEngine && typeof window.BounzyEngine.setAllDark === 'function') {
      window.BounzyEngine.setAllDark(spec.dark);
    }
  }
  const spawnSparks = burstSparks;

  function initThemeSkins() {
    let saved = 'paper';
    try {
      saved = localStorage.getItem('bounze_site_skin') || 'paper';
    } catch (_) {}
    applySkin(saved);

    if (themeCycleBtn) {
      themeCycleBtn.addEventListener('click', (e) => {
        const next = SITE_SKINS[(activeSkinIdx + 1) % SITE_SKINS.length];
        applySkin(next.id);
        burstSparks(e.clientX, e.clientY);
      });
    }
    document.querySelectorAll('.pal-btn').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        applySkin(btn.dataset.skin);
        burstSparks(e.clientX, e.clientY);
      });
    });
  }

  function initScrollMeter() {
    if (!scrollMeterFill) return;
    const update = () => {
      const h = document.documentElement.scrollHeight - window.innerHeight;
      const pct = h > 0 ? Math.min(100, Math.max(0, (window.scrollY / h) * 100)) : 0;
      scrollMeterFill.style.width = `${pct.toFixed(1)}%`;
    };
    window.addEventListener('scroll', update, { passive: true });
    update();
  }

  function initKineticHeadline() {
    if (!kineticFlipWord) return;
    setInterval(() => {
      kineticIdx = (kineticIdx + 1) % KINETIC_WORDS.length;
      const next = KINETIC_WORDS[kineticIdx];
      kineticFlipWord.classList.add('swapping');
      setTimeout(() => {
        kineticFlipWord.textContent = next.text;
        kineticFlipWord.style.background = next.bg;
        kineticFlipWord.classList.remove('swapping');
      }, 220);
    }, 2600);
  }

  function playSynthPulse(vibe) {
    if (!isAudioOn || !isSpinning) return;
    const AudioCtor = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtor) return;
    if (!audioCtx) audioCtx = new AudioCtor();
    if (audioCtx.state === 'suspended') audioCtx.resume();

    const now = audioCtx.currentTime;
    const freq = vibe.notes[beatStep % vibe.notes.length];
    beatStep++;

    const osc = audioCtx.createOscillator();
    const gain = audioCtx.createGain();
    osc.type = vibe.id === 'rock' ? 'sawtooth' : (vibe.id === 'lofi' || vibe.id === 'ballad' ? 'sine' : 'triangle');
    osc.frequency.setValueAtTime(freq, now);

    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.exponentialRampToValueAtTime(0.05, now + 0.02);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.24);

    osc.connect(gain);
    gain.connect(audioCtx.destination);
    osc.start(now);
    osc.stop(now + 0.26);
  }

  function restartBeatEngine() {
    if (beatTimer) clearInterval(beatTimer);
    if (!isAudioOn || !isSpinning) return;
    const vibe = VIBES[activeVibeIdx];
    const intervalMs = Math.max(220, Math.round((60000 / vibe.bpm) / 2));
    playSynthPulse(vibe);
    beatTimer = setInterval(() => playSynthPulse(VIBES[activeVibeIdx]), intervalMs);
  }

  function renderSyncedLyricSweep(vibe) {
    if (!deckLyricWords) return;
    if (lyricWordTimer) clearInterval(lyricWordTimer);
    const words = vibe.lyric.split(' ');
    activeWordIdx = 0;
    deckLyricWords.innerHTML = '';
    words.forEach((w, idx) => {
      const span = document.createElement('span');
      span.className = 'l-word' + (idx === 0 ? ' active' : '');
      span.textContent = w;
      deckLyricWords.appendChild(span);
    });
    const wordStepMs = Math.max(260, Math.round(60000 / vibe.bpm));
    lyricWordTimer = setInterval(() => {
      if (!isSpinning) return;
      activeWordIdx = (activeWordIdx + 1) % words.length;
      const nodes = deckLyricWords.querySelectorAll('.l-word');
      nodes.forEach((el, idx) => {
        el.classList.toggle('past', idx < activeWordIdx);
        el.classList.toggle('active', idx === activeWordIdx);
      });
    }, wordStepMs);
  }

  function buildEqBars() {
    if (deckEqBars) {
      deckEqBars.innerHTML = '';
      for (let i = 0; i < 16; i++) {
        const bar = document.createElement('span');
        bar.className = 'eq-bar';
        bar.style.setProperty('--eq-dur', `${(0.4 + ((i * 19) % 7) * 0.08).toFixed(2)}s`);
        bar.style.setProperty('--eq-delay', `${((i * 0.07) % 0.6).toFixed(2)}s`);
        bar.style.setProperty('--eq-peak', `${46 + ((i * 29) % 52)}%`);
        deckEqBars.appendChild(bar);
      }
    }
    if (widgetEqBars) {
      widgetEqBars.innerHTML = '';
      for (let i = 0; i < 8; i++) {
        const bar = document.createElement('span');
        bar.style.setProperty('--eq-dur', `${(0.45 + ((i * 13) % 5) * 0.09).toFixed(2)}s`);
        bar.style.setProperty('--eq-delay', `${(i * 0.08).toFixed(2)}s`);
        bar.style.setProperty('--eq-peak', `${48 + ((i * 23) % 48)}%`);
        widgetEqBars.appendChild(bar);
      }
    }
  }

  function setDeckVibe(idx) {
    activeVibeIdx = idx % VIBES.length;
    const vibe = VIBES[activeVibeIdx];
    const spec = window.BounzyEngine && window.BounzyEngine.MOODS[vibe.mood];

    if (vinylLabel) vinylLabel.style.background = vibe.accent;
    if (vinylDisc) {
      vinylDisc.style.borderColor = vibe.accent;
      vinylDisc.style.setProperty('--spin-dur', `${vibe.spinSec}s`);
    }
    if (deckBpmTag) deckBpmTag.textContent = `${vibe.bpm} BPM`;
    if (heroQuip) {
      heroQuip.textContent = spec ? spec.quip : vibe.label;
      heroQuip.style.background = vibe.accent;
    }
    if (widgetTrackTitle) widgetTrackTitle.textContent = vibe.title;
    if (widgetTrackSub) widgetTrackSub.textContent = vibe.sub;
    if (widgetLyricPill) widgetLyricPill.textContent = vibe.lyric;

    if (window.BounzyEngine && heroBounzy) {
      window.BounzyEngine.setMood(heroBounzy, vibe.mood);
      window.BounzyEngine.poke(heroBounzy);
    }
    if (vibePads) {
      vibePads.querySelectorAll('.vibe-pad').forEach((pad, i) => {
        const active = i === activeVibeIdx;
        pad.classList.toggle('active', active);
        pad.setAttribute('aria-selected', active ? 'true' : 'false');
      });
    }
    renderSyncedLyricSweep(vibe);
    restartBeatEngine();
  }

  function initDeck() {
    buildEqBars();
    if (vibePads) {
      vibePads.innerHTML = '';
      VIBES.forEach((v, idx) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'vibe-pad' + (idx === activeVibeIdx ? ' active' : '');
        btn.textContent = v.label;
        btn.setAttribute('role', 'tab');
        btn.setAttribute('aria-selected', idx === activeVibeIdx ? 'true' : 'false');
        btn.addEventListener('click', (e) => {
          setDeckVibe(idx);
          burstSparks(e.clientX, e.clientY);
        });
        vibePads.appendChild(btn);
      });
    }
    if (deckSpinBtn) {
      deckSpinBtn.addEventListener('click', () => {
        isSpinning = !isSpinning;
        deckSpinBtn.setAttribute('aria-pressed', isSpinning ? 'true' : 'false');
        if (deckSpinLabel) deckSpinLabel.textContent = isSpinning ? 'PLAY' : 'PAUSE';
        if (vinylDisc) vinylDisc.classList.toggle('spinning', isSpinning);
        if (widgetDisc) widgetDisc.classList.toggle('spinning', isSpinning);
        document.querySelectorAll('.tape-spool').forEach((s) => s.classList.toggle('spinning', isSpinning));
        if (tonearm) tonearm.classList.toggle('playing', isSpinning);
        if (deckEqBars) deckEqBars.classList.toggle('paused', !isSpinning);
        restartBeatEngine();
      });
    }
    if (deckAudioBtn) {
      deckAudioBtn.addEventListener('click', () => {
        isAudioOn = !isAudioOn;
        deckAudioBtn.setAttribute('aria-pressed', isAudioOn ? 'true' : 'false');
        if (deckAudioLabel) deckAudioLabel.textContent = isAudioOn ? 'ON' : 'SYNTH';
        restartBeatEngine();
      });
    }
    if (window.BounzyEngine && heroBounzy) {
      window.BounzyEngine.attach(heroBounzy, { mood: VIBES[0].mood, dark: true, lockDark: true });
      heroBounzy.addEventListener('click', (e) => {
        setDeckVibe(activeVibeIdx + 1);
        burstSparks(e.clientX, e.clientY);
      });
    }
    setDeckVibe(0);
  }
  const applyVibe = setDeckVibe;

  function initLab() {
    const tabs = document.querySelectorAll('.lab-tab');
    const panels = {
      globe: document.getElementById('labGlobe'),
      audiophile: document.getElementById('labAudiophile'),
      lyrics: document.getElementById('labLyrics'),
      karaoke: document.getElementById('labKaraoke'),
      shelves: document.getElementById('labShelves'),
      radar: document.getElementById('labRadar'),
      replay: document.getElementById('labReplay'),
      stages: document.getElementById('labStages')
    };

    tabs.forEach((tab) => {
      tab.addEventListener('click', () => {
        const key = tab.dataset.lab;
        tabs.forEach((t) => {
          const on = t.dataset.lab === key;
          t.classList.toggle('active', on);
          t.setAttribute('aria-selected', on ? 'true' : 'false');
        });
        Object.entries(panels).forEach(([k, el]) => {
          if (el) el.classList.toggle('hidden', k !== key);
        });
      });
    });

    const vocalBase = [42, 65, 86, 94, 78, 88, 96, 82, 74, 90, 84, 62, 50, 38];
    const instBase = [66, 78, 60, 74, 88, 70, 62, 84, 92, 68, 76, 86, 72, 64];

    function buildWaveLane(container, count, color) {
      if (!container) return;
      container.innerHTML = '';
      for (let i = 0; i < count; i++) {
        const el = document.createElement('span');
        el.className = 'mini-bar';
        el.style.background = color;
        container.appendChild(el);
      }
    }

    buildWaveLane(vocalWaveBars, vocalBase.length, '#FF9DE2');
    buildWaveLane(instWaveBars, instBase.length, '#CCFF00');

    function updateKaraokeVisuals() {
      const pct = Number(karaokeFader ? karaokeFader.value : 92);
      const frac = pct / 100;
      if (karaokePct) karaokePct.textContent = `${pct}%`;
      if (nullDbValue) nullDbValue.textContent = pct === 0 ? '0.0 dB' : `-${(frac * 35.2).toFixed(1)} dB`;
      if (instPresValue) instPresValue.textContent = `${Math.round(99 - frac * 2)}% WIDE`;
      if (karaokeModeValue) {
        karaokeModeValue.textContent = pct >= 80 ? 'INSTRUMENTAL' : pct >= 35 ? 'GUIDE VOCAL' : 'ORIGINAL MIX';
      }
      if (vocalWaveBars) {
        vocalWaveBars.querySelectorAll('.mini-bar').forEach((bar, i) => {
          const jitter = Math.sin(Date.now() * 0.006 + i * 0.9) * 8;
          const h = Math.max(6, Math.round((vocalBase[i] + jitter) * (1 - frac * 0.9)));
          bar.style.height = `${h}%`;
          bar.style.opacity = String(Math.max(0.22, 1 - frac * 0.72));
        });
      }
      if (instWaveBars) {
        instWaveBars.querySelectorAll('.mini-bar').forEach((bar, i) => {
          const jitter = Math.cos(Date.now() * 0.0055 + i * 0.8) * 10;
          const h = Math.min(98, Math.max(24, Math.round(instBase[i] + jitter + frac * 6)));
          bar.style.height = `${h}%`;
        });
      }
    }

    if (karaokeFader) karaokeFader.addEventListener('input', updateKaraokeVisuals);
    updateKaraokeVisuals();
    setInterval(updateKaraokeVisuals, 180);

    function renderBooks() {
      if (!bookStage) return;
      bookStage.innerHTML = '';
      SHELF_BOOKS.forEach((bk, idx) => {
        const el = document.createElement('button');
        el.type = 'button';
        el.className = 'shelf-book';
        el.style.setProperty('--book-bg', bk.bg);
        el.style.setProperty('--book-ink', bk.ink);
        el.style.setProperty('--bh', `${bk.h}px`);
        if (idx === pulledBookIdx) el.classList.add('pulled');
        else if (idx === pulledBookIdx - 1) el.classList.add('lean-left');
        else if (idx === pulledBookIdx + 1) el.classList.add('lean-right');

        const title = document.createElement('span');
        title.className = 'book-spine-title';
        title.textContent = bk.title;
        const ribbon = document.createElement('span');
        ribbon.className = 'book-ribbon';
        el.append(title, ribbon);
        el.addEventListener('click', (e) => {
          pulledBookIdx = idx;
          if (shelfActiveInfo) shelfActiveInfo.textContent = `PULLED: ${bk.title} - ${bk.artist.toUpperCase()}`;
          renderBooks();
          burstSparks(e.clientX, e.clientY);
        });
        bookStage.appendChild(el);
      });
    }
    renderBooks();

    const codes = ['BNZ4', 'KTV9', 'POP7', 'AUX2', 'VIN8', 'SYNC'];
    let codeCursor = 0;
    function triggerBurst(msg) {
      if (radarScope) {
        radarScope.classList.remove('bursting');
        void radarScope.offsetWidth;
        radarScope.classList.add('bursting');
      }
      if (radarStatusText && msg) radarStatusText.textContent = msg;
    }

    document.querySelectorAll('.radar-peer').forEach((peerBtn) => {
      peerBtn.addEventListener('click', (e) => {
        const name = peerBtn.dataset.peer || 'Nearby Device';
        triggerBurst(`Connected directly to ${name} over local Wi-Fi NSD radar with zero IP typing.`);
        burstSparks(e.clientX, e.clientY);
      });
    });
    if (throwBurstBtn) {
      throwBurstBtn.addEventListener('click', (e) => {
        triggerBurst('Ricochet package sent: lossless audio + full tags + HD cover art + synced .lrc delivered.');
        burstSparks(e.clientX, e.clientY);
      });
    }
    if (newCodeBtn) {
      newCodeBtn.addEventListener('click', () => {
        codeCursor = (codeCursor + 1) % codes.length;
        if (demoRoomCode) demoRoomCode.textContent = codes[codeCursor];
      });
    }

    // Replay Period Switcher
    if (replayPills) {
      replayPills.querySelectorAll('[data-period]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const p = REPLAY_PERIODS[btn.dataset.period] || REPLAY_PERIODS.weekly;
          replayPills.querySelectorAll('[data-period]').forEach((b) => b.classList.toggle('active', b === btn));
          if (replayCard) replayCard.style.background = p.bg;
          if (replayPeriodBadge) replayPeriodBadge.textContent = p.badge;
          if (replayHours) replayHours.textContent = p.hours;
          if (replayPlays) replayPlays.textContent = p.plays;
          if (replayTopTrack) replayTopTrack.textContent = p.track;
          if (replayTopArtist) replayTopArtist.textContent = p.artist;
          burstSparks(e.clientX, e.clientY);
        });
      });
    }
  }

  function setPlaygroundMood(idx) {
    activePlayMoodIdx = idx % PLAYGROUND_MOODS.length;
    const item = PLAYGROUND_MOODS[activePlayMoodIdx];
    const spec = window.BounzyEngine && window.BounzyEngine.MOODS[item.id];
    if (playgroundStage) playgroundStage.style.background = item.bg;
    if (playgroundMoodCode) playgroundMoodCode.textContent = spec ? spec.label : item.label.toUpperCase();
    if (playgroundQuip) playgroundQuip.textContent = spec ? spec.quip : 'BOUNZE!';
    if (window.BounzyEngine && playgroundBounzy) {
      window.BounzyEngine.setMood(playgroundBounzy, item.id);
      window.BounzyEngine.poke(playgroundBounzy);
    }
    if (playgroundMoodGrid) {
      playgroundMoodGrid.querySelectorAll('.mood-chip').forEach((el, i) => {
        el.classList.toggle('active', i === activePlayMoodIdx);
      });
    }
  }

  function initPlayground() {
    if (playgroundMoodGrid) {
      playgroundMoodGrid.innerHTML = '';
      PLAYGROUND_MOODS.forEach((m, idx) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'mood-chip' + (idx === activePlayMoodIdx ? ' active' : '');
        btn.textContent = m.label;
        btn.addEventListener('click', (e) => {
          setPlaygroundMood(idx);
          burstSparks(e.clientX, e.clientY);
        });
        playgroundMoodGrid.appendChild(btn);
      });
    }
    if (window.BounzyEngine && playgroundBounzy) {
      window.BounzyEngine.attach(playgroundBounzy, { mood: PLAYGROUND_MOODS[0].id, dark: false, lockDark: true });
      playgroundBounzy.addEventListener('click', (e) => {
        window.BounzyEngine.poke(playgroundBounzy);
        burstSparks(e.clientX, e.clientY);
      });
    }
    if (pokeBounzyBtn && window.BounzyEngine && playgroundBounzy) {
      pokeBounzyBtn.addEventListener('click', (e) => {
        window.BounzyEngine.poke(playgroundBounzy);
        burstSparks(e.clientX, e.clientY);
      });
    }
    if (window.BounzyEngine && creatorBounzy) {
      const dark = SITE_SKINS[activeSkinIdx].dark;
      window.BounzyEngine.attach(creatorBounzy, { mood: 'SHADES_COOL', dark });
      creatorBounzy.addEventListener('click', (e) => {
        window.BounzyEngine.poke(creatorBounzy);
        burstSparks(e.clientX, e.clientY);
      });
    }
    setPlaygroundMood(0);
  }

  function renderIconsGrid() {
    if (!iconsGrid) return;
    iconsGrid.innerHTML = '';
    APP_ICONS.forEach((ic) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'icon-tile' + (ic.id === activeIconId ? ' active' : '');
      const img = document.createElement('img');
      img.src = `assets/icons/${ic.id}.svg`;
      img.alt = `${ic.name} app icon`;
      img.loading = 'lazy';
      const label = document.createElement('span');
      label.textContent = ic.name;
      btn.append(img, label);
      btn.addEventListener('click', (e) => {
        activeIconId = ic.id;
        const src = `assets/icons/${ic.id}.svg`;
        if (previewBigIcon) previewBigIcon.src = src;
        if (deckBrandIcon) deckBrandIcon.src = src;
        if (footerIcon) footerIcon.src = src;
        if (siteFavicon) siteFavicon.href = src;
        if (activeIconName) activeIconName.textContent = ic.name;
        if (activeIconDesc) activeIconDesc.textContent = ic.desc;
        burstSparks(e.clientX, e.clientY);
        renderIconsGrid();
      });
      iconsGrid.appendChild(btn);
    });
  }

  function initScrollReveals() {
    const els = document.querySelectorAll('.reveal');
    if (!('IntersectionObserver' in window)) {
      els.forEach((el) => el.classList.add('is-visible'));
      return;
    }
    const obs = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          obs.unobserve(entry.target);
        }
      });
    }, { threshold: 0.1 });
    els.forEach((el) => obs.observe(el));
  }

  function initCounters() {
    const counters = document.querySelectorAll('.counter[data-target]');
    counters.forEach((el) => {
      const target = Number(el.dataset.target || 0);
      if (!target) return;
      const start = performance.now();
      const dur = 850;
      const step = (now) => {
        const p = Math.min(1, (now - start) / dur);
        const eased = 1 - Math.pow(1 - p, 3);
        el.textContent = String(Math.max(1, Math.round(target * eased)));
        if (p < 1) requestAnimationFrame(step);
      };
      requestAnimationFrame(step);
    });
  }

  async function hydrateLatestRelease() {
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: 'application/vnd.github+json' }
      });
      if (!res.ok) return;
      const data = await res.json();
      const tag = data.tag_name || 'v1.1.0';
      const apkAsset = (data.assets || []).find((a) => (a.name || '').toLowerCase().endsWith('.apk'));
      const downloadUrl = apkAsset ? apkAsset.browser_download_url : (data.html_url || FALLBACK_URL);
      const sizeMb = apkAsset && apkAsset.size ? `${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB APK` : 'SIGNED APK';

      const navVer = document.getElementById('navVersionTag');
      const relTag = document.getElementById('releaseTag');
      const footerVer = document.getElementById('footerVersionChip');
      const sizeBadge = document.getElementById('apkSizeBadge');
      const dlBtn = document.getElementById('downloadApkBtn');
      if (navVer) navVer.textContent = tag;
      if (relTag) relTag.textContent = `${tag} RELEASE`;
      if (footerVer) footerVer.textContent = tag;
      if (sizeBadge) sizeBadge.textContent = sizeMb;
      if (dlBtn) dlBtn.href = downloadUrl;
    } catch (_) {
      // Fallback release link remains active
    }
  }

  initThemeSkins();
  initScrollMeter();
  initKineticHeadline();
  initDeck();
  initLab();
  initPlayground();
  renderIconsGrid();
  initScrollReveals();
  initCounters();
  hydrateLatestRelease();


  // Live 8-Widget Sync, 3D Pointer Tilt & Floating Quick Dock
  (function initBounzeSiteEnhancements() {
    const wBounzy = document.getElementById('widgetBounzy');
    const wIpodTitle = document.getElementById('widgetIpodTitle');
    const wHoloTitle = document.getElementById('widgetHoloTitle');
    const wMascotMood = document.getElementById('widgetMascotMood');
    const vuL = document.getElementById('vuNeedleL');
    const vuR = document.getElementById('vuNeedleR');
    const quickDock = document.getElementById('floatingQuickDock');
    const qSynth = document.getElementById('quickDockSynthBtn');
    const qTheme = document.getElementById('quickDockThemeBtn');

    if (wBounzy && window.BounzyEngine) {
      window.BounzyEngine.attach(wBounzy, { mood: 'DANCING_GROOVE' });
      wBounzy.addEventListener('click', () => window.BounzyEngine.poke(wBounzy));
    }

    setInterval(() => {
      const vibe = VIBES[activeVibeIdx] || VIBES[0];
      if (wIpodTitle && vibe) wIpodTitle.textContent = vibe.title;
      if (wHoloTitle && vibe) wHoloTitle.textContent = vibe.title;
      if (wMascotMood && vibe) {
        const sp = window.BounzyEngine && window.BounzyEngine.MOODS[vibe.mood];
        wMascotMood.textContent = sp ? sp.quip : 'GROOVIN!';
      }
      if (wBounzy && vibe && window.BounzyEngine) {
        window.BounzyEngine.setMood(wBounzy, isSpinning ? vibe.mood : 'SLEEPY_ZZZ');
      }
      if (vuL && vuR) {
        const angL = isSpinning ? (-32 + Math.random() * 68) : -40;
        const angR = isSpinning ? (-32 + Math.random() * 68) : -40;
        vuL.style.transform = `translateX(-50%) rotate(${angL.toFixed(1)}deg)`;
        vuR.style.transform = `translateX(-50%) rotate(${angR.toFixed(1)}deg)`;
      }
    }, 220);

    const liveDeck = document.getElementById('liveDeck');
    if (liveDeck && window.matchMedia('(pointer: fine)').matches) {
      liveDeck.addEventListener('mousemove', (e) => {
        const r = liveDeck.getBoundingClientRect();
        const nx = (e.clientX - r.left) / r.width - 0.5;
        const ny = (e.clientY - r.top) / r.height - 0.5;
        liveDeck.style.transform = `perspective(900px) rotateX(${(-ny * 5).toFixed(2)}deg) rotateY(${(nx * 6).toFixed(2)}deg)`;
      });
      liveDeck.addEventListener('mouseleave', () => {
        liveDeck.style.transform = '';
      });
    }

    if (quickDock) {
      const syncDock = () => {
        if (window.scrollY > 360) quickDock.classList.add('visible');
        else quickDock.classList.remove('visible');
      };
      window.addEventListener('scroll', syncDock, { passive: true });
      syncDock();
    }
    if (qSynth && deckAudioBtn) {
      qSynth.addEventListener('click', () => {
        deckAudioBtn.click();
        qSynth.textContent = isAudioOn ? 'MUTE' : 'SYNTH';
      });
    }
    if (qTheme && themeCycleBtn) {
      qTheme.addEventListener('click', () => themeCycleBtn.click());
    }
  })();



  // Site v2 Interactive Polish: All 8 Live Widgets, Stage Skins Lab & Replay Mascot
  (function initBounzeSiteV2Polish() {
    const replayBounzy = document.getElementById('replayBounzy');
    const wBounzy = document.getElementById('widgetBounzy');
    const wMascotCard = document.getElementById('widgetMascotCard');
    const wMascotTag = document.getElementById('widgetMascotTag');
    const wMascotMood = document.getElementById('widgetMascotMood');
    const wIpodWheel = document.getElementById('widgetIpodWheelBtn');
    const wIpodProg = document.getElementById('widgetIpodProg');
    const wIpodSub = document.getElementById('widgetIpodSub');
    const wHoloOuter = document.getElementById('widgetHoloOuter');
    const wHoloBadge = document.getElementById('widgetHoloBadge');
    const wHoloSub = document.getElementById('widgetHoloSub');
    const wVuCard = document.getElementById('widgetVuCard');
    const wVuBadge = document.getElementById('widgetVuBadge');
    const vuLedL = document.getElementById('vuLedL');
    const vuLedR = document.getElementById('vuLedR');
    const wTapeClock = document.getElementById('widgetTapeClock');
    const stagePreview = document.getElementById('stagePreviewBox');
    const stageBadge = document.getElementById('stageSkinBadge');
    const stageCenter = document.getElementById('stageVisualCenter');
    const stagePills = document.getElementById('stageSkinPills');

    if (replayBounzy && window.BounzyEngine) {
      window.BounzyEngine.attach(replayBounzy, { mood: 'REPLAY_HYPE_REVEAL', dark: false, lockDark: true });
      replayBounzy.addEventListener('click', () => window.BounzyEngine.poke(replayBounzy));
    }

    const widgetMoodCycle = ['PARTY_JAM_HOST', 'EUROVISION_STAGE_DIVA', 'KPOP_LIGHTSTICK_WAVE', 'BEAM_THROW_SEND', 'DANCING_GROOVE', 'DJ_SCRATCH', 'REPLAY_HYPE_REVEAL'];
    let widgetMoodIdx = 0;
    let manualWidgetMoodUntil = 0;
    if (wMascotCard && wBounzy && window.BounzyEngine) {
      wMascotCard.addEventListener('click', (e) => {
        widgetMoodIdx = (widgetMoodIdx + 1) % widgetMoodCycle.length;
        const mKey = widgetMoodCycle[widgetMoodIdx];
        manualWidgetMoodUntil = Date.now() + 8000;
        window.BounzyEngine.setMood(wBounzy, mKey);
        window.BounzyEngine.poke(wBounzy);
        const sp = window.BounzyEngine.MOODS[mKey];
        if (wMascotMood && sp) wMascotMood.textContent = sp.quip;
        if (wMascotTag && sp) wMascotTag.textContent = sp.label;
        spawnSparks(e.clientX, e.clientY);
      });
    }

    if (wIpodWheel) {
      wIpodWheel.addEventListener('click', (e) => {
        e.stopPropagation();
        activeVibeIdx = (activeVibeIdx + 1) % VIBES.length;
        if (typeof applyVibe === 'function') applyVibe(activeVibeIdx);
        spawnSparks(e.clientX, e.clientY);
      });
    }

    const holoStates = [
      { badge: 'LIMITED PRESS', sub: 'SIDE A | 24-BIT COLLECTOR' },
      { badge: 'TOP #1 PLAYED', sub: '142 PLAYS | ZERO SKIPS' },
      { badge: 'HI-RES FLAC', sub: '96 KHZ | STUDIO MASTER' }
    ];
    let holoIdx = 0;
    if (wHoloOuter) {
      wHoloOuter.addEventListener('click', (e) => {
        holoIdx = (holoIdx + 1) % holoStates.length;
        if (wHoloBadge) wHoloBadge.textContent = holoStates[holoIdx].badge;
        if (wHoloSub) wHoloSub.textContent = holoStates[holoIdx].sub;
        spawnSparks(e.clientX, e.clientY);
      });
    }

    let vuBoost = false;
    if (wVuCard) {
      wVuCard.addEventListener('click', (e) => {
        vuBoost = !vuBoost;
        if (wVuBadge) wVuBadge.textContent = vuBoost ? '+6 dB HOT' : '0 dB';
        spawnSparks(e.clientX, e.clientY);
      });
    }

    let tapeSeconds = 134;
    let tapeSide = 'SIDE A';
    const tapeWidget = document.querySelector('.w-cassette');
    if (tapeWidget) {
      tapeWidget.addEventListener('click', (e) => {
        tapeSide = tapeSide === 'SIDE A' ? 'SIDE B' : 'SIDE A';
        spawnSparks(e.clientX, e.clientY);
      });
    }

    let ipodPct = 36;
    setInterval(() => {
      if (isSpinning) {
        tapeSeconds = (tapeSeconds + 1) % 3600;
        ipodPct = (ipodPct + 2.5) % 100;
      }
      if (wTapeClock) {
        const mm = String(Math.floor(tapeSeconds / 60)).padStart(2, '0');
        const ss = String(tapeSeconds % 60).padStart(2, '0');
        wTapeClock.textContent = `${tapeSide} | ${mm}:${ss}`;
      }
      if (wIpodProg) wIpodProg.style.width = `${Math.max(8, ipodPct)}%`;
      const vibe = VIBES[activeVibeIdx] || VIBES[0];
      if (wIpodSub && vibe) wIpodSub.textContent = `NOW PLAYING | ${vibe.bpm} BPM`;
      if (vuLedL && vuLedR) {
        const hot = isSpinning && (vuBoost || Math.random() > 0.62);
        vuLedL.classList.toggle('peak', hot);
        vuLedR.classList.toggle('peak', hot && Math.random() > 0.25);
      }
    }, 650);

    const STAGE_RENDERERS = {
      vinyl: {
        label: 'VINYL TURNTABLE',
        cls: 'skin-vinyl',
        html: '<div class="stage-vinyl-platter spinning"><span></span></div>'
      },
      cassette: {
        label: 'CASSETTE DECK',
        cls: 'skin-cassette',
        html: '<div class="w-tape-box" style="width:100%;max-width:260px;"><span class="tape-spool spinning"></span><span class="tape-bridge">CHROME 90 | SIDE A</span><span class="tape-spool spinning"></span></div>'
      },
      cd: {
        label: 'CD JEWEL CASE',
        cls: 'skin-cd',
        html: '<div class="stage-vinyl-platter spinning" style="background:conic-gradient(#FFFBF0,#7CD4FF,#FF9DE2,#CCFF00,#FFFBF0);"><span></span></div>'
      },
      ipod: {
        label: 'CLICK-WHEEL PLAYER',
        cls: 'skin-ipod',
        html: '<div class="w-ipod-wheel" style="width:82px;height:82px;"><span style="width:26px;height:26px;"></span></div>'
      },
      poster: {
        label: 'EDITORIAL POSTER',
        cls: 'skin-poster',
        html: '<div style="border:2.5px solid #111;background:#FFFBF0;padding:12px 18px;border-radius:12px;box-shadow:4px 4px 0 #111;font-weight:900;text-align:center;">ISSUE 01 | SIDE A<br/><span style="font-size:0.75rem;opacity:0.75;">24-BIT STUDIO EDITION</span></div>'
      },
      visualizer: {
        label: 'BEAT VISUALIZER',
        cls: 'skin-visualizer',
        html: '<div style="display:flex;align-items:flex-end;gap:7px;height:86px;">' +
          [42, 74, 58, 86, 64, 80, 48, 70].map((h, i) =>
            `<span style="width:14px;height:${h}px;border-radius:5px;border:2px solid #111;background:${['#CCFF00','#FF4D9E','#7CD4FF','#FFD84D'][i%4]};"></span>`
          ).join('') + '</div>'
      }
    };

    if (stagePills && stagePreview && stageBadge && stageCenter) {
      stagePills.querySelectorAll('[data-stage]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const key = btn.dataset.stage;
          const spec = STAGE_RENDERERS[key];
          if (!spec) return;
          stagePills.querySelectorAll('[data-stage]').forEach((b) => b.classList.toggle('active', b === btn));
          stagePreview.className = `stage-preview-box ${spec.cls}`;
          stageBadge.textContent = spec.label;
          stageCenter.innerHTML = spec.html;
          spawnSparks(e.clientX, e.clientY);
        });
      });
    }
  })();


  (function initReplaySuspenseSim() {
    const btn = document.getElementById('launchReplaySimBtn');
    const card = document.getElementById('replayCard');
    const hours = document.getElementById('replayHours');
    const track = document.getElementById('replayTopTrack');
    const artist = document.getElementById('replayTopArtist');
    const badge = document.getElementById('replayPeriodBadge');
    if (!btn || !card) return;
    let busy = false;
    btn.addEventListener('click', (e) => {
      if (busy) return;
      busy = true;
      spawnSparks(e.clientX, e.clientY);
      const origH = hours ? hours.textContent : '18.4 HRS';
      const origT = track ? track.textContent : 'Starlight Overdrive';
      const origA = artist ? artist.textContent : 'Midnight Collective';
      const origB = badge ? badge.textContent : 'WEEKLY REPLAY';
      card.style.transform = 'scale(0.95) rotate(-1.5deg)';
      if (badge) badge.textContent = 'COUNTING PLAYS...';
      if (hours) hours.textContent = '3... 2... 1...';
      if (track) track.textContent = 'HOLD EVERYTHING';
      if (artist) artist.textContent = 'Loading your #1 obsession';
      setTimeout(() => {
        card.style.transform = 'scale(1.03) rotate(1.2deg)';
        if (badge) badge.textContent = 'REVEALED!';
        if (hours) hours.textContent = origH;
        if (track) track.textContent = origT;
        if (artist) artist.textContent = origA;
        const rect = card.getBoundingClientRect();
        spawnSparks(rect.left + rect.width * 0.5, rect.top + rect.height * 0.4);
        setTimeout(() => {
          card.style.transform = '';
          if (badge) badge.textContent = origB;
          busy = false;
        }, 900);
      }, 950);
    });
  })();



  // Site v3: Hero Fading Phrases, Interactive Lab Bounzy, Auto-Choreo & Stage Swatches
  (function initBounzeSiteV3() {
    const fadeEl = document.getElementById('heroFadingPhrase');
    const phrases = [
      '4-Stem Studio Karaoke & Audiophile Signal Path',
      '38+ Lyrics Sources with CJK Phonetics & Translation',
      'Edge-to-Edge 3D World Broadcast Globe & Radio DVR',
      'Open Aux Speaker Array & Ricochet P2P Transfers',
      'Bounceback Stories, Listening Stats & 36 Live Widgets',
      '16 Redesigned Neo-Brutalist Android App Icons'
    ];
    let pIdx = 0;
    if (fadeEl) {
      setInterval(() => {
        fadeEl.classList.add('fading-out');
        setTimeout(() => {
          pIdx = (pIdx + 1) % phrases.length;
          fadeEl.textContent = phrases[pIdx];
          fadeEl.classList.remove('fading-out');
        }, 280);
      }, 3100);
    }

    const labBounzy = document.getElementById('labBounzy');
    const labMoodByTab = {
      globe: 'SEARCH_DETECTIVE',
      audiophile: 'SHADES_COOL',
      lyrics: 'SINGING_KARAOKE',
      karaoke: 'SINGING_KARAOKE',
      shelves: 'DANCING_GROOVE',
      radar: 'PARTY_JAM_HOST',
      replay: 'REPLAY_HYPE_REVEAL',
      stages: 'DJ_SCRATCH'
    };
    if (labBounzy && window.BounzyEngine) {
      window.BounzyEngine.attach(labBounzy, { mood: 'SEARCH_DETECTIVE' });
      labBounzy.addEventListener('click', (e) => {
        window.BounzyEngine.poke(labBounzy);
        spawnSparks(e.clientX, e.clientY);
      });
      document.querySelectorAll('.lab-tab').forEach((tab) => {
        tab.addEventListener('click', () => {
          const m = labMoodByTab[tab.dataset.lab] || 'DANCING_GROOVE';
          window.BounzyEngine.setMood(labBounzy, m);
          window.BounzyEngine.poke(labBounzy);
        });
      });
    }

    const autoBtn = document.getElementById('autoChoreoBtn');
    const bgSwatches = document.getElementById('stageBgSwatches');
    let autoDanceOn = true;
    if (autoBtn) {
      autoBtn.addEventListener('click', (e) => {
        autoDanceOn = !autoDanceOn;
        autoBtn.textContent = autoDanceOn ? 'Auto Dance: ON' : 'Auto Dance: OFF';
        autoBtn.setAttribute('aria-pressed', String(autoDanceOn));
        spawnSparks(e.clientX, e.clientY);
      });
    }
    setInterval(() => {
      if (!autoDanceOn || !playgroundBounzy || !window.BounzyEngine) return;
      const btns = playgroundMoodGrid ? Array.from(playgroundMoodGrid.querySelectorAll('button')) : [];
      if (btns.length > 0) {
        const nextIdx = (activePlayMoodIdx + 1) % btns.length;
        btns[nextIdx].click();
      }
    }, 3400);

    if (bgSwatches && playgroundStage) {
      bgSwatches.querySelectorAll('.s-swatch').forEach((sw) => {
        sw.addEventListener('click', (e) => {
          bgSwatches.querySelectorAll('.s-swatch').forEach((b) => b.classList.toggle('active', b === sw));
          playgroundStage.style.background = sw.dataset.bg || '#CCFF00';
          if (playgroundBounzy && window.BounzyEngine) window.BounzyEngine.poke(playgroundBounzy);
          spawnSparks(e.clientX, e.clientY);
        });
      });
    }
  })();


  // Interactive Pro Labs: 3D Broadcast Globe, Signal Path + 4-Stem, Lyrics + Story Studio
  (function initProLabsV12() {
    // 1. 3D Neo-Brutalist World Broadcast Globe + Pure-SVG Vector Flags
    const globeCanvas = document.getElementById('globeCanvas');
    const flagsGrid = document.getElementById('globeFlagsGrid');
    const regionLabel = document.getElementById('globeActiveRegion');
    const stationHeading = document.getElementById('globeStationHeading');
    const stationList = document.getElementById('globeStationList');
    const dvrBtn = document.getElementById('globeDvrToggle');
    const dvrBadge = document.getElementById('globeDvrBadge');

    const COUNTRIES = [
      { code: 'PH', name: 'Philippines', lat: 12.9, lon: 121.8, flag: '<rect width="24" height="8" fill="#0038A8"/><rect y="8" width="24" height="8" fill="#CE1126"/><polygon points="0,0 10,8 0,16" fill="#FFFFFF"/><circle cx="3.6" cy="8" r="2" fill="#FCD116"/>', stations: [['A2Z Live TV', 'IPTV | PH'], ['DZRH News Radio', 'RADIO | ICY'], ['Wish 107.5 FM', 'RADIO | LIVE']] },
      { code: 'JP', name: 'Japan', lat: 36.2, lon: 138.2, flag: '<rect width="24" height="16" fill="#FFFFFF"/><circle cx="12" cy="8" r="4.6" fill="#BC002D"/>', stations: [['NHK World TV', 'IPTV | HD'], ['J-Pop Sakura FM', 'RADIO | ICY'], ['Shibuya City Pop', 'RADIO | FLAC']] },
      { code: 'KR', name: 'South Korea', lat: 36.5, lon: 127.8, flag: '<rect width="24" height="16" fill="#FFFFFF"/><circle cx="12" cy="8" r="4.2" fill="#CD2E3A"/><path d="M7.8,8 A4.2,4.2 0 0,0 16.2,8" fill="#0047A0"/>', stations: [['Arirang TV Global', 'IPTV | FAST'], ['KBS Cool FM', 'RADIO | ICY'], ['Seoul Indie Stream', 'RADIO | LIVE']] },
      { code: 'TW', name: 'Taiwan', lat: 23.7, lon: 121.0, flag: '<rect width="24" height="16" fill="#FE0000"/><rect width="12" height="8.5" fill="#000095"/><circle cx="6" cy="4.2" r="2.2" fill="#FFFFFF"/>', stations: [['FTV News Live', 'IPTV | TW'], ['ICRT Taipei FM', 'RADIO | ICY'], ['Mandopop Gold TW', 'RADIO | LIVE']] },
      { code: 'US', name: 'United States', lat: 39.8, lon: -98.5, flag: '<rect width="24" height="16" fill="#B22234"/><rect y="2.6" width="24" height="2" fill="#FFF"/><rect y="6.6" width="24" height="2" fill="#FFF"/><rect y="10.6" width="24" height="2" fill="#FFF"/><rect width="11" height="8.6" fill="#3C3B6E"/>', stations: [['KEXP 90.3 Seattle', 'RADIO | ICY'], ['Pluto Music TV', 'FAST | LIVE'], ['SomaFM Groove Salad', 'RADIO | AAC']] },
      { code: 'GB', name: 'United Kingdom', lat: 54.0, lon: -2.0, flag: '<rect width="24" height="16" fill="#012169"/><path d="M0,0 L24,16 M24,0 L0,16" stroke="#FFF" stroke-width="2.5"/><path d="M12,0 V16 M0,8 H24" stroke="#FFF" stroke-width="4"/><path d="M12,0 V16 M0,8 H24" stroke="#C8102E" stroke-width="2.2"/>', stations: [['BBC World Service', 'RADIO | LIVE'], ['NTS Radio 1', 'RADIO | ICY'], ['Sky News Live', 'IPTV | UK']] },
      { code: 'FR', name: 'France', lat: 46.2, lon: 2.2, flag: '<rect width="8" height="16" fill="#002395"/><rect x="8" width="8" height="16" fill="#FFFFFF"/><rect x="16" width="8" height="16" fill="#ED2939"/>', stations: [['FIP Radio Paris', 'RADIO | ICY'], ['France 24 Live', 'IPTV | HD'], ['Nova La Nuit', 'RADIO | LIVE']] },
      { code: 'BR', name: 'Brazil', lat: -14.2, lon: -51.9, flag: '<rect width="24" height="16" fill="#009C3B"/><polygon points="12,2 21,8 12,14 3,8" fill="#FFDF00"/><circle cx="12" cy="8" r="3.2" fill="#002776"/>', stations: [['Bossa Jazz Brasil', 'RADIO | ICY'], ['TV Cultura SP', 'IPTV | BR'], ['MPB FM Rio', 'RADIO | LIVE']] }
    ];

    let activeCountry = COUNTRIES[0];
    let yaw = -2.1;
    let pitch = 0.22;
    let dragging = false;
    let lastX = 0;
    let lastY = 0;
    let dvrOn = false;

    function selectCountry(c) {
      activeCountry = c;
      yaw = -(c.lon * Math.PI) / 180;
      pitch = (c.lat * Math.PI) / 180 * 0.55;
      if (regionLabel) regionLabel.textContent = `${c.name.toUpperCase()} (${c.code})`;
      if (stationHeading) stationHeading.textContent = `${c.code} LIVE TV & RADIO`;
      if (stationList) {
        stationList.innerHTML = c.stations.map(([n, tag]) =>
          `<li><span>${n}</span><span class="station-tag">${tag}</span></li>`
        ).join('');
      }
      if (flagsGrid) {
        flagsGrid.querySelectorAll('.flag-chip').forEach((btn) => {
          btn.classList.toggle('active', btn.dataset.code === c.code);
        });
      }
    }

    if (flagsGrid) {
      flagsGrid.innerHTML = COUNTRIES.map((c) =>
        `<button type="button" class="flag-chip${c.code === activeCountry.code ? ' active' : ''}" data-code="${c.code}">` +
        `<svg class="flag-svg" viewBox="0 0 24 16" aria-hidden="true">${c.flag}</svg>` +
        `<span>${c.code}</span></button>`
      ).join('');
      flagsGrid.querySelectorAll('.flag-chip').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const found = COUNTRIES.find((x) => x.code === btn.dataset.code);
          if (found) selectCountry(found);
          burstSparks(e.clientX, e.clientY);
        });
      });
    }

    if (dvrBtn && dvrBadge) {
      dvrBtn.addEventListener('click', (e) => {
        dvrOn = !dvrOn;
        dvrBtn.textContent = dvrOn ? 'STOP DVR' : 'REC DVR';
        dvrBadge.textContent = dvrOn ? 'REC ICY AUTO-SPLIT' : 'RADIO DVR READY';
        dvrBadge.classList.toggle('recording', dvrOn);
        burstSparks(e.clientX, e.clientY);
      });
    }

    selectCountry(COUNTRIES[0]);

    if (globeCanvas) {
      const ctx = globeCanvas.getContext('2d');
      globeCanvas.addEventListener('pointerdown', (e) => {
        dragging = true;
        lastX = e.clientX;
        lastY = e.clientY;
        globeCanvas.setPointerCapture(e.pointerId);
      });
      globeCanvas.addEventListener('pointermove', (e) => {
        if (!dragging) return;
        yaw += (e.clientX - lastX) * 0.012;
        pitch = Math.max(-0.9, Math.min(0.9, pitch + (e.clientY - lastY) * 0.01));
        lastX = e.clientX;
        lastY = e.clientY;
      });
      const endDrag = () => { dragging = false; };
      globeCanvas.addEventListener('pointerup', endDrag);
      globeCanvas.addEventListener('pointercancel', endDrag);

      function project(latDeg, lonDeg, r, cx, cy) {
        const lat = (latDeg * Math.PI) / 180;
        const lon = (lonDeg * Math.PI) / 180 + yaw;
        const x1 = Math.cos(lat) * Math.sin(lon);
        const y1 = Math.sin(lat);
        const z1 = Math.cos(lat) * Math.cos(lon);
        const y2 = y1 * Math.cos(pitch) - z1 * Math.sin(pitch);
        const z2 = y1 * Math.sin(pitch) + z1 * Math.cos(pitch);
        return { x: cx + x1 * r, y: cy - y2 * r, z: z2 };
      }

      function renderGlobe() {
        if (!document.hidden && ctx) {
          if (!dragging) yaw += 0.0045;
          const w = globeCanvas.width;
          const h = globeCanvas.height;
          const cx = w / 2;
          const cy = h / 2;
          const r = Math.min(w, h) * 0.42;
          ctx.clearRect(0, 0, w, h);

          // Sphere base
          ctx.beginPath();
          ctx.arc(cx, cy, r, 0, Math.PI * 2);
          ctx.fillStyle = '#192238';
          ctx.fill();
          ctx.lineWidth = 4;
          ctx.strokeStyle = '#CCFF00';
          ctx.stroke();

          // Latitude + Longitude Neo-Brutalist wireframe
          ctx.strokeStyle = 'rgba(124,212,255,0.28)';
          ctx.lineWidth = 1.4;
          for (let lat = -60; lat <= 60; lat += 30) {
            ctx.beginPath();
            let started = false;
            for (let lon = -180; lon <= 180; lon += 12) {
              const p = project(lat, lon, r, cx, cy);
              if (p.z > 0) {
                if (!started) { ctx.moveTo(p.x, p.y); started = true; }
                else ctx.lineTo(p.x, p.y);
              } else started = false;
            }
            ctx.stroke();
          }
          for (let lon = 0; lon < 360; lon += 30) {
            ctx.beginPath();
            let started = false;
            for (let lat = -84; lat <= 84; lat += 10) {
              const p = project(lat, lon, r, cx, cy);
              if (p.z > 0) {
                if (!started) { ctx.moveTo(p.x, p.y); started = true; }
                else ctx.lineTo(p.x, p.y);
              } else started = false;
            }
            ctx.stroke();
          }

          // Country Beacons
          COUNTRIES.forEach((c) => {
            const p = project(c.lat, c.lon, r, cx, cy);
            if (p.z <= 0.05) return;
            const isSel = c.code === activeCountry.code;
            ctx.beginPath();
            ctx.arc(p.x, p.y, isSel ? 8.5 : 5, 0, Math.PI * 2);
            ctx.fillStyle = isSel ? '#CCFF00' : '#FF9DE2';
            ctx.fill();
            ctx.lineWidth = 2.2;
            ctx.strokeStyle = '#111111';
            ctx.stroke();
            ctx.fillStyle = '#FFFFFF';
            ctx.font = '800 10px "JetBrains Mono", monospace';
            ctx.fillText(c.code, p.x + 10, p.y + 4);
          });
        }
        requestAnimationFrame(renderGlobe);
      }
      requestAnimationFrame(renderGlobe);
    }

    // 2. Audiophile Signal Path + Fake-FLAC FFT + 4-Stem Mixer
    const signalPresetRow = document.getElementById('signalPresetRow');
    const signalBadge = document.getElementById('signalBadge');
    const signalScoreText = document.getElementById('signalScoreText');
    const signalChainSteps = document.getElementById('signalChainSteps');
    const signalVerdict = document.getElementById('signalVerdict');
    const fftCanvas = document.getElementById('fftCanvas');
    const stemsSliders = document.getElementById('stemsSliders');
    const stemsResetBtn = document.getElementById('stemsResetBtn');

    const PATHS = {
      dac: { badge: 'BIT-PERFECT', score: '99 / 100 FIDELITY', cutoff: 0.96, steps: ['FLAC 24-bit/96kHz', '32-Bit Float DSP', 'AutoEQ Harman', 'USB-C Direct DAC'], verdict: 'True 24-bit / 96 kHz lossless spectrum verified up to 22.1 kHz (DR11).' },
      ldac: { badge: 'HI-RES WIRELESS', score: '88 / 100 FIDELITY', cutoff: 0.86, steps: ['FLAC 24-bit/96kHz', 'LDAC 990 kbps', 'DVC -3.0 dB', 'Bluetooth Audio'], verdict: 'High-bitrate LDAC wireless path active with clean extension to 20.4 kHz.' },
      wired: { badge: 'LOSSLESS DIRECT', score: '94 / 100 FIDELITY', cutoff: 0.92, steps: ['WAV 16-bit/44.1kHz', 'AAudio Native', 'ReplayGain Album', '3.5mm Headphone'], verdict: 'Authentic CD-quality lossless PCM with zero resampling and full 22.05 kHz Nyquist.' },
      fake: { badge: 'FAKE FLAC WARNING', score: '41 / 100 FIDELITY', cutoff: 0.54, steps: ['FLAC Container', 'Brickwall @ 16.0 kHz', '128 kbps MP3 Transcode', 'Flagged'], verdict: 'Sharp brickwall cutoff detected at 16.0 kHz: file was upscaled from lossy MP3.' }
    };
    let activePath = PATHS.dac;

    function renderSignalPath(key) {
      activePath = PATHS[key] || PATHS.dac;
      if (signalBadge) signalBadge.textContent = activePath.badge;
      if (signalScoreText) signalScoreText.textContent = activePath.score;
      if (signalVerdict) signalVerdict.textContent = activePath.verdict;
      if (signalChainSteps) {
        signalChainSteps.innerHTML = activePath.steps.map((s, i) =>
          `<span class="signal-node${i === activePath.steps.length - 1 ? ' highlight' : ''}">${s}</span>`
        ).join('');
      }
      if (signalPresetRow) {
        signalPresetRow.querySelectorAll('[data-path]').forEach((b) => b.classList.toggle('active', b.dataset.path === key));
      }
    }
    if (signalPresetRow) {
      signalPresetRow.querySelectorAll('[data-path]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          renderSignalPath(btn.dataset.path);
          burstSparks(e.clientX, e.clientY);
        });
      });
    }
    renderSignalPath('dac');

    const STEMS = [
      { id: 'vocals', label: 'VOCALS', val: 15, color: '#FF9DE2' },
      { id: 'drums', label: 'DRUMS', val: 100, color: '#CCFF00' },
      { id: 'bass', label: 'BASS', val: 105, color: '#7CD4FF' },
      { id: 'other', label: 'OTHER / HARMONY', val: 100, color: '#FFD84D' }
    ];
    function renderStems() {
      if (!stemsSliders) return;
      stemsSliders.innerHTML = STEMS.map((st, idx) =>
        `<div class="stem-row">` +
        `<div class="stem-row-top"><span>${st.label}</span><span id="stemVal_${idx}">${st.val}%</span></div>` +
        `<input type="range" min="0" max="150" value="${st.val}" data-stem="${idx}" /></div>`
      ).join('');
      stemsSliders.querySelectorAll('input[type="range"]').forEach((inp) => {
        inp.addEventListener('input', () => {
          const i = Number(inp.dataset.stem);
          STEMS[i].val = Number(inp.value);
          const lbl = document.getElementById(`stemVal_${i}`);
          if (lbl) lbl.textContent = `${STEMS[i].val}%`;
        });
      });
    }
    renderStems();
    if (stemsResetBtn) {
      stemsResetBtn.addEventListener('click', () => {
        STEMS.forEach((s) => { s.val = 100; });
        renderStems();
      });
    }

    if (fftCanvas) {
      const fctx = fftCanvas.getContext('2d');
      function renderFft(now) {
        if (!document.hidden && fctx) {
          const w = fftCanvas.width;
          const h = fftCanvas.height;
          fctx.clearRect(0, 0, w, h);
          const bars = 36;
          const bw = (w - 16) / bars;
          const cutIdx = Math.floor(bars * activePath.cutoff);
          for (let i = 0; i < bars; i++) {
            const active = i <= cutIdx;
            const wave = Math.sin(now * 0.005 + i * 0.55) * 0.18 + Math.cos(now * 0.003 + i * 0.3) * 0.14;
            const base = active ? Math.max(0.18, 0.85 - (i / bars) * 0.52 + wave) : 0.04;
            const bh = Math.round(base * (h - 20));
            fctx.fillStyle = !active ? '#2B3042' : (activePath === PATHS.fake && i > cutIdx - 3 ? '#FF4D6D' : '#CCFF00');
            fctx.fillRect(8 + i * bw, h - 10 - bh, Math.max(3, bw - 3), bh);
          }
          // Cutoff marker
          const cx = 8 + cutIdx * bw;
          fctx.strokeStyle = activePath === PATHS.fake ? '#FF4D6D' : '#7CD4FF';
          fctx.lineWidth = 2;
          fctx.beginPath();
          fctx.moveTo(cx, 6);
          fctx.lineTo(cx, h - 6);
          fctx.stroke();
        }
        requestAnimationFrame(renderFft);
      }
      requestAnimationFrame(renderFft);
    }

    // 3. 38+ Lyrics + Phonetic Romanization + 9:16 Lyric Story Studio
    const dictWordStage = document.getElementById('dictWordStage');
    const dictWordHead = document.getElementById('dictWordHead');
    const dictSourceBadge = document.getElementById('dictSourceBadge');
    const dictMeaningText = document.getElementById('dictMeaningText');
    const lyricStoryCard = document.getElementById('lyricStoryCard');
    const lyricStoryQuote = document.getElementById('lyricStoryQuote');
    const storyThemePills = document.getElementById('storyThemePills');

    const WORDS = [
      { word: '桜', reading: 'Sakura', src: 'JP ROMAJI | KANJI GUARD', def: 'Japanese Kanji reading preserved as Romaji instead of being misread as Chinese Hanzi.', quote: 'Under neon cherry blossoms, every beat hits crystal clear.' },
      { word: '回憶', reading: 'Huiyi (zh-TW)', src: 'TAIWAN MANDARIN | ZH-TW', def: 'Traditional Chinese Taiwan pronunciation and translation kept distinct from Simplified zh-CN.', quote: 'Every cassette replay brings back those golden memories.' },
      { word: '별빛', reading: 'Byeolbit', src: 'KOREAN HANGUL | ROMANIZED', def: 'Phonologically romanized Korean with natural batchim flow for sing-along lyrics.', quote: 'Chasing starlight across the midnight stage.' },
      { word: '夜空', reading: 'Yozora', src: 'JP ROMAJI | KANJI GUARD', def: 'Natural Japanese Romaji line paired with syllable-level word highlighting.', quote: 'Singing straight into the open night sky.' },
      { word: '青春', reading: 'Qingchun (zh-TW)', src: 'TAIWAN MANDARIN | ZH-TW', def: 'Synchronized Mandarin Pinyin line locked to exact TTML and QRC timings.', quote: 'Turn the volume up for our brightest youth anthem.' }
    ];

    if (dictWordStage) {
      dictWordStage.innerHTML = WORDS.map((w, idx) =>
        `<button type="button" class="dict-word-chip${idx === 0 ? ' active' : ''}" data-widx="${idx}">${w.word}</button>`
      ).join('');
      dictWordStage.querySelectorAll('.dict-word-chip').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const item = WORDS[Number(btn.dataset.widx)] || WORDS[0];
          dictWordStage.querySelectorAll('.dict-word-chip').forEach((b) => b.classList.toggle('active', b === btn));
          if (dictWordHead) dictWordHead.textContent = `${item.word} (${item.reading})`;
          if (dictSourceBadge) dictSourceBadge.textContent = item.src;
          if (dictMeaningText) dictMeaningText.textContent = item.def;
          if (lyricStoryQuote) lyricStoryQuote.textContent = item.quote;
          burstSparks(e.clientX, e.clientY);
        });
      });
    }

    if (storyThemePills && lyricStoryCard) {
      storyThemePills.querySelectorAll('[data-stheme]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const cls = btn.dataset.stheme;
          storyThemePills.querySelectorAll('[data-stheme]').forEach((b) => b.classList.toggle('active', b === btn));
          lyricStoryCard.className = `lyric-story-preview ${cls}`;
          burstSparks(e.clientX, e.clientY);
        });
      });
    }
  })();

  // Interactive 12-Screen Ultra-HD Portrait Gallery + Fullscreen Lightbox
  (function initPortraitGallery() {
    const filters = document.getElementById('galleryFilters');
    const grid = document.getElementById('portraitGalleryGrid');
    const lightbox = document.getElementById('shotLightbox');
    if (!grid) return;

    const cards = Array.from(grid.querySelectorAll('.shot-card'));
    const lbImg = document.getElementById('lightboxImg');
    const lbTitle = document.getElementById('lightboxTitle');
    const lbCaption = document.getElementById('lightboxCaption');
    const lbCounter = document.getElementById('lightboxCounter');
    const lbFullLink = document.getElementById('lightboxFullLink');
    const lbClose = document.getElementById('lightboxCloseBtn');
    const lbBackdrop = document.getElementById('lightboxBackdrop');
    const lbPrev = document.getElementById('lightboxPrevBtn');
    const lbNext = document.getElementById('lightboxNextBtn');

    let currentIdx = 0;

    function openLightbox(idx) {
      if (!lightbox || !cards.length) return;
      currentIdx = (idx + cards.length) % cards.length;
      const card = cards[currentIdx];
      const img = card.querySelector('img');
      const title = card.querySelector('h3');
      const desc = card.querySelector('p');
      const src = img ? img.getAttribute('src') : '';
      if (lbImg) {
        lbImg.src = src;
        lbImg.alt = img ? img.alt : 'BOUNZE! showcase screen';
      }
      if (lbTitle) lbTitle.textContent = title ? title.textContent : '';
      if (lbCaption) lbCaption.textContent = desc ? desc.textContent : '';
      if (lbCounter) lbCounter.textContent = `${String(currentIdx + 1).padStart(2, '0')} / ${String(cards.length).padStart(2, '0')}`;
      if (lbFullLink) lbFullLink.href = src;
      lightbox.classList.remove('hidden');
      document.body.style.overflow = 'hidden';
    }

    function closeLightbox() {
      if (!lightbox) return;
      lightbox.classList.add('hidden');
      document.body.style.overflow = '';
    }

    if (filters) {
      filters.querySelectorAll('.gal-filter').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          const cat = btn.dataset.gcat || 'all';
          filters.querySelectorAll('.gal-filter').forEach((b) => b.classList.toggle('active', b === btn));
          cards.forEach((c) => {
            const match = cat === 'all' || c.dataset.gcat === cat;
            c.classList.toggle('is-hidden', !match);
          });
          burstSparks(e.clientX, e.clientY);
        });
      });
    }

    cards.forEach((card, idx) => {
      card.addEventListener('click', (e) => {
        burstSparks(e.clientX, e.clientY);
        openLightbox(idx);
      });
    });

    if (lbClose) lbClose.addEventListener('click', closeLightbox);
    if (lbBackdrop) lbBackdrop.addEventListener('click', closeLightbox);
    if (lbPrev) lbPrev.addEventListener('click', () => openLightbox(currentIdx - 1));
    if (lbNext) lbNext.addEventListener('click', () => openLightbox(currentIdx + 1));

    document.addEventListener('keydown', (e) => {
      if (!lightbox || lightbox.classList.contains('hidden')) return;
      if (e.key === 'Escape') closeLightbox();
      else if (e.key === 'ArrowLeft') openLightbox(currentIdx - 1);
      else if (e.key === 'ArrowRight') openLightbox(currentIdx + 1);
    });
  })();

  // Re-sync dark outlines now that all mascot canvases are attached
  applySkin(SITE_SKINS[activeSkinIdx].id);

})();
