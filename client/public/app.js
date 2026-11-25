let me = null;
const $ = id => document.getElementById(id);
const has = (...roles) => roles.some(r => me.roles.includes(r));

function msg(text, ok) { const m = $('message'); m.textContent = text; m.className = ok ? 'ok' : 'error'; }
function clearMsg() { $('message').className = ''; $('message').textContent = ''; }

// All API calls carry the Keycloak access token as a Bearer JWT.
async function api(method, url, body) {
  const headers = { Authorization: 'Bearer ' + await Auth.getToken(), Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(url, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  if (res.status === 401) { Auth.clear(); return Auth.login(); }
  if (!res.ok) {
    let detail = '';
    try {
      const data = await res.json();
      detail = data.message || data.error || '';
      if (data.details) detail += ` ${JSON.stringify(data.details)}`;
    } catch {
      detail = res.statusText;
    }
    throw new Error(`${res.status}: ${detail || res.statusText}`);
  }
  return res.status === 204 ? null : res.json();
}

const esc = s => String(s ?? '').replace(/[&<>"']/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[ch]));
function table(headers, rows) {
  return `<table><tr>${headers.map(h => `<th>${h}</th>`).join('')}</tr>${rows.map(r => `<tr>${r.map(c => `<td>${c}</td>`).join('')}</tr>`).join('')}</table>`;
}
// Runs an action when a button with data-act is clicked, then reloads the current view.
function onAction(handlers) {
  $('content').querySelectorAll('[data-act]').forEach(b => b.onclick = async () => {
    try { await handlers[b.dataset.act](b.dataset.id); await show(current, 'Done'); }
    catch (e) { msg(e.message, false); }
  });
}

const views = {
  async tables() {
    const items = await api('GET', '/api/tables');
    const manager = has('MANAGER');
    $('content').innerHTML = table(['#', 'Seats', 'Status', ''], items.map(t =>
      [t.number, t.seatsCount, t.status, manager ? `<button data-act="delTable" data-id="${t.id}">Delete</button>` : ''])) +
      (manager ? `<form class="box" id="f"><b>New table</b>
        <label>Number<input name="number" type="number" min="1" required></label>
        <label>Seats<input name="seatsCount" type="number" min="1" required></label>
        <button>Create</button></form>` : '');
    if (manager) form('f', f => api('POST', '/api/tables', { number: +f.number.value, seatsCount: +f.seatsCount.value }));
    onAction({ delTable: id => api('DELETE', '/api/tables/' + id) });
  },

  async menu() {
    const items = await api('GET', '/api/menu-items');
    const manager = has('MANAGER');
    $('content').innerHTML = table(['Name', 'Description', 'Price', 'Active', 'Available', ''], items.map(m =>
      [esc(m.name), esc(m.description), m.price, m.active, m.available, manager ? `<button data-act="delMenu" data-id="${m.id}">Delete</button>` : ''])) +
      (manager ? `<form class="box" id="f"><b>New menu item</b>
        <label>Name<input name="name" required></label>
        <label>Description<input name="description"></label>
        <label>Price<input name="price" type="number" step="0.01" min="0.01" required></label>
        <button>Create</button></form>` : '');
    if (manager) form('f', f => api('POST', '/api/menu-items', {
      name: f.elements.namedItem('name').value,
      description: f.elements.namedItem('description').value,
      price: +f.elements.namedItem('price').value,
      active: true
    }));
    onAction({ delMenu: id => api('DELETE', '/api/menu-items/' + id) });
  },

  async orders() {
    const orders = await api('GET', '/api/orders');
    const canEdit = has('MANAGER', 'WAITER');
    $('content').innerHTML = table(['Order', 'Table', 'Waiter', 'Status', 'Items', ''], orders.map(o => [
      o.id, o.tableNumber, esc(o.waiterName), o.status,
      (o.items || []).map(i => `${esc(i.menuItemName)} x${i.quantity} <i>${i.status}</i>` +
        (canEdit && i.status === 'READY' ? ` <button data-act="served" data-id="${i.id}">Served</button>` : '')).join('<br>'),
      canEdit && o.status === 'OPEN'
        ? `<button data-act="close" data-id="${o.id}">Close</button><button data-act="cancel" data-id="${o.id}">Cancel</button>` : ''
    ]));
    if (has('WAITER')) {
      const [tables, menu] = await Promise.all([api('GET', '/api/tables/available'), api('GET', '/api/menu-items/available')]);
      $('content').insertAdjacentHTML('beforeend', `<form class="box" id="f"><b>New order</b>
        <label>Table<select name="table">${tables.map(t => `<option value="${t.id}">#${t.number} (${t.seatsCount} seats)</option>`).join('')}</select></label>
        ${menu.map(m => `<label>${esc(m.name)} (${m.price})<input type="number" min="0" value="0" data-menu="${m.id}" style="width:60px"></label>`).join('')}
        <button>Create order</button></form>`);
      form('f', f => {
        const items = [...f.querySelectorAll('[data-menu]')].filter(i => +i.value > 0)
          .map(i => ({ menuItemId: +i.dataset.menu, quantity: +i.value }));
        if (!items.length) throw new Error('Choose at least one dish');
        return api('POST', '/api/orders', { tableId: +f.table.value, items });
      });
    }
    onAction({
      close: id => api('POST', `/api/orders/${id}/close`),
      cancel: id => api('POST', `/api/orders/${id}/cancel`),
      served: id => api('POST', `/api/order-items/${id}/served`)
    });
  },

  async kitchen() {
    const items = await api('GET', '/api/order-items/preparing');
    $('content').innerHTML = table(['Dish', 'Qty', ''], items.map(i =>
      [esc(i.menuItemName), i.quantity, `<button data-act="ready" data-id="${i.id}">Ready</button>`]));
    onAction({ ready: id => api('POST', `/api/order-items/${id}/ready`) });
  }
};

function form(id, submit) {
  $(id).onsubmit = async e => {
    e.preventDefault();
    try { await submit(e.target); await show(current, 'Saved'); } catch (err) { msg(err.message, false); }
  };
}

let current;
async function show(name, okText) {
  current = name; clearMsg();
  try { await views[name](); if (okText) msg(okText, true); } catch (e) { msg(e.message, false); }
}

async function main() {
  const startAuth = action => async () => {
    try { await action(); } catch (e) {
      $('auth-message').textContent = e.message;
      $('auth-message').className = 'error';
      $('auth-message').hidden = false;
    }
  };
  $('signin').onclick = startAuth(Auth.login);
  $('register').onclick = startAuth(Auth.register);
  $('logout').onclick = Auth.logout;
  const authenticated = await Auth.init();
  if (!authenticated) return;

  $('auth-screen').hidden = true;
  $('workspace').hidden = false;
  $('auth-message').hidden = true;
  me = await api('GET', '/api/me');
  $('who').textContent = `${me.login} - ${me.roles.join(', ')}`;
  $('logout').hidden = false;

  const tabs = [['tables', 'Tables', ['MANAGER', 'WAITER']], ['menu', 'Menu', ['MANAGER', 'WAITER', 'CHEF']],
                ['orders', 'Orders', ['MANAGER', 'WAITER', 'CHEF']], ['kitchen', 'Kitchen', ['MANAGER', 'CHEF']]]
    .filter(t => has(...t[2]));
  $('tabs').innerHTML = tabs.map((t, i) => `<button data-tab="${t[0]}" class="${i === 0 ? 'active' : ''}">${t[1]}</button>`).join('');
  $('tabs').querySelectorAll('button').forEach(b => b.onclick = () => {
    $('tabs').querySelectorAll('button').forEach(tab => tab.classList.toggle('active', tab === b));
    show(b.dataset.tab);
  });
  if (tabs.length) show(tabs[0][0]);
  else $('content').textContent = 'Your account does not have a supported restaurant role. Please contact your manager.';
}
main().catch(e => {
  if (!$('workspace').hidden) {
    msg(e.message, false);
  } else {
    $('auth-message').textContent = e.message;
    $('auth-message').className = 'error';
    $('auth-message').hidden = false;
  }
});
