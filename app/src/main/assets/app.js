(() => {
  'use strict';

  let state = 'default'; // default | running | stopped
  let elapsed = 0;
  let currentLap = 0;
  let laps = [];
  let nativeMode = false;

  // Native snapshots are used as an accurate source of truth. Between
  // snapshots, requestAnimationFrame interpolates locally for smooth
  // centisecond updates in the UI.
  let nativeElapsedAtSnapshot = 0;
  let nativeLapAtSnapshot = 0;
  let nativeSnapshotAt = performance.now();

  // Browser-only fallback state (the Android APK uses the native source).
  let fallbackAccumulated = 0;
  let fallbackStartedAt = 0;
  let animationId = null;

  const mainTime = document.getElementById('time-main');
  const centiTime = document.getElementById('time-centi');
  const startButton = document.getElementById('start-btn');
  const stopButton = document.getElementById('stop-btn');
  const resetButton = document.getElementById('reset-btn');
  const lapButton = document.getElementById('lap-btn');
  const lapsSection = document.getElementById('laps-section');
  const lapsList = document.getElementById('laps-list');

  function formatTime(ms) {
    const totalMs = Math.max(0, ms);
    const minutes = Math.floor(totalMs / 60000);
    const seconds = Math.floor((totalMs % 60000) / 1000);
    const centiseconds = Math.floor((totalMs % 1000) / 10);
    return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}.${String(centiseconds).padStart(2, '0')}`;
  }

  function hasNativeBridge() {
    return Boolean(window.Android && typeof window.Android.getStopwatchState === 'function');
  }

  function liveElapsed() {
    if (state !== 'running') return elapsed;

    if (nativeMode) {
      return nativeElapsedAtSnapshot + (performance.now() - nativeSnapshotAt);
    }

    return fallbackAccumulated + (Date.now() - fallbackStartedAt);
  }

  function liveCurrentLap() {
    if (state !== 'running') return currentLap;

    if (nativeMode) {
      return nativeLapAtSnapshot + (performance.now() - nativeSnapshotAt);
    }

    return laps.length > 0 ? liveElapsed() - laps[0].liveAtCreation : liveElapsed();
  }

  function renderTime() {
    const [main, centi] = formatTime(elapsed).split('.');
    mainTime.textContent = main;
    centiTime.textContent = `.${centi}`;
  }

  function renderControls() {
    const running = state === 'running';
    const stopped = state === 'stopped';

    startButton.disabled = running;
    startButton.setAttribute('aria-label', stopped ? 'Resume' : 'Start');
    stopButton.classList.toggle('hidden', !running);
    lapButton.classList.toggle('hidden', !running);
    resetButton.classList.toggle('hidden', !stopped);
  }

  function renderLaps() {
    lapsSection.classList.toggle('hidden', laps.length === 0);
    lapsList.innerHTML = '';

    for (const lap of laps) {
      const row = document.createElement('div');
      row.className = 'lap-row';

      const number = document.createElement('span');
      number.className = 'lap-number';
      number.textContent = `#${lap.number}`;

      const created = document.createElement('span');
      created.className = 'lap-time';
      created.textContent = formatTime(lap.liveAtCreation);

      const onFor = document.createElement('span');
      onFor.className = 'lap-onfor';
      onFor.dataset.lapAt = String(lap.liveAtCreation);
      onFor.textContent = formatTime(elapsed - lap.liveAtCreation);

      row.append(number, created, onFor);
      lapsList.appendChild(row);
    }
  }

  function updateLapDurations() {
    document.querySelectorAll('.lap-onfor').forEach((element) => {
      const lapAt = Number(element.dataset.lapAt || 0);
      element.textContent = formatTime(elapsed - lapAt);
    });
  }

  function tick() {
    if (state !== 'running') {
      animationId = null;
      return;
    }

    elapsed = liveElapsed();
    currentLap = liveCurrentLap();
    renderTime();
    updateLapDurations();
    animationId = requestAnimationFrame(tick);
  }

  function updateAnimationState() {
    if (state === 'running') {
      if (animationId === null) {
        animationId = requestAnimationFrame(tick);
      }
    } else if (animationId !== null) {
      cancelAnimationFrame(animationId);
      animationId = null;
    }
  }

  function renderAll() {
    renderTime();
    renderControls();
    renderLaps();
    updateLapDurations();
    updateAnimationState();
  }

  function syncFromNative() {
    if (!hasNativeBridge()) return false;

    try {
      const snapshot = JSON.parse(window.Android.getStopwatchState());
      const nextLaps = snapshot.laps || [];
      const lapsChanged = JSON.stringify(laps) !== JSON.stringify(nextLaps);
      const stateChanged = state !== snapshot.state;

      nativeMode = true;
      state = snapshot.state;
      elapsed = Number(snapshot.elapsed || 0);
      currentLap = Number(snapshot.currentLap || 0);
      laps = nextLaps;

      nativeElapsedAtSnapshot = elapsed;
      nativeLapAtSnapshot = currentLap;
      nativeSnapshotAt = performance.now();

      renderTime();
      if (stateChanged) renderControls();
      if (lapsChanged) renderLaps();
      updateLapDurations();
      updateAnimationState();
      return true;
    } catch (_) {
      return false;
    }
  }

  function start() {
    if (state === 'running') return;

    if (hasNativeBridge()) {
      window.Android.startStopwatch();
      setTimeout(syncFromNative, 40);
      return;
    }

    fallbackStartedAt = Date.now();
    state = 'running';
    renderControls();
    updateAnimationState();
  }

  function stop() {
    if (state !== 'running') return;

    if (nativeMode && hasNativeBridge()) {
      window.Android.stopStopwatch();
      setTimeout(syncFromNative, 40);
      return;
    }

    fallbackAccumulated += Date.now() - fallbackStartedAt;
    elapsed = fallbackAccumulated;
    currentLap = laps.length > 0 ? elapsed - laps[0].liveAtCreation : elapsed;
    state = 'stopped';
    renderAll();
  }

  function reset() {
    if (nativeMode && hasNativeBridge()) {
      window.Android.resetStopwatch();
      setTimeout(syncFromNative, 40);
      return;
    }

    state = 'default';
    elapsed = 0;
    currentLap = 0;
    fallbackAccumulated = 0;
    fallbackStartedAt = 0;
    laps = [];
    renderAll();
  }

  function addLap() {
    if (state !== 'running') return;

    if (nativeMode && hasNativeBridge()) {
      window.Android.addLap();
      setTimeout(syncFromNative, 40);
      return;
    }

    elapsed = liveElapsed();
    laps.unshift({
      number: laps.length + 1,
      liveAtCreation: elapsed
    });
    currentLap = 0;
    renderLaps();
  }

  startButton.addEventListener('click', start);
  stopButton.addEventListener('click', stop);
  resetButton.addEventListener('click', reset);
  lapButton.addEventListener('click', addLap);

  document.addEventListener('visibilitychange', () => {
    if (!document.hidden) syncFromNative();
  });

  renderAll();
  syncFromNative();

  // This periodic snapshot corrects any drift and captures actions performed
  // from the notification. The visible timer itself is animated every frame.
  setInterval(syncFromNative, 500);
})();
