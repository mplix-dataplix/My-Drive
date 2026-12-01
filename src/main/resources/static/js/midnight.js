(() => {
    'use strict';

    const MAX_PARALLEL = 3;
    const PAGE_RE = /\/(dashboard|profile|shared)\/?$/;      
    const pending = [];
    let active = 0;
    let pagePath = location.pathname;
    let uploadList = null;
    let uploadUrl = '/api/upload';
    let pendingDeleteForm = null;
    let refreshList = () => {};                       
    let onPopState = () => {};                         

    const uploadsRunning = () => active > 0 || pending.length > 0;
    const isDashboard = () => /\/dashboard\/?$/.test(location.pathname);

    const uuid = () => ([1e7] + -1e3 + -4e3 + -8e3 + -1e11).replace(/[018]/g, c =>
        (c ^ crypto.getRandomValues(new Uint8Array(1))[0] & 15 >> c / 4).toString(16));

    function ensureUploadPanel() {
        const existing = document.getElementById('uploadList');
        if (existing && existing.dataset.url) uploadUrl = existing.dataset.url;
        uploadList = existing || Object.assign(document.createElement('ul'), { id: 'uploadList', className: 'upload-panel' });
        document.body.appendChild(uploadList);  
    }

    function initPage() {
        pendingDeleteForm = null;
        initPasswordToggles();
        initDropzones();
        formatBytes(document);
        initExplorer();
        initUploadForms();
    }

    function initPasswordToggles() {
        document.querySelectorAll('.toggle-password').forEach(btn => {
            btn.addEventListener('click', () => {
                const input = btn.previousElementSibling;
                const isPassword = input.getAttribute('type') === 'password';
                input.setAttribute('type', isPassword ? 'text' : 'password');
                btn.style.color = isPassword ? '#06B6D4' : '';
            });
        });
    }

    function initDropzones() {
        document.querySelectorAll('.dropzone').forEach(zone => {
            const input = zone.querySelector('input[type="file"]');
            const label = zone.querySelector('.file-selection-label');

            ['dragenter', 'dragover'].forEach(evt => zone.addEventListener(evt, () => zone.classList.add('dragover')));
            ['dragleave', 'drop'].forEach(evt => zone.addEventListener(evt, () => zone.classList.remove('dragover')));

            if (input && label) {
                input.addEventListener('change', () => {
                    const n = input.files ? input.files.length : 0;
                    label.textContent = n === 0 ? 'No selection'
                                      : n === 1 ? input.files[0].name
                                      : `${n} items selected`;
                });
            }
        });
    }

    function formatBytes(root) {
        root.querySelectorAll('.format-bytes').forEach(cell => {
            const raw = parseInt(cell.textContent.trim(), 10);
            if (isNaN(raw)) return;
            cell.setAttribute('title', `${raw.toLocaleString()} Bytes`);
            if (raw === 0) { cell.textContent = '0 B'; return; }
            const units = ['B', 'KB', 'MB', 'GB', 'TB'];
            const i = Math.floor(Math.log(raw) / Math.log(1024));
            cell.textContent = `${(raw / Math.pow(1024, i)).toFixed(i === 0 ? 0 : 2)} ${units[i]}`;
        });
    }

 
    function initExplorer() {
        const reloadView = () => loadPage(location.href, { mode: 'none' });
        refreshList = isDashboard() ? reloadView : () => {};
        onPopState = () => {};

        const explorer = document.getElementById('explorer');
        const body = document.getElementById('filesBody');
        const searchInput = document.getElementById('fileSearchInput');
        if (!explorer || !body) return;

        const breadcrumb = document.getElementById('breadcrumb');
        const messageRow = document.getElementById('messageRow');
        const messageCell = messageRow.querySelector('td');

        let rows = [];
        let names = new Map();
        let currentPath = '';

        function loadRows() {
            rows = Array.from(body.querySelectorAll('tr[data-type]'));
            names = new Map();
            rows.forEach(r => {
                if (r.dataset.type === 'folder') names.set(r.dataset.path, r.dataset.name);
            });
        }

        function pathFromHash() {
            let key;
            try { key = decodeURIComponent(location.hash.slice(1)); } catch (e) { return ''; }
            while (key && !names.has(key)) {
                const i = key.lastIndexOf('/');
                key = i === -1 ? '' : key.slice(0, i);
            }
            return key;
        }

        function makeCrumb(label, onClick) {
            if (!onClick) {
                const span = document.createElement('span');
                span.className = 'crumb current';
                span.setAttribute('aria-current', 'page');
                span.textContent = label;
                return span;
            }
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'crumb';
            btn.textContent = label;
            btn.addEventListener('click', onClick);
            return btn;
        }

        function addSeparator() {
            const sep = document.createElement('span');
            sep.className = 'crumb-sep';
            sep.textContent = '/';
            breadcrumb.appendChild(sep);
        }

        function renderBreadcrumb(searching, query) {
            breadcrumb.textContent = '';

            if (searching) {
                breadcrumb.appendChild(makeCrumb('My Files', () => navigate('')));
                addSeparator();
                breadcrumb.appendChild(makeCrumb('Search results for \u201C' + query + '\u201D', null));
                return;
            }
            if (currentPath === '') {
                breadcrumb.appendChild(makeCrumb('My Files', null));
                return;
            }

            breadcrumb.appendChild(makeCrumb('My Files', () => navigate('')));
            const parts = currentPath.split('/');
            parts.forEach((_, i) => {
                const key = parts.slice(0, i + 1).join('/');
                addSeparator();
                const isLast = i === parts.length - 1;
                breadcrumb.appendChild(makeCrumb(names.get(key) || parts[i], isLast ? null : () => navigate(key)));
            });
        }

        function render() {
            const rawQuery = searchInput ? searchInput.value.trim() : '';
            const query = rawQuery.toLowerCase();
            const searching = query.length > 0;

            explorer.classList.toggle('searching', searching);
            renderBreadcrumb(searching, rawQuery);
            document.querySelectorAll('.parent-key').forEach(i => i.value = currentPath);

            let visible;
            if (searching) {
                visible = rows.filter(r => {
                    const text = Array.from(r.cells).slice(0, -1).map(c => c.textContent).join(' ')
                               + ' ' + (r.dataset.trail || '');
                    return text.toLowerCase().includes(query);
                });
            } else {
                visible = rows.filter(r => r.dataset.parent === currentPath);
                if (currentPath === '') {
                    visible.sort((a, b) => Number(a.dataset.idx) - Number(b.dataset.idx)); // latest first
                } else {
                    visible.sort((a, b) => {
                        if (a.dataset.type !== b.dataset.type) return a.dataset.type === 'folder' ? -1 : 1;
                        return a.dataset.name.localeCompare(b.dataset.name, undefined, { numeric: true, sensitivity: 'base' });
                    });
                }
            }

            rows.forEach(r => { r.hidden = true; r.classList.remove('is-last'); });
            visible.forEach(r => { r.hidden = false; body.appendChild(r); });
            body.appendChild(messageRow);

            if (visible.length === 0) {
                messageCell.textContent = searching ? 'No files match \u201C' + rawQuery + '\u201D.' : 'This folder is empty.';
                messageRow.hidden = false;
            } else {
                messageRow.hidden = true;
                visible[visible.length - 1].classList.add('is-last');
            }
        }

        function navigate(path) {
            if (searchInput) searchInput.value = '';
            currentPath = path;
            history.pushState(null, '', location.pathname + location.search + (path ? '#' + encodeURIComponent(path) : ''));
            render();
        }

        // Soft refresh: re-read the table rows from the server without a page load.
        refreshList = async () => {
            const startedOn = pagePath;
            try {
                const res = await fetch(location.pathname + location.search);
                const doc = new DOMParser().parseFromString(await res.text(), 'text/html');
                if (pagePath !== startedOn || !body.isConnected) return;   // user already left this page
                const fresh = doc.querySelectorAll('#filesBody tr[data-type]');
                if (fresh.length === 0) return reloadView();

                body.querySelectorAll('tr[data-type]').forEach(r => r.remove());
                body.prepend(...fresh);
                formatBytes(body);
                loadRows();
                currentPath = pathFromHash();
                render();
            } catch (e) {
                if (pagePath === startedOn) reloadView();
            }
        };

        body.addEventListener('click', (e) => {
            if (e.target.closest('a, button, details, form')) return;
            const row = e.target.closest('tr.folder-row');
            if (row) navigate(row.dataset.path);
        });

        body.addEventListener('keydown', (e) => {
            if ((e.key === 'Enter' || e.key === ' ') && e.target.matches('tr.folder-row')) {
                e.preventDefault();
                navigate(e.target.dataset.path);
            }
        });

        onPopState = () => {
            if (searchInput) searchInput.value = '';
            currentPath = pathFromHash();
            render();
        };

        if (searchInput) searchInput.addEventListener('input', render);

        loadRows();
        currentPath = pathFromHash();
        render();
    }


    function initUploadForms() {
        document.querySelectorAll('form.upload-form').forEach(form => {
            form.addEventListener('submit', (e) => {
                e.preventDefault();
                const files = Array.from(form.querySelector('input[type="file"]').files);
                if (files.length === 0) return;

                const csrfInput = form.querySelector('input[name="_csrf"]');
                const csrf = csrfInput ? { name: csrfInput.name, value: csrfInput.value } : null; // plain strings, not DOM
                const parentKey = form.querySelector('.parent-key').value;                         // location captured now
                const newFolderId = form.querySelector('[name="newFolder"]') ? uuid() : '';
                const batch = createBatch(files);

                files.forEach(file => pending.push({ file, batch, csrf, parentKey, newFolderId, loaded: 0 }));

                form.reset();
                form.querySelector('.file-selection-label').textContent = 'No selection';
                pump();
            });
        });
    }

 
    function createBatch(files) {
        const first = files[0].webkitRelativePath;
        const label = first ? first.split('/')[0]
                    : files.length === 1 ? files[0].name
                    : files.length + ' files';

        const el = document.createElement('li');
        const name = document.createElement('div');
        const bar = document.createElement('progress');
        const text = document.createElement('small');
        name.className = 'upload-name';
        name.textContent = label;
        bar.max = 100;
        el.append(name, bar, text);
        uploadList.appendChild(el);

        const batch = {
            el, bar, text,
            total: files.length, done: 0, failed: 0, error: '',
            bytes: files.reduce((sum, f) => sum + f.size, 0), loaded: 0
        };
        el.addEventListener('click', () => {
            if (batch.done + batch.failed === batch.total) el.remove();
        });
        paint(batch);
        return batch;
    }

    function paint(b) {
        const pct = Math.min(100, Math.round(b.loaded / (b.bytes || 1) * 100));
        const finished = b.done + b.failed;
        const saving = pct === 100 && finished < b.total;

        b.bar.value = pct;
        b.text.textContent = (saving ? 'Saving\u2026 ' : pct + '% \u00B7 ')
            + finished + '/' + b.total + ' files'
            + (b.failed ? ', ' + b.failed + ' failed (' + b.error + ')' : '');
    }

    function pump() {
        while (active < MAX_PARALLEL && pending.length) send(pending.shift());
    }

    function send(job) {
        active++;
        const data = new FormData();
        if (job.csrf) data.append(job.csrf.name, job.csrf.value);
        data.append('parentKey', job.parentKey);
        if (job.newFolderId) data.append('newFolderId', job.newFolderId);
        data.append('file', job.file, job.file.webkitRelativePath || job.file.name);

        const xhr = new XMLHttpRequest();
        xhr.open('POST', uploadUrl);
        xhr.upload.onprogress = (e) => {
            const loaded = Math.min(e.loaded, job.file.size);
            job.batch.loaded += loaded - job.loaded;
            job.loaded = loaded;
            paint(job.batch);
        };
        xhr.onload = () => finish(job, xhr.status === 200, errorOf(xhr));
        xhr.onerror = () => finish(job, false, 'Network error');
        xhr.send(data);
    }

    function errorOf(xhr) {
        if (xhr.status === 401) return 'Session expired, log in again';
        try { return JSON.parse(xhr.responseText).error; } catch (e) { return 'Error ' + xhr.status; }
    }

    function finish(job, ok, error) {
        const b = job.batch;
        active--;

        if (ok) {
            b.loaded += job.file.size - job.loaded;
            b.done++;
        } else {
            b.failed++;
            b.error = error;
        }
        paint(b);

        if (b.done + b.failed === b.total) {
            b.el.classList.add(b.failed ? 'failed' : 'done');
            if (!b.failed) setTimeout(() => b.el.remove(), 8000);
        }

        pump();
        if (!uploadsRunning()) refreshList();   
    }

 
    async function loadPage(url, { mode = 'push', options, fallback = url } = {}) {
     
        try {
            const res = await fetch(url, options);
            const finalUrl = new URL(res.url);
            const isHtml = (res.headers.get('content-type') || '').includes('text/html');
            if (!res.ok || !isHtml || !PAGE_RE.test(finalUrl.pathname)) throw new Error('not swappable');

            const doc = new DOMParser().parseFromString(await res.text(), 'text/html');

            if (mode === 'push') {
                (finalUrl.href === location.href ? history.replaceState : history.pushState)
                    .call(history, null, '', finalUrl.href);
            }
            pagePath = location.pathname;
            swapBody(doc);
            initPage();
            if (mode === 'push') window.scrollTo(0, 0);
        } catch (e) {
            location.assign(fallback);       
        }
    }

    function swapBody(doc) {
        document.title = doc.title;
        const incomingPanel = doc.getElementById('uploadList');
        if (incomingPanel) incomingPanel.remove();      

        Array.from(document.body.children).forEach(el => {
            if (el !== uploadList && el.tagName !== 'SCRIPT') el.remove();
        });
        Array.from(doc.body.children).forEach(el => {
            if (el.tagName !== 'SCRIPT') document.body.insertBefore(document.adoptNode(el), uploadList);
        });
    }

    document.addEventListener('click', (e) => {
        if (!uploadsRunning() || e.defaultPrevented || e.button !== 0 ||
            e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;

        const a = e.target.closest('a[href]');
        if (!a || a.target || a.hasAttribute('download') ||
            a.origin !== location.origin || !PAGE_RE.test(a.pathname)) return;

        e.preventDefault();
        if (a.pathname === location.pathname && a.search === location.search) return; // already here
        loadPage(a.href);
    });

 
    document.addEventListener('submit', (e) => {
        const form = e.target;
        if (!uploadsRunning() || e.defaultPrevented || form.matches('.upload-form')) return;

        const action = new URL(form.action, location.href);
        const isPost = (form.method || 'get').toLowerCase() === 'post';
        if (!isPost || action.origin !== location.origin || /\/logout\/?$/.test(action.pathname) ||
            form.enctype === 'multipart/form-data') return;

        e.preventDefault();
        loadPage(action.href, {
            options: { method: 'POST', body: new URLSearchParams(new FormData(form)) },
            fallback: location.href
        });
    });

    window.addEventListener('popstate', () => {
        if (location.pathname !== pagePath) loadPage(location.href, { mode: 'none' });
        else onPopState();
    });

  
    window.addEventListener('beforeunload', (e) => {
        if (uploadsRunning()) { e.preventDefault(); e.returnValue = ''; }
    });

    document.addEventListener('click', async (e) => {
        const modal = document.getElementById('deleteModal');
        if (!modal) return;

        const trigger = e.target.closest('.trigger-delete');
        if (trigger) {
            e.preventDefault();
            pendingDeleteForm = trigger.closest('form');

            const isFolder = trigger.getAttribute('data-kind') === 'folder';
            const count = parseInt(trigger.getAttribute('data-count'), 10);
            const name = trigger.getAttribute('data-filename') || (isFolder ? 'this folder' : 'this file');

            document.getElementById('modalTitle').textContent = isFolder ? 'Delete Folder' : 'Delete File';
            document.getElementById('modalFileName').textContent = name;
            document.getElementById('modalExtra').textContent = isFolder
                ? ' and all ' + (isNaN(count) ? '' : count + ' ') + 'file(s) inside it' : '';
            document.getElementById('confirmDeleteBtn').textContent = isFolder ? 'Delete Folder' : 'Delete File';
            modal.classList.add('active');
        } else if (e.target.closest('#cancelDeleteBtn')) {
            modal.classList.remove('active');
            pendingDeleteForm = null;
        } else if (e.target.closest('#confirmDeleteBtn') && pendingDeleteForm) {
            const form = pendingDeleteForm;
            pendingDeleteForm = null;
            modal.classList.remove('active');
            await fetch(form.action, { method: 'POST', body: new URLSearchParams(new FormData(form)) });
            refreshList();
        }
    });


    document.addEventListener('DOMContentLoaded', () => {
        ensureUploadPanel();
        initPage();
    });
})();