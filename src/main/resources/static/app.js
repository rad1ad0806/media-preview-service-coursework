const state = {items: [], filter: 'all'};
const gallery = document.querySelector('#gallery');
const message = document.querySelector('#message');
const fileInput = document.querySelector('#file');
const dropzone = document.querySelector('#dropzone');
const selectedFile = document.querySelector('#selected-file');
const form = document.querySelector('#upload-form');
const submitButton = document.querySelector('#submit-button');

function showStatus(text, kind = 'info') {
  if (!message) return;
  message.textContent = text;
  message.className = `message show ${kind}`;
}

function sizeLabel(bytes) {
  if (bytes < 1000) return `${bytes} Б`;
  if (bytes < 1000000) return `${(bytes / 1000).toFixed(1)} КБ`;
  return `${(bytes / 1000000).toFixed(2)} МБ`;
}

function updateSelected() {
  if (!fileInput || !selectedFile) return;
  const file = fileInput.files[0];
  selectedFile.textContent = file ? `${file.name} · ${sizeLabel(file.size)}` : '';
  if (file) {
    const previousResult = document.querySelector('#result-panel');
    if (previousResult) previousResult.hidden = true;
  }
}

function showResult(item) {
  const panel = document.querySelector('#result-panel');
  if (!panel) return;
  const subject = item.kind === 'video' ? 'Кадр видео' : 'Изображение';
  document.querySelector('#result-file').textContent = `${subject}: ${item.name} · ${item.width} × ${item.height} px`;
  for (const [variant, url, limit] of [
    ['preview', item.previewUrl, 1024],
    ['thumbnail', item.thumbnailUrl, 256]
  ]) {
    const img = document.querySelector(`#result-${variant}-image`);
    const size = document.querySelector(`#result-${variant}-size`);
    const link = document.querySelector(`#result-${variant}-link`);
    size.textContent = `JPEG · до ${limit} × ${limit} px`;
    img.onload = () => { size.textContent = `JPEG · ${img.naturalWidth} × ${img.naturalHeight} px`; };
    img.onerror = () => { size.textContent = 'Не удалось открыть JPEG'; };
    img.src = url;
    link.href = url;
  }
  panel.hidden = false;
  panel.scrollIntoView({behavior: 'smooth', block: 'start'});
}

function makeCard(item) {
  const article = document.createElement('article');
  article.className = 'media-card';
  const cover = document.createElement('div');
  cover.className = 'media-cover';
  const img = document.createElement('img');
  img.src = item.thumbnailUrl;
  img.alt = `Миниатюра файла ${item.name}`;
  img.loading = 'lazy';
  const kind = document.createElement('span');
  kind.className = 'kind-tag';
  kind.textContent = item.kind === 'video' ? 'ВИДЕО' : 'ИЗОБРАЖЕНИЕ';
  cover.append(img, kind);

  const body = document.createElement('div');
  body.className = 'media-body';
  const name = document.createElement('strong');
  name.className = 'media-name';
  name.textContent = item.name;
  name.title = item.name;
  const meta = document.createElement('span');
  meta.className = 'media-meta';
  meta.textContent = `${item.width} × ${item.height} px · ${sizeLabel(item.bytes)}`;
  const actions = document.createElement('div');
  actions.className = 'media-actions';
  const link = document.createElement('a');
  link.className = 'preview-link';
  link.href = item.previewUrl;
  link.target = '_blank';
  link.rel = 'noopener';
  link.textContent = 'Открыть превью ↗';
  const remove = document.createElement('button');
  remove.type = 'button';
  remove.className = 'delete-button';
  remove.setAttribute('aria-label', `Удалить ${item.name}`);
  remove.title = 'Удалить файл';
  remove.textContent = '×';
  remove.addEventListener('click', async () => {
    if (!confirm(`Удалить «${item.name}»?`)) return;
    try {
      const response = await fetch('/api/v1/media/' + encodeURIComponent(item.id), {method: 'DELETE'});
      if (!response.ok) throw Error();
      showStatus('Файл удалён', 'success');
      await load();
    } catch {
      showStatus('Не удалось удалить файл', 'error');
    }
  });
  actions.append(link, remove);
  body.append(name, meta, actions);
  article.append(cover, body);
  return article;
}

function render() {
  const images = state.items.filter(item => item.kind === 'image').length;
  const videos = state.items.filter(item => item.kind === 'video').length;
  const allCount = document.querySelector('#count-all');
  const imageCount = document.querySelector('#count-image');
  const videoCount = document.querySelector('#count-video');
  if (allCount) allCount.textContent = state.items.length;
  if (imageCount) imageCount.textContent = images;
  if (videoCount) videoCount.textContent = videos;
  if (!gallery) return;
  const filtered = state.filter === 'all' ? state.items : state.items.filter(item => item.kind === state.filter);
  const limit = Number(gallery.dataset.limit) || filtered.length;
  const shown = filtered.slice(0, limit);
  const libraryCount = document.querySelector('#library-count');
  if (libraryCount) libraryCount.textContent = `Показано ${shown.length} из ${state.items.length}`;
  gallery.replaceChildren(...shown.map(makeCard));
  if (!shown.length) {
    const empty = document.createElement('div');
    empty.className = 'empty';
    const title = document.createElement('strong');
    title.textContent = state.items.length ? 'Нет файлов этого типа' : 'Файлов пока нет';
    const hint = document.createElement('span');
    hint.textContent = state.items.length ? 'Выберите другой фильтр.' : 'Загрузите изображение или видео, чтобы увидеть результат здесь.';
    empty.append(title, hint);
    gallery.append(empty);
  }
  document.querySelectorAll('.filter').forEach(button => {
    const active = button.dataset.filter === state.filter;
    button.classList.toggle('active', active);
    button.setAttribute('aria-pressed', String(active));
  });
}

async function load() {
  try {
    const response = await fetch('/api/v1/media');
    if (!response.ok) throw Error();
    state.items = await response.json();
    render();
  } catch {
    showStatus('Не удалось загрузить список файлов', 'error');
  }
}

if (fileInput && dropzone && form) {
  fileInput.addEventListener('change', updateSelected);
  ['dragenter', 'dragover'].forEach(eventName => dropzone.addEventListener(eventName, event => {
    event.preventDefault();
    dropzone.classList.add('dragover');
  }));
  ['dragleave', 'drop'].forEach(eventName => dropzone.addEventListener(eventName, event => {
    event.preventDefault();
    dropzone.classList.remove('dragover');
  }));
  dropzone.addEventListener('drop', event => {
    if (event.dataTransfer.files.length) {
      fileInput.files = event.dataTransfer.files;
      updateSelected();
    }
  });

  form.addEventListener('submit', async event => {
  event.preventDefault();
  if (!fileInput.files.length) {
    showStatus('Сначала выберите файл', 'error');
    return;
  }
  submitButton.disabled = true;
  submitButton.querySelector('span:last-child').textContent = 'Обрабатываем…';
  showStatus('Проверяем файл и создаём варианты…');
  try {
    const response = await fetch('/api/v1/media', {method: 'POST', body: new FormData(form)});
    const data = await response.json();
    if (!response.ok) throw Error(data.detail || 'Ошибка обработки файла');
    showStatus(data.deduplicated ? 'Этот файл уже обработан — показан существующий результат.' : 'Превью и миниатюра готовы.', 'success');
    showResult(data);
    await load();
  } catch (error) {
    showStatus(error instanceof TypeError
      ? 'Нет соединения с сервером. Запустите приложение и обновите страницу.'
      : error.message, 'error');
  } finally {
    submitButton.disabled = false;
    submitButton.querySelector('span:last-child').textContent = 'Создать превью';
  }
  });
}

document.querySelectorAll('.filter').forEach(button => button.addEventListener('click', () => {
  state.filter = button.dataset.filter;
  render();
}));

fetch('/health').then(response => {
  if (!response.ok) throw Error();
  document.querySelector('#health span:last-child').textContent = 'Сервис работает';
}).catch(() => {
  const badge = document.querySelector('#health');
  badge.classList.add('offline');
  badge.querySelector('span:last-child').textContent = 'Нет соединения';
  if (form) showStatus('Сервер недоступен. Запустите приложение и обновите страницу.', 'error');
});
const healthCheck = document.querySelector('#health-check');
if (healthCheck) healthCheck.addEventListener('click', async () => {
  try {
    const response = await fetch('/health');
    if (!response.ok) throw Error();
    const data = await response.json();
    showStatus(`Сервер отвечает: ${data.status}`, 'success');
  } catch {
    showStatus('Сервер не отвечает', 'error');
  }
});
if (gallery) load();
