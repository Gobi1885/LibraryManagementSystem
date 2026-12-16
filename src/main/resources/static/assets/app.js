/* Wyntrix Library front end.
   One page, four views. All data comes from /api and all colours from the
   tokens in styles.css, so the dark mode switch only swaps one attribute. */

'use strict';

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

const VIEWS = {
    dashboard: { title: 'Dashboard', subtitle: 'The library at a glance' },
    books: { title: 'Books', subtitle: 'The catalogue' },
    members: { title: 'Members', subtitle: 'Everyone who can borrow' },
    loans: { title: 'Borrowing', subtitle: 'The loan ledger' }
};

const state = { view: 'dashboard', reload: null };

/* ---------- Helpers ---------- */

const esc = (value) => value === null || value === undefined
    ? ''
    : String(value).replace(/[&<>"']/g, (c) => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));

const fmtDate = (iso) => {
    if (!iso) return '—';
    const date = new Date(iso + 'T00:00:00');
    return Number.isNaN(date.getTime())
        ? iso
        : date.toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
};

const plural = (count, word) => `${count} ${word}${count === 1 ? '' : 's'}`;

async function api(path, options = {}) {
    const response = await fetch('/api' + path, {
        headers: { 'Content-Type': 'application/json' },
        ...options
    });
    if (response.status === 204) return null;
    const body = await response.json().catch(() => null);
    if (!response.ok) {
        const error = new Error(body && body.message ? body.message : 'The server could not complete that request.');
        error.fieldErrors = (body && body.fieldErrors) || {};
        throw error;
    }
    return body;
}

const reportError = (error) => toast(error.message, 'error');

let toastTimer = null;
function toast(message, kind = 'ok') {
    const box = $('#toast');
    box.textContent = message;
    box.className = 'toast show' + (kind === 'error' ? ' error' : '');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { box.className = 'toast'; }, 3200);
}

/* ---------- Theme ---------- */

function applyTheme(theme) {
    document.documentElement.dataset.theme = theme;
    const toggle = $('#theme-toggle');
    toggle.setAttribute('aria-pressed', String(theme === 'dark'));
    toggle.title = theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode';
    try { localStorage.setItem('wyntrix-theme', theme); } catch (ignore) { /* private mode */ }
}

function initTheme() {
    let stored = null;
    try { stored = localStorage.getItem('wyntrix-theme'); } catch (ignore) { /* private mode */ }
    const preferred = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    applyTheme(stored === 'dark' || stored === 'light' ? stored : preferred);
    $('#theme-toggle').addEventListener('click', () => {
        applyTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark');
    });
}

/* ---------- Dialog ---------- */

function openDialog({ title, body, submitLabel = 'Save', onSubmit }) {
    const dialog = $('#dialog');
    dialog.innerHTML = `
        <form class="dialog-form" novalidate>
            <h2>${esc(title)}</h2>
            <div class="dialog-body">${body}</div>
            <p class="form-error" hidden></p>
            <div class="dialog-actions">
                <button type="button" class="btn ghost" data-cancel>Cancel</button>
                <button type="submit" class="btn primary">${esc(submitLabel)}</button>
            </div>
        </form>`;
    const form = $('form', dialog);
    const errorBox = $('.form-error', dialog);
    $('[data-cancel]', dialog).addEventListener('click', () => dialog.close());

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        errorBox.hidden = true;
        $$('.input.invalid', form).forEach((el) => el.classList.remove('invalid'));
        const submit = $('button[type=submit]', form);
        submit.disabled = true;
        try {
            await onSubmit(new FormData(form));
            dialog.close();
        } catch (error) {
            errorBox.textContent = error.message;
            errorBox.hidden = false;
            Object.keys(error.fieldErrors || {}).forEach((field) => {
                const input = form.elements[field];
                if (input) input.classList.add('invalid');
            });
        } finally {
            submit.disabled = false;
        }
    });

    dialog.showModal();
    const first = $('input, select, textarea', form);
    if (first) first.focus();
}

function confirmDialog({ title, message, label = 'Delete' }) {
    return new Promise((resolve) => {
        openDialog({
            title,
            submitLabel: label,
            body: `<p class="hint">${esc(message)}</p>`,
            onSubmit: async () => { resolve(true); }
        });
        $('#dialog').addEventListener('close', () => resolve(false), { once: true });
    });
}

async function refresh() {
    if (state.reload) {
        await state.reload();
    } else {
        await renderView(state.view);
    }
}

/* ---------- Dashboard ---------- */

async function renderDashboard(view) {
    state.reload = () => renderView('dashboard');
    const [stats, loans] = await Promise.all([api('/stats'), api('/loans')]);
    const recent = loans.slice(0, 6);
    const overdue = loans.filter((loan) => loan.status === 'OVERDUE');

    view.innerHTML = `
        <section class="stat-grid">
            ${statCard('Titles', stats.totalTitles)}
            ${statCard('Copies on the shelf', stats.availableCopies)}
            ${statCard('Books on loan', stats.activeLoans)}
            ${statCard('Overdue', stats.overdueLoans, 'attention')}
            ${statCard('Members', stats.totalUsers)}
            ${statCard('Completed loans', stats.returnedLoans)}
        </section>
        <section class="panel-grid">
            <article class="card">
                <h2>Latest borrowing</h2>
                ${recent.length ? recent.map(movementRow).join('') : '<p class="empty-state">No loans yet.</p>'}
            </article>
            <article class="card">
                <h2>Needs attention</h2>
                ${overdue.length ? overdue.map(overdueRow).join('') : '<p class="empty-state">Nothing is overdue. Good.</p>'}
            </article>
        </section>`;

    $$('[data-return]', view).forEach((button) => {
        button.addEventListener('click', () => returnLoan(Number(button.dataset.return)));
    });
}

function statCard(label, value, modifier = '') {
    return `<article class="stat ${modifier}">
        <div class="label">${esc(label)}</div>
        <div class="value">${esc(value)}</div>
    </article>`;
}

function movementRow(loan) {
    return `<div class="movement">
        <div class="who">
            <strong>${esc(loan.bookTitle)}</strong>
            <span>${esc(loan.userName)}</span>
        </div>
        <span class="when">${fmtDate(loan.borrowedOn)}</span>
    </div>`;
}

function overdueRow(loan) {
    return `<div class="movement">
        <div class="who">
            <strong>${esc(loan.bookTitle)}</strong>
            <span>${esc(loan.userName)} · ${plural(loan.daysOverdue, 'day')} late</span>
        </div>
        <button class="btn small tonal" type="button" data-return="${loan.id}">Return</button>
    </div>`;
}

async function returnLoan(id) {
    try {
        await api(`/loans/${id}/return`, { method: 'POST' });
        toast('Loan marked as returned.');
        await refresh();
    } catch (error) {
        toast(error.message, 'error');
    }
}

/* ---------- Books ---------- */

async function renderBooks(view) {
    const categories = await api('/books/categories');
    view.innerHTML = `
        <div class="toolbar">
            <input id="book-search" class="input search" type="search" placeholder="Search title, author, ISBN or category…" aria-label="Search books">
            <select id="book-category" class="input" aria-label="Category">
                <option value="">All categories</option>
                ${categories.map((category) => `<option value="${esc(category)}">${esc(category)}</option>`).join('')}
            </select>
            <select id="book-availability" class="input" aria-label="Availability">
                <option value="all">All copies</option>
                <option value="available">Available now</option>
                <option value="unavailable">All out</option>
            </select>
            <span class="spacer"></span>
            <button class="btn primary" id="add-book" type="button">Add book</button>
        </div>
        <div class="table-wrap">
            <table>
                <thead>
                    <tr>
                        <th>Title</th>
                        <th>Author</th>
                        <th>Category</th>
                        <th>ISBN</th>
                        <th>Copies</th>
                        <th class="actions">Actions</th>
                    </tr>
                </thead>
                <tbody id="book-rows"></tbody>
            </table>
        </div>
        <p class="table-count" id="book-count"></p>`;

    const search = $('#book-search');
    const category = $('#book-category');
    const availability = $('#book-availability');
    const rows = $('#book-rows');
    const count = $('#book-count');

    const reload = async () => {
        const params = new URLSearchParams({
            q: search.value.trim(),
            category: category.value,
            availability: availability.value
        });
        const books = await api('/books?' + params);
        rows.innerHTML = books.length
            ? books.map(bookRow).join('')
            : '<tr><td colspan="6" class="empty">No books match these filters.</td></tr>';
        count.textContent = plural(books.length, 'title');
    };

    let timer = null;
    search.addEventListener('input', () => {
        clearTimeout(timer);
        timer = setTimeout(() => reload().catch(reportError), 200);
    });
    category.addEventListener('change', () => reload().catch(reportError));
    availability.addEventListener('change', () => reload().catch(reportError));
    $('#add-book').addEventListener('click', () => openBookForm(null));

    rows.addEventListener('click', (event) => {
        const button = event.target.closest('button[data-action]');
        if (!button) return;
        const id = Number(button.dataset.id);
        if (button.dataset.action === 'borrow') openBorrowDialog(id, null);
        if (button.dataset.action === 'edit') openBookForm(id);
        if (button.dataset.action === 'delete') deleteBook(id);
    });

    state.reload = reload;
    await reload();
}

function bookRow(book) {
    const detail = [book.publisher, book.publishedYear].filter(Boolean).join(' · ');
    return `<tr>
        <td><span class="title">${esc(book.title)}</span>${detail ? `<span class="sub">${esc(detail)}</span>` : ''}</td>
        <td>${esc(book.author)}</td>
        <td>${esc(book.category || '—')}</td>
        <td>${esc(book.isbn)}</td>
        <td><strong>${esc(book.availableCopies)}</strong> / ${esc(book.totalCopies)}</td>
        <td class="actions">
            <button class="btn small tonal" type="button" data-action="borrow" data-id="${book.id}"
                ${book.available ? '' : 'disabled'} title="${book.available ? 'Borrow a copy' : 'Every copy is out'}">Borrow</button>
            <button class="btn small ghost" type="button" data-action="edit" data-id="${book.id}">Edit</button>
            <button class="btn small text danger" type="button" data-action="delete" data-id="${book.id}">Delete</button>
        </td>
    </tr>`;
}

async function openBookForm(id) {
    let book = null;
    if (id) {
        try {
            book = await api(`/books/${id}`);
        } catch (error) {
            toast(error.message, 'error');
            return;
        }
    }
    openDialog({
        title: book ? 'Edit book' : 'Add a book',
        submitLabel: book ? 'Save changes' : 'Add book',
        body: `<div class="grid-2">
            <label class="field span-2">Title
                <input class="input" name="title" maxlength="200" required value="${esc(book ? book.title : '')}">
            </label>
            <label class="field">Author
                <input class="input" name="author" maxlength="150" required value="${esc(book ? book.author : '')}">
            </label>
            <label class="field">ISBN
                <input class="input" name="isbn" maxlength="20" required value="${esc(book ? book.isbn : '')}">
            </label>
            <label class="field">Category
                <input class="input" name="category" maxlength="80" value="${esc(book ? book.category : '')}">
            </label>
            <label class="field">Publisher
                <input class="input" name="publisher" maxlength="120" value="${esc(book ? book.publisher : '')}">
            </label>
            <label class="field">Year
                <input class="input" name="publishedYear" type="number" min="0" max="2100" value="${esc(book && book.publishedYear ? book.publishedYear : '')}">
            </label>
            <label class="field">Total copies
                <input class="input" name="totalCopies" type="number" min="1" max="10000" required value="${esc(book ? book.totalCopies : 1)}">
            </label>
            <label class="field span-2">Description
                <textarea class="input" name="description" maxlength="1000">${esc(book ? book.description : '')}</textarea>
            </label>
        </div>`,
        onSubmit: async (form) => {
            const payload = {
                title: form.get('title'),
                author: form.get('author'),
                isbn: form.get('isbn'),
                category: form.get('category') || null,
                publisher: form.get('publisher') || null,
                publishedYear: form.get('publishedYear') ? Number(form.get('publishedYear')) : null,
                totalCopies: Number(form.get('totalCopies')),
                description: form.get('description') || null
            };
            if (book) {
                await api(`/books/${book.id}`, { method: 'PUT', body: JSON.stringify(payload) });
                toast('Book updated.');
            } else {
                await api('/books', { method: 'POST', body: JSON.stringify(payload) });
                toast('Book added.');
            }
            await refresh();
        }
    });
}

async function deleteBook(id) {
    if (!await confirmDialog({
        title: 'Delete this book?',
        message: 'The catalogue entry and its returned loan history will be removed. This cannot be undone.'
    })) return;
    try {
        await api(`/books/${id}`, { method: 'DELETE' });
        toast('Book deleted.');
        await refresh();
    } catch (error) {
        toast(error.message, 'error');
    }
}

/* ---------- Members ---------- */

async function renderMembers(view) {
    view.innerHTML = `
        <div class="toolbar">
            <input id="member-search" class="input search" type="search" placeholder="Search name, email or phone…" aria-label="Search members">
            <span class="spacer"></span>
            <button class="btn primary" id="add-member" type="button">Add member</button>
        </div>
        <div class="table-wrap">
            <table class="members">
                <thead>
                    <tr>
                        <th>Name</th>
                        <th>Contact</th>
                        <th>Role</th>
                        <th>Joined</th>
                        <th>On loan</th>
                        <th class="actions">Actions</th>
                    </tr>
                </thead>
                <tbody id="member-rows"></tbody>
            </table>
        </div>
        <p class="table-count" id="member-count"></p>`;

    const search = $('#member-search');
    const rows = $('#member-rows');
    const count = $('#member-count');

    const reload = async () => {
        const members = await api('/members?' + new URLSearchParams({ q: search.value.trim() }));
        rows.innerHTML = members.length
            ? members.map(memberRow).join('')
            : '<tr><td colspan="6" class="empty">No members match this search.</td></tr>';
        count.textContent = plural(members.length, 'member');
    };

    let timer = null;
    search.addEventListener('input', () => {
        clearTimeout(timer);
        timer = setTimeout(() => reload().catch(reportError), 200);
    });
    $('#add-member').addEventListener('click', () => openMemberForm(null));

    rows.addEventListener('click', (event) => {
        const button = event.target.closest('button[data-action]');
        if (!button) return;
        const id = Number(button.dataset.id);
        if (button.dataset.action === 'borrow') openBorrowDialog(null, id);
        if (button.dataset.action === 'edit') openMemberForm(id);
        if (button.dataset.action === 'delete') deleteMember(id);
    });

    state.reload = reload;
    await reload();
}

function memberRow(member) {
    const contact = member.phone ? `${member.email} · ${member.phone}` : member.email;
    return `<tr>
        <td><span class="title">${esc(member.name)}</span></td>
        <td>${esc(contact)}</td>
        <td><span class="badge role">${esc(member.role === 'LIBRARIAN' ? 'Librarian' : 'Member')}</span></td>
        <td>${fmtDate(member.joinedOn)}</td>
        <td>${esc(member.activeLoans)}</td>
        <td class="actions">
            <button class="btn small tonal" type="button" data-action="borrow" data-id="${member.id}">Borrow</button>
            <button class="btn small ghost" type="button" data-action="edit" data-id="${member.id}">Edit</button>
            <button class="btn small text danger" type="button" data-action="delete" data-id="${member.id}">Delete</button>
        </td>
    </tr>`;
}

async function openMemberForm(id) {
    let member = null;
    if (id) {
        try {
            member = await api(`/members/${id}`);
        } catch (error) {
            toast(error.message, 'error');
            return;
        }
    }
    openDialog({
        title: member ? 'Edit member' : 'Add a member',
        submitLabel: member ? 'Save changes' : 'Add member',
        body: `<div class="grid-2">
            <label class="field span-2">Full name
                <input class="input" name="name" maxlength="120" required value="${esc(member ? member.name : '')}">
            </label>
            <label class="field">Email
                <input class="input" name="email" type="email" maxlength="160" required value="${esc(member ? member.email : '')}">
            </label>
            <label class="field">Phone
                <input class="input" name="phone" maxlength="30" value="${esc(member && member.phone ? member.phone : '')}">
            </label>
            <label class="field">Role
                <select class="input" name="role">
                    <option value="MEMBER" ${member && member.role === 'LIBRARIAN' ? '' : 'selected'}>Member</option>
                    <option value="LIBRARIAN" ${member && member.role === 'LIBRARIAN' ? 'selected' : ''}>Librarian</option>
                </select>
            </label>
        </div>`,
        onSubmit: async (form) => {
            const payload = {
                name: form.get('name'),
                email: form.get('email'),
                phone: form.get('phone') || null,
                role: form.get('role')
            };
            if (member) {
                await api(`/members/${member.id}`, { method: 'PUT', body: JSON.stringify(payload) });
                toast('Member updated.');
            } else {
                await api('/members', { method: 'POST', body: JSON.stringify(payload) });
                toast('Member added.');
            }
            await refresh();
        }
    });
}

async function deleteMember(id) {
    if (!await confirmDialog({
        title: 'Delete this member?',
        message: 'The member and their loan history will be removed. Return any books they still hold first.'
    })) return;
    try {
        await api(`/members/${id}`, { method: 'DELETE' });
        toast('Member deleted.');
        await refresh();
    } catch (error) {
        toast(error.message, 'error');
    }
}

/* ---------- Borrowing ---------- */

async function renderLoans(view) {
    const filters = [
        ['all', 'All'], ['active', 'Active'], ['overdue', 'Overdue'], ['returned', 'Returned']
    ];
    view.innerHTML = `
        <div class="toolbar">
            <div class="tabs" role="tablist">
                ${filters.map(([value, label], index) => `
                    <button class="tab ${index === 0 ? 'active' : ''}" type="button" data-status="${value}" role="tab">${label}</button>`).join('')}
            </div>
            <span class="spacer"></span>
            <button class="btn primary" id="new-loan" type="button">Borrow a book</button>
        </div>
        <div class="table-wrap">
            <table>
                <thead>
                    <tr>
                        <th>Book</th>
                        <th>Member</th>
                        <th>Borrowed</th>
                        <th>Due</th>
                        <th>Status</th>
                        <th class="actions">Actions</th>
                    </tr>
                </thead>
                <tbody id="loan-rows"></tbody>
            </table>
        </div>
        <p class="table-count" id="loan-count"></p>`;

    const rows = $('#loan-rows');
    const count = $('#loan-count');
    let status = 'all';

    const reload = async () => {
        const loans = await api('/loans?' + new URLSearchParams({ status }));
        rows.innerHTML = loans.length
            ? loans.map(loanRow).join('')
            : '<tr><td colspan="6" class="empty">No loans in this view.</td></tr>';
        count.textContent = plural(loans.length, 'loan');
    };

    $$('.tab', view).forEach((tab) => {
        tab.addEventListener('click', () => {
            status = tab.dataset.status;
            $$('.tab', view).forEach((other) => other.classList.toggle('active', other === tab));
            reload().catch(reportError);
        });
    });
    $('#new-loan').addEventListener('click', () => openBorrowDialog(null, null));

    rows.addEventListener('click', (event) => {
        const button = event.target.closest('button[data-return]');
        if (button) returnLoan(Number(button.dataset.return));
    });

    state.reload = reload;
    await reload();
}

function loanRow(loan) {
    const badge = loan.status.toLowerCase();
    const label = loan.status === 'ACTIVE' ? 'Active' : loan.status === 'OVERDUE' ? 'Overdue' : 'Returned';
    const late = loan.status === 'OVERDUE' ? `<span class="sub">${plural(loan.daysOverdue, 'day')} late</span>` : '';
    return `<tr>
        <td><span class="title">${esc(loan.bookTitle)}</span><span class="sub">${esc(loan.bookAuthor)}</span></td>
        <td><span class="title">${esc(loan.userName)}</span><span class="sub">${esc(loan.userEmail)}</span></td>
        <td>${fmtDate(loan.borrowedOn)}</td>
        <td>${fmtDate(loan.dueOn)}${late}</td>
        <td><span class="badge ${badge}">${label}</span></td>
        <td class="actions">
            ${loan.status === 'RETURNED'
                ? `<span class="sub">Returned ${fmtDate(loan.returnedOn)}</span>`
                : `<button class="btn small tonal" type="button" data-return="${loan.id}">Return</button>`}
        </td>
    </tr>`;
}

async function openBorrowDialog(bookId, userId) {
    let books;
    let members;
    try {
        [books, members] = await Promise.all([
            api('/books?availability=available'),
            api('/members')
        ]);
    } catch (error) {
        toast(error.message, 'error');
        return;
    }
    if (!books.length) {
        toast('Every copy is out. Add copies or wait for a return.', 'error');
        return;
    }
    if (!members.length) {
        toast('Add a member before lending a book.', 'error');
        return;
    }
    const bookOptions = books.map((book) => `<option value="${book.id}" ${book.id === bookId ? 'selected' : ''}>
        ${esc(book.title)} — ${esc(book.author)} (${book.availableCopies} free)</option>`).join('');
    const memberOptions = members.map((member) => `<option value="${member.id}" ${member.id === userId ? 'selected' : ''}>
        ${esc(member.name)} — ${esc(member.email)}</option>`).join('');

    openDialog({
        title: 'Borrow a book',
        submitLabel: 'Borrow',
        body: `<div class="grid-2">
            <label class="field span-2">Book
                <select class="input" name="bookId">${bookOptions}</select>
            </label>
            <label class="field">Member
                <select class="input" name="userId">${memberOptions}</select>
            </label>
            <label class="field">Loan period (days)
                <input class="input" name="dueInDays" type="number" min="1" max="365" value="14" required>
            </label>
        </div>`,
        onSubmit: async (form) => {
            await api('/loans', {
                method: 'POST',
                body: JSON.stringify({
                    bookId: Number(form.get('bookId')),
                    userId: Number(form.get('userId')),
                    dueInDays: Number(form.get('dueInDays'))
                })
            });
            toast('Book lent out.');
            await refresh();
        }
    });
}

/* ---------- Routing ---------- */

async function renderView(name) {
    state.view = name;
    const meta = VIEWS[name];
    $('#page-title').textContent = meta.title;
    $('#page-subtitle').textContent = meta.subtitle;
    $$('.nav-item').forEach((item) => item.classList.toggle('active', item.dataset.view === name));

    const view = $('#view');
    view.innerHTML = '<p class="loading">Loading…</p>';
    try {
        if (name === 'dashboard') await renderDashboard(view);
        if (name === 'books') await renderBooks(view);
        if (name === 'members') await renderMembers(view);
        if (name === 'loans') await renderLoans(view);
    } catch (error) {
        state.reload = () => renderView(name);
        view.innerHTML = `<div class="card empty-state">
            <h2>Could not load this page</h2>
            <p>${esc(error.message)}</p>
        </div>`;
    }
}

function init() {
    initTheme();
    $$('.nav-item').forEach((item) => {
        item.addEventListener('click', () => renderView(item.dataset.view));
    });
    $('#refresh').addEventListener('click', () => refresh().catch(reportError));
    renderView('dashboard');
}

document.addEventListener('DOMContentLoaded', init);
