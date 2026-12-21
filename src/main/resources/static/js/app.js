(() => {
  const $ = (selector) => document.querySelector(selector);
  const number = new Intl.NumberFormat(undefined, { maximumFractionDigits: 0 });
  const apiBase = String(window.CROWD_API_BASE_URL || '').replace(/\/+$/, '');
  const state = { events: [], eventId: localStorage.getItem('crowdclock.eventId'), editingEventId: null, dashboard: null, toastTimer: null };

  function authHeaders() {
    const token = sessionStorage.getItem('crowdclock.auth');
    return token ? { Authorization: `Basic ${token}` } : {};
  }

  function operatorSignedIn() {
    return Boolean(sessionStorage.getItem('crowdclock.auth'));
  }

  function syncAccessControls() {
    const signedIn = operatorSignedIn();
    document.body.classList.toggle('view-only', !signedIn);
    $('#operator-label').textContent = signedIn ? 'Event operator' : 'Public viewer';
    $('#operator-status').textContent = signedIn ? 'Signed in · this tab' : 'View only · sign in to manage';
    $('.avatar').textContent = signedIn ? 'OP' : 'VW';
    $('#signout-button').hidden = !signedIn;
    $('#new-event-button').innerHTML = signedIn ? '<span class="plus">+</span> New event' : 'Sign in to manage <span>→</span>';
    $('#delete-event-button').hidden = !signedIn || state.events.length === 0;
    $('#edit-event-button').hidden = !signedIn || !state.dashboard;
    $('#new-zone-button').hidden = !signedIn;
    $('#empty-add-zone').hidden = !signedIn;
  }

  function requestSignIn() {
    sessionStorage.removeItem('crowdclock.auth');
    syncAccessControls();
    openModal('login-modal');
  }

  function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
  }

  function formatTime(value) {
    if (!value) return 'just now';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return 'just now';
    const seconds = Math.max(0, Math.floor((Date.now() - date.getTime()) / 1000));
    if (seconds < 60) return 'just now';
    if (seconds < 3600) return `${Math.floor(seconds / 60)} min ago`;
    if (seconds < 86400) return `${Math.floor(seconds / 3600)} hr ago`;
    return date.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
  }

  function localDateValue(date = new Date()) {
    const offset = date.getTimezoneOffset() * 60000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 10);
  }

  function timeValue(value) {
    if (!value) return '';
    if (Array.isArray(value)) return `${String(value[0]).padStart(2, '0')}:${String(value[1]).padStart(2, '0')}`;
    return String(value).slice(0, 5);
  }

  function dateLabel(value) {
    if (!value) return 'Date not set';
    const date = new Date(`${value}T12:00:00`);
    return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString(undefined, { weekday: 'short', month: 'short', day: 'numeric' });
  }

  async function api(url, options = {}) {
    const response = await fetch(`${apiBase}${url}`, {
      ...options,
      headers: { 'Content-Type': 'application/json', ...authHeaders(), ...(options.headers || {}) }
    });
    if (response.status === 401) {
      requestSignIn();
      throw new Error('Sign in to access CrowdClock.');
    }
    if (!response.ok) {
      let message = `Request failed (${response.status})`;
      try { message = (await response.json()).message || message; } catch { /* keep fallback */ }
      throw new Error(message);
    }
    if (response.status === 204) return null;
    return response.json();
  }

  function showToast(message, isError = false) {
    const toast = $('#toast');
    toast.textContent = message;
    toast.classList.toggle('error', isError);
    toast.classList.add('visible');
    clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(() => toast.classList.remove('visible'), 2800);
  }

  function openModal(id) {
    const modal = document.getElementById(id);
    if (modal && !modal.open) modal.showModal();
  }

  function closeModal(id) {
    document.getElementById(id)?.close();
  }

  async function loadEvents() {
    state.events = await api('/api/events');
    syncAccessControls();
    const select = $('#event-select');
    select.innerHTML = state.events.map((event) =>
      `<option value="${event.id}">${escapeHtml(event.name)} · ${escapeHtml(event.venue)}</option>`
    ).join('');

    if (!state.events.length) {
      state.eventId = null;
      localStorage.removeItem('crowdclock.eventId');
      select.disabled = true;
      renderNoEvent();
      return;
    }

    select.disabled = false;
    const selectedStillExists = state.events.some((event) => String(event.id) === String(state.eventId));
    if (!selectedStillExists) state.eventId = state.events[0].id;
    select.value = String(state.eventId);
    localStorage.setItem('crowdclock.eventId', String(state.eventId));
    await loadDashboard();
  }

  async function loadDashboard() {
    if (!state.eventId) return;
    try {
      const dashboard = await api(`/api/events/${state.eventId}/dashboard`);
      state.dashboard = dashboard;
      renderDashboard(dashboard);
    } catch (error) {
      showToast(error.message, true);
    }
  }

  function renderNoEvent() {
    state.dashboard = null;
    $('#people-count').textContent = '0';
    $('#capacity-percent').textContent = '0';
    $('#capacity-used').textContent = '0';
    $('#capacity-total').textContent = '0';
    $('#capacity-bar').style.width = '0%';
    $('#queue-count').textContent = '0';
    $('#wait-count').textContent = '0';
    $('#last-updated').textContent = 'waiting for first event';
    $('#zone-total').textContent = '0 zones';
    $('#zone-grid').innerHTML = '';
    $('#zone-grid').hidden = true;
    $('#empty-zones').hidden = false;
    $('#alerts-list').innerHTML = '';
    $('#alerts-list').hidden = true;
    $('#alert-empty').hidden = false;
    $('#alert-count').textContent = '0';
    $('#side-alert-count').textContent = '0';
    $('#event-context-name').textContent = operatorSignedIn() ? 'Create your first SRU event' : 'No event data available yet';
    $('#event-context-detail').textContent = operatorSignedIn()
      ? 'Add a venue, organizing school, and schedule to get started.'
      : 'An event operator can create the first campus workspace.';
    $('#event-category').textContent = 'SRU CAMPUS';
    $('#expected-attendance').textContent = '—';
    $('#expected-progress-bar').style.width = '0%';
    $('#expected-progress-text').textContent = '— on site';
    $('#schedule-status').textContent = 'NO EVENT';
    $('#schedule-status').className = 'schedule-status completed';
    $('#edit-event-button').hidden = true;
    $('#event-form').reset();
    $('#event-date').value = localDateValue();
    $('#event-start').value = '09:00';
    $('#event-end').value = '17:00';
    $('#event-expected').value = '1000';
    $('#event-form-title').textContent = 'Create a campus event';
    $('#event-submit-button').innerHTML = 'Create event <span>→</span>';
    state.editingEventId = null;
    $('#new-zone-button').disabled = true;
    $('#empty-add-zone').disabled = true;
    renderChart([]);
    syncAccessControls();
    if (operatorSignedIn()) setTimeout(() => openModal('event-modal'), 250);
  }

  function renderDashboard(dashboard) {
    const { event, summary, zones, alerts, history } = dashboard;
    $('#new-zone-button').disabled = false;
    $('#empty-add-zone').disabled = false;
    $('#event-context-name').textContent = event.name;
    $('#event-category').textContent = (event.category || 'Campus event').toUpperCase();
    const schedule = event.startTime && event.endTime
      ? `${dateLabel(event.eventDate)} · ${timeValue(event.startTime)}–${timeValue(event.endTime)}`
      : `${dateLabel(event.eventDate)} · schedule not set`;
    $('#event-context-detail').textContent = `${event.venue} · ${event.organizingSchool || 'University-wide'} · ${schedule}`;
    $('#expected-attendance').textContent = event.expectedAttendance ? number.format(event.expectedAttendance) : 'Not set';
    const attendanceProgress = event.expectedAttendance
      ? Math.max(0, Math.round(summary.peopleInside * 100 / event.expectedAttendance)) : 0;
    $('#expected-progress-bar').style.width = `${Math.min(100, attendanceProgress)}%`;
    $('#expected-progress-text').textContent = event.expectedAttendance ? `${number.format(attendanceProgress)}% of target on site` : 'Set an attendance target';
    const scheduleStatus = $('#schedule-status');
    scheduleStatus.textContent = event.scheduleStatus || 'SCHEDULE TBD';
    scheduleStatus.className = `schedule-status ${event.scheduleStatus === 'LIVE NOW' ? 'live-now' : event.scheduleStatus === 'COMPLETED' ? 'completed' : 'upcoming'}`;
    $('#edit-event-button').hidden = !operatorSignedIn();
    $('#people-count').textContent = number.format(summary.peopleInside);
    $('#capacity-percent').textContent = number.format(summary.occupancyPercent);
    $('#capacity-used').textContent = number.format(summary.peopleInside);
    $('#capacity-total').textContent = number.format(summary.totalCapacity);
    $('#queue-count').textContent = number.format(summary.queuedPeople);
    $('#wait-count').textContent = number.format(summary.averageWaitMinutes);
    $('#zone-total').textContent = `${zones.length} ${zones.length === 1 ? 'zone' : 'zones'}`;
    $('#last-updated').textContent = formatTime(summary.lastUpdated);

    const capacityPercent = Math.min(100, Math.max(0, summary.occupancyPercent));
    $('#capacity-bar').style.width = `${capacityPercent}%`;
    const capacityState = $('#capacity-state');
    capacityState.className = 'metric-tag';
    if (summary.occupancyPercent >= 100) {
      capacityState.textContent = 'OVER CAPACITY'; capacityState.classList.add('critical');
    } else if (summary.occupancyPercent >= 80) {
      capacityState.textContent = 'GETTING BUSY'; capacityState.classList.add('busy');
    } else {
      capacityState.textContent = 'WITHIN LIMIT';
    }
    const waitState = $('#wait-state');
    waitState.textContent = summary.averageWaitMinutes >= 20 ? 'LONG WAIT' : 'ROUTE FLOW';
    waitState.className = summary.averageWaitMinutes >= 20 ? 'metric-trend' : 'metric-trend soft';

    renderAlerts(alerts);
    renderZones(zones);
    renderChart(history);
    document.title = `${event.name} · SRU CrowdClock`;
  }

  function renderAlerts(alerts) {
    const list = $('#alerts-list');
    $('#alert-count').textContent = String(alerts.length);
    $('#side-alert-count').textContent = String(alerts.length);
    list.innerHTML = alerts.map((alert) => `
      <div class="alert-row ${alert.level === 'critical' ? 'critical' : ''}">
        <span class="alert-symbol">${alert.level === 'critical' ? '!' : '↗'}</span>
        <div class="alert-copy"><strong>${escapeHtml(alert.title)}</strong><span>${escapeHtml(alert.detail)}</span></div>
        <span class="alert-zone">${escapeHtml(alert.zoneName)}</span>
      </div>`).join('');
    list.hidden = alerts.length === 0;
    $('#alert-empty').hidden = alerts.length !== 0;
  }

  function renderZones(zones) {
    const grid = $('#zone-grid');
    const empty = $('#empty-zones');
    grid.hidden = zones.length === 0;
    empty.hidden = zones.length !== 0;
    grid.innerHTML = zones.map((zone) => {
      const percent = Math.max(0, zone.occupancyPercent);
      const displayStatus = zone.status === 'CRITICAL' ? 'AT CAPACITY' : zone.status === 'BUSY' ? 'BUSY' : 'STEADY';
      const waitCopy = zone.waitMinutes === 1 ? 'min' : 'min';
      const actionControls = operatorSignedIn()
        ? `<button class="zone-update" data-update-zone="${zone.id}" aria-label="Update ${escapeHtml(zone.name)}">Update</button><button class="zone-remove" data-delete-zone="${zone.id}" aria-label="Remove ${escapeHtml(zone.name)}" title="Remove zone">×</button>`
        : '<span class="view-only-tag">View only</span>';
      return `
        <article class="zone-card" data-status="${zone.status}">
          <div class="zone-card-top">
            <div class="zone-name-row"><span class="zone-pin">⌖</span><strong class="zone-name" title="${escapeHtml(zone.name)}">${escapeHtml(zone.name)}</strong></div>
            <span class="zone-status"><i></i>${displayStatus}</span>
          </div>
          <div class="zone-occupancy"><div class="zone-number">${number.format(zone.peopleCount)} <small>/ ${number.format(zone.capacity)}</small></div><span class="zone-percent">${number.format(percent)}%</span></div>
          <div class="zone-progress"><span style="width:${Math.min(100, percent)}%"></span></div>
          <div class="zone-details">
            <span class="zone-detail"><svg viewBox="0 0 24 24"><path d="M4 5h16M7 10h13M4 15h16M7 20h13"/><circle cx="4" cy="10" r="1"/><circle cx="4" cy="20" r="1"/></svg><strong>${number.format(zone.queueCount)}</strong> in queue</span>
            <span class="zone-detail"><svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg><strong>${number.format(zone.waitMinutes)}</strong> ${waitCopy}</span>
            <div class="zone-actions">${actionControls}</div>
          </div>
        </article>`;
    }).join('');
  }

  function renderChart(history) {
    const points = (history || []).slice(-18);
    const line = $('#chart-line');
    const area = $('#chart-area-path');
    const marker = $('#chart-point');
    if (!points.length) {
      line.setAttribute('d', ''); area.setAttribute('d', ''); marker.setAttribute('cx', '0'); marker.setAttribute('cy', '0');
      $('#chart-y-top').textContent = '0'; $('#chart-y-mid').textContent = '0'; $('#chart-change').textContent = 'Awaiting updates';
      return;
    }
    const values = points.map((point) => point.peopleInside);
    const max = Math.max(100, Math.ceil(Math.max(...values) / 100) * 100);
    const mid = Math.round(max / 2);
    const pts = values.map((value, index) => ({
      x: points.length === 1 ? 360 : index * (720 / (points.length - 1)),
      y: 158 - (Math.max(0, value) / max) * 136
    }));
    const path = pts.map((point, index) => `${index === 0 ? 'M' : 'L'}${point.x.toFixed(1)} ${point.y.toFixed(1)}`).join(' ');
    line.setAttribute('d', path);
    area.setAttribute('d', `${path} L${pts[pts.length - 1].x.toFixed(1)} 158 L${pts[0].x.toFixed(1)} 158 Z`);
    const last = pts[pts.length - 1]; marker.setAttribute('cx', last.x); marker.setAttribute('cy', last.y);
    $('#chart-y-top').textContent = number.format(max); $('#chart-y-mid').textContent = number.format(mid);
    const delta = values[values.length - 1] - values[0];
    $('#chart-change').textContent = `${delta >= 0 ? '+' : '−'}${number.format(Math.abs(delta))} since first update`;
    const labels = $('#chart-x-labels');
    const first = new Date(points[0].capturedAt); const lastDate = new Date(points[points.length - 1].capturedAt);
    labels.innerHTML = `<span>${Number.isNaN(first.getTime()) ? 'Earlier' : first.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' })}</span><span>${Number.isNaN(lastDate.getTime()) ? 'Now' : lastDate.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' })}</span>`;
  }

  function openUpdate(zoneId) {
    const zone = state.dashboard?.zones.find((item) => String(item.id) === String(zoneId));
    if (!zone) return;
    $('#update-zone-id').value = zone.id;
    $('#update-zone-name').textContent = zone.name;
    $('#update-people').value = zone.peopleCount;
    $('#update-queue').value = zone.queueCount;
    $('#update-wait').value = zone.waitMinutes;
    openModal('update-modal');
  }

  $('#event-select').addEventListener('change', async (event) => {
    state.eventId = event.target.value;
    localStorage.setItem('crowdclock.eventId', state.eventId);
    await loadDashboard();
  });

  $('#login-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const credentials = `${form.get('username').trim()}:${form.get('password')}`;
    const bytes = new TextEncoder().encode(credentials);
    let binary = '';
    bytes.forEach((byte) => { binary += String.fromCharCode(byte); });
    sessionStorage.setItem('crowdclock.auth', btoa(binary));
    $('#login-error').textContent = '';
    $('#login-button').disabled = true;
    try {
      await api('/api/auth/session');
      await loadEvents();
      closeModal('login-modal');
      $('#login-form').reset();
    } catch {
      sessionStorage.removeItem('crowdclock.auth');
      syncAccessControls();
      $('#login-error').textContent = 'Sign-in failed. Check your username and password, then try again.';
      $('#login-password').focus();
    } finally {
      $('#login-button').disabled = false;
    }
  });
  $('#signout-button').addEventListener('click', () => {
    sessionStorage.removeItem('crowdclock.auth');
    window.location.reload();
  });

  $('#new-event-button').addEventListener('click', () => {
    if (!operatorSignedIn()) { openModal('login-modal'); return; }
    state.editingEventId = null;
    $('#event-form').reset();
    $('#event-form-title').textContent = 'Create a campus event';
    $('#event-submit-button').innerHTML = 'Create event <span>→</span>';
    $('#event-date').value = localDateValue();
    $('#event-start').value = '09:00';
    $('#event-end').value = '17:00';
    $('#event-expected').value = '1000';
    openModal('event-modal');
  });
  $('#edit-event-button').addEventListener('click', () => {
    const event = state.events.find((item) => String(item.id) === String(state.eventId));
    if (!event) return;
    state.editingEventId = event.id;
    $('#event-form-title').textContent = 'Edit campus event';
    $('#event-submit-button').innerHTML = 'Save details <span>→</span>';
    $('#event-name').value = event.name;
    $('#event-venue').value = event.venue;
    $('#event-date').value = event.eventDate || localDateValue();
    const categoryValues = [...$('#event-category-select').options].map((option) => option.value);
    $('#event-category-select').value = categoryValues.includes(event.category) ? event.category : 'Other';
    $('#event-school').value = event.organizingSchool || 'University-wide';
    $('#event-start').value = timeValue(event.startTime) || '09:00';
    $('#event-end').value = timeValue(event.endTime) || '17:00';
    $('#event-expected').value = event.expectedAttendance || 1000;
    openModal('event-modal');
  });
  $('#new-zone-button').addEventListener('click', () => openModal('zone-modal'));
  $('#empty-add-zone').addEventListener('click', () => openModal('zone-modal'));
  $('#refresh-button').addEventListener('click', loadDashboard);
  $('#export-button').addEventListener('click', async () => {
    if (!operatorSignedIn()) { openModal('login-modal'); return; }
    if (!state.eventId) { showToast('Create an event before exporting.', true); return; }
    try {
      const response = await fetch(`${apiBase}/api/events/${state.eventId}/export.csv`, { headers: authHeaders() });
      if (response.status === 401) { requestSignIn(); return; }
      if (!response.ok) throw new Error(`Export failed (${response.status}).`);
      const objectUrl = URL.createObjectURL(await response.blob());
      const download = document.createElement('a');
      download.href = objectUrl;
      download.download = `crowdclock-event-${state.eventId}.csv`;
      document.body.append(download);
      download.click();
      download.remove();
      URL.revokeObjectURL(objectUrl);
    } catch (error) { showToast(error.message, true); }
  });
  $('#delete-event-button').addEventListener('click', async () => {
    const current = state.events.find((event) => String(event.id) === String(state.eventId));
    if (!current || !window.confirm(`Delete “${current.name}” and all of its zones and crowd history?`)) return;
    try {
      await api(`/api/events/${current.id}`, { method: 'DELETE' });
      state.eventId = null;
      localStorage.removeItem('crowdclock.eventId');
      await loadEvents();
      showToast('Event workspace deleted.');
    } catch (error) { showToast(error.message, true); }
  });
  $('#reports-nav').addEventListener('click', (event) => {
    event.preventDefault();
    $('#export-button').click();
  });
  document.querySelectorAll('[data-close]').forEach((button) => button.addEventListener('click', () => closeModal(button.dataset.close)));
  document.querySelectorAll('.modal').forEach((modal) => modal.addEventListener('click', (event) => {
    if (event.target === modal) modal.close();
  }));

  $('#event-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    const editingId = state.editingEventId;
    const payload = {
      name: form.get('name').trim(), venue: form.get('venue').trim(), eventDate: form.get('eventDate'),
      category: form.get('category'), organizingSchool: form.get('organizingSchool'),
      startTime: form.get('startTime'), endTime: form.get('endTime'),
      expectedAttendance: Number(form.get('expectedAttendance'))
    };
    try {
      const saved = await api(editingId ? `/api/events/${editingId}` : '/api/events', {
        method: editingId ? 'PUT' : 'POST', body: JSON.stringify(payload)
      });
      closeModal('event-modal'); formElement.reset();
      state.eventId = saved.id; localStorage.setItem('crowdclock.eventId', String(saved.id));
      state.editingEventId = null;
      await loadEvents(); showToast(editingId ? 'Campus event details saved.' : 'Campus event created.');
    } catch (error) { showToast(error.message, true); }
  });

  $('#zone-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    try {
      await api(`/api/events/${state.eventId}/zones`, { method: 'POST', body: JSON.stringify({
        name: form.get('name').trim(), capacity: Number(form.get('capacity'))
      }) });
      closeModal('zone-modal'); formElement.reset();
      await loadDashboard(); showToast('Zone added to the live board.');
    } catch (error) { showToast(error.message, true); }
  });

  $('#update-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const zoneId = $('#update-zone-id').value;
    try {
      await api(`/api/zones/${zoneId}`, { method: 'PUT', body: JSON.stringify({
        peopleCount: Number($('#update-people').value),
        queueCount: Number($('#update-queue').value),
        waitMinutes: Number($('#update-wait').value)
      }) });
      closeModal('update-modal'); await loadDashboard(); showToast('Zone counts updated.');
    } catch (error) { showToast(error.message, true); }
  });

  $('#zone-grid').addEventListener('click', async (event) => {
    const update = event.target.closest('[data-update-zone]');
    if (update) { openUpdate(update.dataset.updateZone); return; }
    const remove = event.target.closest('[data-delete-zone]');
    if (remove) {
      const zone = state.dashboard?.zones.find((item) => String(item.id) === String(remove.dataset.deleteZone));
      if (!zone || !window.confirm(`Remove ${zone.name} from this event? Its current zone counts will be deleted.`)) return;
      try {
        await api(`/api/zones/${zone.id}`, { method: 'DELETE' });
        await loadDashboard(); showToast('Zone removed.');
      } catch (error) { showToast(error.message, true); }
    }
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'r' && !event.ctrlKey && !event.metaKey && !['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement.tagName)) loadDashboard();
  });

  async function initializeDashboard() {
    if (operatorSignedIn()) {
      try {
        await api('/api/auth/session');
      } catch {
        sessionStorage.removeItem('crowdclock.auth');
        syncAccessControls();
      }
    }
    await loadEvents();
  }

  syncAccessControls();
  initializeDashboard().catch((error) => {
    if (!$('#login-modal').open) showToast(error.message, true);
  });
  window.setInterval(() => { if (state.eventId && !document.hidden) loadDashboard(); }, 20000);
})();
