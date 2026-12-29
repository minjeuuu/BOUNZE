/**
 * BOUNZE! Web Studio Audio Visualizer, Synced LRC Engine & Open Aux Guest Client (ES2023)
 * Powers docs/share.html live ambient visualizers, synced lyric preview, and embedded WebView visualizer deck.
 */
(function (globalScope) {
  'use strict';

  class BounzeLrcParser {
    static parse(rawText) {
      if (!rawText || typeof rawText !== 'string') return [];
      const lines = [];
      const tagRegex = /\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]/g;
      for (const row of rawText.split(/\r?\n/)) {
        const timestamps = [];
        let match;
        tagRegex.lastIndex = 0;
        while ((match = tagRegex.exec(row)) !== null) {
          const mins = parseInt(match[1], 10) || 0;
          const secs = parseInt(match[2], 10) || 0;
          const fracStr = (match[3] || '0').padEnd(3, '0').slice(0, 3);
          const ms = parseInt(fracStr, 10) || 0;
          timestamps.push(mins * 60000 + secs * 1000 + ms);
        }
        const cleanText = row.replace(tagRegex, '').trim();
        if (timestamps.length > 0 && cleanText.length > 0) {
          for (const ts of timestamps) {
            lines.push({ timeMs: ts, text: cleanText });
          }
        }
      }
      return lines.sort((a, b) => a.timeMs - b.timeMs);
    }

    static activeIndexAt(parsedLines, positionMs) {
      if (!parsedLines || parsedLines.length === 0) return -1;
      let idx = -1;
      for (let i = 0; i < parsedLines.length; i++) {
        if (parsedLines[i].timeMs <= positionMs) idx = i;
        else break;
      }
      return idx;
    }
  }

  class BounzeWebCanvasVisualizer {
    constructor(canvasEl, options = {}) {
      this.canvas = canvasEl;
      this.ctx = canvasEl.getContext('2d');
      this.accent = options.accent || '#38BDF8';
      this.accent2 = options.accent2 || '#A78BFA';
      this.style = options.style || 'aurora';
      this.bars = new Float32Array(32);
      this.peaks = new Float32Array(32);
      this.phase = 0;
      this.rafId = 0;
      this.running = false;
      this.analyser = null;
      this.freqData = null;
    }

    attachAudioElement(audioEl) {
      try {
        const AudioCtx = window.AudioContext || window.webkitAudioContext;
        if (!AudioCtx) return false;
        const ac = new AudioCtx();
        const src = ac.createMediaElementSource(audioEl);
        const analyser = ac.createAnalyser();
        analyser.fftSize = 128;
        analyser.smoothingTimeConstant = 0.82;
        src.connect(analyser);
        analyser.connect(ac.destination);
        this.analyser = analyser;
        this.freqData = new Uint8Array(analyser.frequencyBinCount);
        return true;
      } catch (_) {
        return false;
      }
    }

    setStyle(nextStyle) {
      this.style = nextStyle;
    }

    start() {
      if (this.running) return;
      this.running = true;
      const tick = () => {
        if (!this.running) return;
        this.phase += 0.032;
        this.sampleSpectrum();
        this.render();
        this.rafId = requestAnimationFrame(tick);
      };
      this.rafId = requestAnimationFrame(tick);
    }

    stop() {
      this.running = false;
      if (this.rafId) cancelAnimationFrame(this.rafId);
    }

    sampleSpectrum() {
      if (this.analyser && this.freqData) {
        this.analyser.getByteFrequencyData(this.freqData);
        for (let i = 0; i < 32; i++) {
          const val = (this.freqData[i] || 0) / 255;
          this.bars[i] = this.bars[i] * 0.72 + val * 0.28;
          this.peaks[i] = Math.max(this.peaks[i] * 0.985, this.bars[i]);
        }
      } else {
        for (let i = 0; i < 32; i++) {
          const wave = 0.35 + 0.32 * Math.sin(this.phase * 1.4 + i * 0.38) + 0.18 * Math.cos(this.phase * 2.1 - i * 0.24);
          const shaped = Math.max(0.06, Math.min(0.95, wave * (1.0 - Math.abs(i - 14) / 26)));
          this.bars[i] = this.bars[i] * 0.80 + shaped * 0.20;
          this.peaks[i] = Math.max(this.peaks[i] * 0.99, this.bars[i]);
        }
      }
    }

    render() {
      const ctx = this.ctx;
      const w = this.canvas.width;
      const h = this.canvas.height;
      ctx.clearRect(0, 0, w, h);

      if (this.style === 'led') {
        const barW = (w - 32) / 32;
        for (let i = 0; i < 32; i++) {
          const x = 16 + i * barW;
          const bh = this.bars[i] * (h - 24);
          const grad = ctx.createLinearGradient(0, h, 0, 0);
          grad.addColorStop(0, this.accent);
          grad.addColorStop(0.65, this.accent2);
          grad.addColorStop(1, '#F472B6');
          ctx.fillStyle = grad;
          ctx.fillRect(x + 2, h - 10 - bh, Math.max(2, barW - 4), bh);
          const py = h - 12 - this.peaks[i] * (h - 24);
          ctx.fillStyle = '#FFFFFF';
          ctx.fillRect(x + 2, py, Math.max(2, barW - 4), 2.5);
        }
      } else {
        // Aurora layered harmonic ribbon
        for (let layer = 0; layer < 3; layer++) {
          ctx.beginPath();
          for (let i = 0; i < 32; i++) {
            const x = (i / 31) * w;
            const amp = this.bars[i] * h * (0.34 - layer * 0.06);
            const y = h * 0.56 - Math.sin(this.phase + i * 0.28 + layer * 1.1) * amp;
            if (i === 0) ctx.moveTo(x, y);
            else ctx.lineTo(x, y);
          }
          ctx.strokeStyle = layer === 0 ? this.accent : layer === 1 ? this.accent2 : '#F472B6';
          ctx.lineWidth = 3.2 - layer * 0.7;
          ctx.globalAlpha = 0.85 - layer * 0.22;
          ctx.stroke();
        }
        ctx.globalAlpha = 1;
      }
    }
  }

  class BounzeOpenAuxWebClient {
    static buildRelayUrl(roomCode) {
      const clean = String(roomCode || '').replace(/[^a-zA-Z0-9_-]/g, '').toLowerCase();
      return `https://ntfy.sh/bounze_party_${clean}/json?poll=1&since=10m`;
    }

    static async pollLatestRoomSnapshot(roomCode) {
      const url = BounzeOpenAuxWebClient.buildRelayUrl(roomCode);
      const res = await fetch(url, { cache: 'no-store' });
      if (!res.ok) return null;
      const text = await res.text();
      const lines = text.trim().split('\n').filter(Boolean);
      for (let i = lines.length - 1; i >= 0; i--) {
        try {
          const envelope = JSON.parse(lines[i]);
          if (envelope && envelope.message) {
            return JSON.parse(envelope.message);
          }
        } catch (_) {}
      }
      return null;
    }
  }

  globalScope.BounzeWebStudio = {
    LrcParser: BounzeLrcParser,
    CanvasVisualizer: BounzeWebCanvasVisualizer,
    OpenAuxClient: BounzeOpenAuxWebClient,
    version: '1.3.0',
  };
})(typeof window !== 'undefined' ? window : globalThis);
