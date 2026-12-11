(() => {
  const API_BASE = 'https://abacus.jasoncameron.dev';
  const NAMESPACE = 'handoc-android-app-v2';

  function getKstDateString() {
    const now = new Date();
    const kstMs = now.getTime() + 9 * 60 * 60 * 1000;
    return new Date(kstMs).toISOString().slice(0, 10); // YYYY-MM-DD (KST)
  }

  function formatNumber(n) {
    if (typeof n !== 'number' || Number.isNaN(n)) return '-';
    return n.toLocaleString('ko-KR');
  }

  function updateStatElements(statKey, value) {
    document.querySelectorAll(`[data-stat="${statKey}"]`).forEach((el) => {
      el.textContent = formatNumber(value);
      el.dataset.rawValue = String(value);
    });
  }

  async function counterRequest(action, key, keepalive = false) {
    const url = `${API_BASE}/${action}/${encodeURIComponent(NAMESPACE)}/${encodeURIComponent(key)}`;
    try {
      const resp = await fetch(url, {
        method: 'GET',
        mode: 'cors',
        cache: 'no-store',
        keepalive
      });
      if (!resp.ok) return null;
      const data = await resp.json();
      return typeof data.value === 'number' ? data.value : null;
    } catch (_) {
      return null;
    }
  }

  async function initCounters() {
    const kstDate = getKstDateString();
    const dateBadge = document.getElementById('kst-date-badge');
    if (dateBadge) dateBadge.textContent = kstDate;

    const todayKey = `visits-day-${kstDate}`;
    const sessionFlag = `handoc_visited_${kstDate}`;
    const alreadyVisitedThisSession = sessionStorage.getItem(sessionFlag) === '1';

    const visitAction = alreadyVisitedThisSession ? 'get' : 'hit';
    const [totalVisits, todayVisits, totalDownloads] = await Promise.all([
      counterRequest(visitAction, 'visits-total'),
      counterRequest(visitAction, todayKey),
      counterRequest('get', 'downloads-total')
    ]);

    if (!alreadyVisitedThisSession && (totalVisits !== null || todayVisits !== null)) {
      sessionStorage.setItem(sessionFlag, '1');
    }

    updateStatElements('visits-total', totalVisits ?? 0);
    updateStatElements('visits-today', todayVisits ?? 0);
    updateStatElements('downloads-total', totalDownloads ?? 0);
  }

  function bindDownloadButtons() {
    document.querySelectorAll('.js-apk-download').forEach((btn) => {
      btn.addEventListener('click', () => {
        // Optimistic immediate UI increment
        const currentEl = document.querySelector('[data-stat="downloads-total"]');
        const currentVal = currentEl ? Number(currentEl.dataset.rawValue || '0') : 0;
        if (!Number.isNaN(currentVal)) {
          updateStatElements('downloads-total', currentVal + 1);
        }

        // Fire keepalive hit request so download clicks are never lost on navigation
        counterRequest('hit', 'downloads-total', true).then((confirmed) => {
          if (confirmed !== null) {
            updateStatElements('downloads-total', confirmed);
          }
        });
      });
    });
  }

  document.addEventListener('DOMContentLoaded', () => {
    bindDownloadButtons();
    initCounters();
  });
})();
