/* Sign-in page. Copies the CSRF token from the XSRF-TOKEN cookie into the form
   and shows the error or signed-out note that Spring puts in the query string. */

'use strict';

const readCookie = (name) => {
    const match = document.cookie.match(new RegExp('(?:^|;\\s*)' + name + '=([^;]+)'));
    return match ? decodeURIComponent(match[1]) : '';
};

function initLogin() {
    try {
        const stored = localStorage.getItem('wyntrix-theme');
        if (stored === 'dark' || stored === 'light') {
            document.documentElement.dataset.theme = stored;
        } else if (window.matchMedia('(prefers-color-scheme: dark)').matches) {
            document.documentElement.dataset.theme = 'dark';
        }
    } catch (ignore) { /* private mode */ }

    const tokenField = document.getElementById('csrf-token');
    const form = document.getElementById('login-form');
    const error = document.getElementById('login-error');
    const note = document.getElementById('login-note');
    const params = new URLSearchParams(window.location.search);

    if (tokenField) tokenField.value = readCookie('XSRF-TOKEN');
    if (params.has('error')) error.hidden = false;
    if (params.has('logout')) {
        note.textContent = 'You are signed out.';
        note.hidden = false;
    }

    form.addEventListener('submit', (event) => {
        tokenField.value = readCookie('XSRF-TOKEN') || tokenField.value;
        if (!form.username.value.trim() || !form.password.value) {
            event.preventDefault();
            error.textContent = 'Enter your username and password.';
            error.hidden = false;
        }
    });
}

document.addEventListener('DOMContentLoaded', initLogin);
