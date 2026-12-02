const resources = {
  products: {
    title: 'Products',
    path: '/api/products',
    fields: [
      { name: 'name', label: 'Name', type: 'text' },
      { name: 'unit', label: 'Unit', type: 'select', options: ['KG', 'LITER', 'PIECE'] },
      { name: 'stockQuantity', label: 'Stock quantity', type: 'number', step: '0.01' }
    ]
  },
  menuItems: {
    title: 'Menu items',
    path: '/api/menu-items',
    fields: [
      { name: 'name', label: 'Name', type: 'text' },
      { name: 'description', label: 'Description', type: 'text' },
      { name: 'price', label: 'Price', type: 'number', step: '0.01' },
      { name: 'active', label: 'Active', type: 'checkbox' }
    ]
  },
  tables: {
    title: 'Tables',
    path: '/api/tables',
    fields: [
      { name: 'number', label: 'Number', type: 'number', step: '1' },
      { name: 'seatsCount', label: 'Seats', type: 'number', step: '1' },
      { name: 'status', label: 'Status', type: 'select', options: ['FREE', 'OCCUPIED'], editOnly: true }
    ]
  }
};

let current = 'products';
let editingId = null;

function cookie(name) {
  const match = document.cookie.split('; ').find(row => row.startsWith(name + '='));
  return match ? decodeURIComponent(match.split('=')[1]) : '';
}

function showMessage(text, ok) {
  const box = document.getElementById('message');
  box.textContent = text;
  box.className = ok ? 'ok' : 'error';
}

function clearMessage() {
  const box = document.getElementById('message');
  box.textContent = '';
  box.className = '';
}

async function api(method, url, body) {
  const headers = { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' };
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (method !== 'GET') {
    headers['X-XSRF-TOKEN'] = cookie('XSRF-TOKEN');
  }
  const response = await fetch(url, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  if (response.status === 401) {
    window.location.href = '/oauth2/authorization/keycloak';
    throw new Error('Unauthorized');
  }
  if (!response.ok) {
    let text = response.status + ' ' + response.statusText;
    try {
      const data = await response.json();
      text = response.status + ': ' + (data.message || data.error) + (data.details ? ' ' + JSON.stringify(data.details) : '');
    } catch (ignored) {
    }
    throw new Error(text);
  }
  if (response.status === 204) {
    return null;
  }
  return response.json();
}

function renderTabs() {
  const nav = document.getElementById('tabs');
  nav.innerHTML = '';
  Object.keys(resources).forEach(key => {
    const button = document.createElement('button');
    button.textContent = resources[key].title;
    button.onclick = () => { current = key; editingId = null; clearMessage(); load(); };
    nav.appendChild(button);
  });
}

function formFields(resource) {
  return resource.fields.filter(field => !field.editOnly || editingId !== null);
}

function renderForm(resource, item) {
  const form = document.createElement('form');
  form.className = 'editor';
  const heading = document.createElement('strong');
  heading.textContent = editingId === null ? 'Create' : 'Edit #' + editingId;
  form.appendChild(heading);
  formFields(resource).forEach(field => {
    const label = document.createElement('label');
    label.textContent = field.label;
    let input;
    if (field.type === 'select') {
      input = document.createElement('select');
      field.options.forEach(option => {
        const element = document.createElement('option');
        element.value = option;
        element.textContent = option;
        input.appendChild(element);
      });
    } else {
      input = document.createElement('input');
      input.type = field.type;
      if (field.step) {
        input.step = field.step;
      }
    }
    input.name = field.name;
    if (item) {
      if (field.type === 'checkbox') {
        input.checked = !!item[field.name];
      } else if (item[field.name] !== null && item[field.name] !== undefined) {
        input.value = item[field.name];
      }
    } else if (field.type === 'checkbox') {
      input.checked = true;
    }
    label.appendChild(input);
    form.appendChild(label);
  });
  const save = document.createElement('button');
  save.type = 'submit';
  save.textContent = 'Save';
  form.appendChild(save);
  if (editingId !== null) {
    const cancel = document.createElement('button');
    cancel.type = 'button';
    cancel.textContent = 'Cancel';
    cancel.onclick = () => { editingId = null; load(); };
    form.appendChild(cancel);
  }
  form.onsubmit = async event => {
    event.preventDefault();
    const payload = {};
    formFields(resource).forEach(field => {
      const input = form.elements[field.name];
      if (field.type === 'checkbox') {
        payload[field.name] = input.checked;
      } else if (field.type === 'number') {
        payload[field.name] = input.value === '' ? null : Number(input.value);
      } else {
        payload[field.name] = input.value;
      }
    });
    try {
      if (editingId === null) {
        await api('POST', resource.path, payload);
      } else {
        await api('PUT', resource.path + '/' + editingId, payload);
      }
      editingId = null;
      await load();
      showMessage('Saved', true);
    } catch (error) {
      showMessage(error.message, false);
    }
  };
  return form;
}

async function load() {
  const resource = resources[current];
  const content = document.getElementById('content');
  content.innerHTML = '';
  let items = [];
  try {
    items = await api('GET', resource.path);
  } catch (error) {
    showMessage(error.message, false);
  }
  const editing = items.find(item => item.id === editingId);
  content.appendChild(renderForm(resource, editing));
  const table = document.createElement('table');
  const head = document.createElement('tr');
  ['id'].concat(resource.fields.map(field => field.name)).concat(['actions']).forEach(name => {
    const th = document.createElement('th');
    th.textContent = name;
    head.appendChild(th);
  });
  table.appendChild(head);
  items.forEach(item => {
    const row = document.createElement('tr');
    ['id'].concat(resource.fields.map(field => field.name)).forEach(name => {
      const td = document.createElement('td');
      td.textContent = item[name] === null || item[name] === undefined ? '' : item[name];
      row.appendChild(td);
    });
    const actions = document.createElement('td');
    const edit = document.createElement('button');
    edit.textContent = 'Edit';
    edit.onclick = () => { editingId = item.id; clearMessage(); load(); };
    const remove = document.createElement('button');
    remove.textContent = 'Delete';
    remove.onclick = async () => {
      try {
        await api('DELETE', resource.path + '/' + item.id);
        await load();
        showMessage('Deleted', true);
      } catch (error) {
        showMessage(error.message, false);
      }
    };
    actions.appendChild(edit);
    actions.appendChild(remove);
    row.appendChild(actions);
    table.appendChild(row);
  });
  content.appendChild(table);
}

async function init() {
  try {
    const me = await api('GET', '/api/me');
    document.getElementById('who').textContent = '- ' + me.login + ' [' + me.roles.join(', ') + ']';
  } catch (error) {
    showMessage(error.message, false);
  }
  document.getElementById('logoutCsrf').value = cookie('XSRF-TOKEN');
  renderTabs();
  load();
}

init();
