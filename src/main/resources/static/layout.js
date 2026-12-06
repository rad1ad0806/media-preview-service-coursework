const page = document.body.dataset.page || 'overview';
const names = {overview: 'Обзор', upload: 'Загрузка', library: 'Медиатека', api: 'Документация API'};

function stats() {
  return `<section class='stats' aria-label='Сводка по файлам'>
    <div class='stat'><div class='stat-icon'>▦</div><div><b id='count-all'>0</b><span>Всего файлов</span></div></div>
    <div class='stat'><div class='stat-icon green'>▧</div><div><b id='count-image'>0</b><span>Изображений</span></div></div>
    <div class='stat'><div class='stat-icon orange'>▷</div><div><b id='count-video'>0</b><span>Видеофайлов</span></div></div>
  </section>`;
}

function recent(title, limit) {
  return `<section aria-labelledby='recent-title'>
    <div class='section-head'><div><span class='step'>Последние результаты</span><h2 id='recent-title'>${title}</h2><p id='library-count'>Загружаем список…</p></div><a class='text-link' href='/library.html'>Открыть медиатеку →</a></div>
    <div class='gallery' id='gallery' data-limit='${limit}' aria-label='Последние медиафайлы'></div>
  </section>`;
}

function overview() {
  return `<p class='eyebrow'>Панель управления медиа</p>
    <h1 class='page-title'>Все файлы. Один удобный обзор.</h1>
    <p class='page-subtitle'>Загружайте изображения и видео, получайте готовые превью и управляйте результатами в одном месте.</p>
    <section class='hero' aria-label='Возможности сервиса'>
      <div class='hero-copy'><span class='hero-kicker'>Media Preview Service</span><h2>От исходного файла до готовой миниатюры</h2><p>Сервис проверит формат, обработает изображение или кадр видео и сохранит два JPEG-варианта: превью до 1024 px и миниатюру до 256 px.</p><a class='hero-button' href='/upload.html'>Загрузить файл →</a></div>
      <div class='hero-art' aria-hidden='true'><div class='art-card main'><div class='art-image'></div><span>PREVIEW · 1024 px</span></div><div class='art-card small'><div class='art-image'></div><span>THUMBNAIL · 256 px</span></div></div>
    </section>
    ${stats()}
    <p id='message' class='message' role='status' aria-live='polite'></p>
    ${recent('Недавно обработанные файлы', 3)}
    <div class='quick-grid'><a href='/upload.html'><strong>＋ Загрузить медиа</strong><span>Создать превью изображения или видеокадра</span></a><a href='/api.html'><strong>≡ Изучить API</strong><span>Маршруты и ответы сервера</span></a></div>`;
}

function upload() {
  return `<p class='eyebrow'>Новый медиафайл</p>
    <h1 class='page-title'>Загрузка и обработка</h1>
    <p class='page-subtitle'>Выберите изображение или видео. Готовые превью появятся прямо на этой странице.</p>
    <div class='section-head'><div><span class='step'>01 / Загрузка</span><h2>Добавить медиафайл</h2><p>Один файл за раз. Повторная загрузка вернёт уже созданные варианты.</p></div></div>
    <form id='upload-form' class='upload-panel'>
      <label class='dropzone' id='dropzone' for='file'><span class='drop-inner'><span class='upload-icon' aria-hidden='true'>⇧</span><strong>Перетащите файл или <span class='choose'>выберите на устройстве</span></strong><small>JPEG, PNG, GIF, MP4, MOV, WebM · до 50 МиБ</small><span class='file-selected' id='selected-file' aria-live='polite'></span></span></label>
      <input class='file-input' id='file' name='file' type='file' accept='.jpg,.jpeg,.png,.gif,.mp4,.mov,.webm,image/jpeg,image/png,image/gif,video/mp4,video/webm,video/quicktime'>
      <div class='upload-action'><div><strong>Автоматическая обработка</strong><p>Формат определяется по содержимому файла. Соотношение сторон сохраняется.</p></div><button class='primary-button' id='submit-button' type='submit'><span aria-hidden='true'>＋</span><span>Создать превью</span></button></div>
    </form>
    <p id='message' class='message' role='status' aria-live='polite'></p>
    <section id='result-panel' class='result-panel' aria-labelledby='result-title' hidden>
      <div class='result-heading'><div><span class='step'>Результат обработки</span><h2 id='result-title'>Готовые изображения</h2><p id='result-file'></p></div><a class='text-link' href='/library.html'>Открыть медиатеку →</a></div>
      <div class='result-grid'>
        <article class='result-variant'><div class='result-image'><img id='result-preview-image' alt='Созданное превью'></div><div class='result-detail'><div><strong>Превью</strong><span id='result-preview-size'>JPEG · до 1024 × 1024 px</span></div><a id='result-preview-link' href='#' target='_blank' rel='noopener'>Открыть превью ↗</a></div></article>
        <article class='result-variant'><div class='result-image'><img id='result-thumbnail-image' alt='Созданная миниатюра'></div><div class='result-detail'><div><strong>Миниатюра</strong><span id='result-thumbnail-size'>JPEG · до 256 × 256 px</span></div><a id='result-thumbnail-link' href='#' target='_blank' rel='noopener'>Открыть миниатюру ↗</a></div></article>
      </div>
    </section>
    <div class='flow-grid'><div><span>01</span><strong>Проверка</strong><p>Формат, размер и содержимое файла</p></div><div><span>02</span><strong>Генерация</strong><p>Превью и миниатюра в формате JPEG</p></div><div><span>03</span><strong>Сохранение</strong><p>Файлы и метаданные в хранилище</p></div></div>
    ${recent('Последние загруженные файлы', 2)}`;
}

function library() {
  return `<div class='page-heading-row'><div><p class='eyebrow'>Коллекция медиа</p><h1 class='page-title'>Медиатека</h1><p class='page-subtitle'>Откройте превью, отфильтруйте файлы или удалите ненужный результат.</p></div><a class='primary-button' href='/upload.html'>＋ Загрузить файл</a></div>
    ${stats()}
    <p id='message' class='message' role='status' aria-live='polite'></p>
    <section aria-labelledby='library-title'><div class='library-head'><div><span class='step'>Все результаты</span><h2 id='library-title'>Готовые файлы</h2><p id='library-count'>Загружаем список…</p></div><div class='filters' role='group' aria-label='Фильтр по типу'><button class='filter active' type='button' data-filter='all' aria-pressed='true'>Все</button><button class='filter' type='button' data-filter='image' aria-pressed='false'>Изображения</button><button class='filter' type='button' data-filter='video' aria-pressed='false'>Видео</button></div></div><div class='gallery' id='gallery' aria-label='Список медиафайлов'></div></section>`;
}

function api() {
  return `<p class='eyebrow'>Разработчикам</p><h1 class='page-title'>Документация API</h1><p class='page-subtitle'>HTTP-интерфейс для загрузки файлов, получения метаданных и готовых JPEG-вариантов.</p>
    <div class='api-intro'><div><span class='step'>Базовый адрес</span><code>http://localhost:8080/api/v1/media</code><p>Ответы на запросы метаданных возвращаются в JSON. Для загрузки используется поле <code>file</code> в multipart/form-data.</p></div><a class='primary-button' href='/openapi.yaml' target='_blank' rel='noopener'>Спецификация OpenAPI ↗</a></div>
    <div class='section-head'><div><span class='step'>Маршруты</span><h2>Операции сервиса</h2></div></div>
    <div class='endpoint-list'>
      <div><span class='method post'>POST</span><code>/api/v1/media</code><p>Загрузить файл и создать превью с миниатюрой</p></div>
      <div><span class='method get'>GET</span><code>/api/v1/media</code><p>Получить список медиафайлов</p></div>
      <div><span class='method get'>GET</span><code>/api/v1/media/{id}</code><p>Получить метаданные файла</p></div>
      <div><span class='method get'>GET</span><code>/api/v1/media/{id}/preview</code><p>Открыть крупный JPEG-вариант</p></div>
      <div><span class='method get'>GET</span><code>/api/v1/media/{id}/thumbnail</code><p>Открыть JPEG-миниатюру</p></div>
      <div><span class='method delete'>DELETE</span><code>/api/v1/media/{id}</code><p>Удалить запись и её файлы</p></div>
    </div>
    <div class='api-grid'><div class='api-card'><span class='step'>Проверка доступности</span><h2>Состояние сервера</h2><p>Маршрут <code>GET /health</code> возвращает <code>{"status":"ok"}</code>.</p><button class='secondary-button' id='health-check' type='button'>Проверить сейчас</button><p id='message' class='message' role='status' aria-live='polite'></p></div><div class='api-card'><span class='step'>Пример запроса</span><h2>Загрузка файла</h2><pre><code>curl -F "file=@photo.png" http://localhost:8080/api/v1/media</code></pre><p>В ответе находятся <code>previewUrl</code>, <code>thumbnailUrl</code> и признак <code>deduplicated</code>.</p></div></div>`;
}

const contents = {overview, upload, library, api};
const navItems = [['overview', '/', '▦', 'Обзор'], ['library', '/library.html', '▧', 'Медиатека'], ['upload', '/upload.html', '⇧', 'Загрузка'], ['api', '/api.html', '≡', 'Документация API']];
const navigation = navItems.map(([key, url, icon, label]) => `<a href='${url}' ${key === page ? "class='active' aria-current='page'" : ''}><span class='nav-icon' aria-hidden='true'>${icon}</span><span>${label}</span></a>`).join('');

document.querySelector('#app').innerHTML = `<div class='shell'>
  <aside class='sidebar' aria-label='Навигация'><a class='brand' href='/'><span class='brand-mark' aria-hidden='true'>M</span><span class='brand-text'><strong>Media Preview</strong><small>Service dashboard</small></span></a><nav class='nav-links' aria-label='Основное меню'>${navigation}</nav><div class='sidebar-foot'><strong>Локальное приложение</strong>Генерация превью и миниатюр изображений и видео.</div></aside>
  <div class='main-pane'><header class='topbar'><div class='breadcrumb'>Рабочее пространство&nbsp; / &nbsp;<strong>${names[page]}</strong></div><div id='health' class='health'><span class='dot'></span><span>Проверка сервиса</span></div></header><main class='content'>${contents[page]()}<footer class='page-foot'><span>Учебный локальный сервис · Java 21 / Spring Boot</span><a href='/api.html'>Документация API ↗</a></footer></main></div>
</div>`;
