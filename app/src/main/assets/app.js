(() => {
  'use strict';

  let state = 'default'; // default | running | stopped
  let elapsed = 0;
  let accumulated = 0;
  let startedAt = 0;
  let laps = [];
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

  function liveElapsed() {
    return state === 'running' ? accumulated + (Date.now() - startedAt) : elapsed;
  }

  function setKeepScreenOn(running) {
    try {
      if (window.Android && typeof window.Android.setStopwatchRunning === 'function') {
        window.Android.setStopwatchRunning(running);
      }
    } catch (_) {
      // The stopwatch still works if the bridge is unavailable.
    }
  }

  function renderTime() {
    elapsed = liveElapsed();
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
    if (state !== 'running') return;
    renderTime();
    updateLapDurations();
    animationId = requestAnimationFrame(tick);
  }

  function start() {
    if (state === 'running') return;
    startedAt = Date.now();
    state = 'running';
    setKeepScreenOn(true);
    renderControls();
    cancelAnimationFrame(animationId);
    animationId = requestAnimationFrame(tick);
  }

  function stop() {
    if (state !== 'running') return;
    accumulated += Date.now() - startedAt;
    elapsed = accumulated;
    state = 'stopped';
    setKeepScreenOn(false);
    cancelAnimationFrame(animationId);
    renderTime();
    renderControls();
    updateLapDurations();
  }

  function reset() {
    state = 'default';
    elapsed = 0;
    accumulated = 0;
    startedAt = 0;
    laps = [];
    setKeepScreenOn(false);
    cancelAnimationFrame(animationId);
    renderTime();
    renderControls();
    renderLaps();
  }

  function addLap() {
    if (state !== 'running') return;
    elapsed = liveElapsed();
    laps.unshift({
      number: laps.length + 1,
      liveAtCreation: elapsed
    });
    renderLaps();
  }

  startButton.addEventListener('click', start);
  stopButton.addEventListener('click', stop);
  resetButton.addEventListener('click', reset);
  lapButton.addEventListener('click', addLap);

  document.addEventListener('visibilitychange', () => {
    if (!document.hidden) {
      renderTime();
      updateLapDurations();
    }
  });

  renderTime();
  renderControls();
  renderLaps();
})();
