/**
 * Shared front-end helpers.
 * Spring Security rejects any POST/PUT/DELETE without a valid CSRF token, including AJAX calls.
 * The token and header name are rendered into <meta> tags by fragments/layout.html.
 */
(function () {
    'use strict';

    const csrfToken  = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    /** fetch() wrapper that adds the CSRF header and JSON defaults. */
    window.csrfFetch = function (url, options = {}) {
        const headers = Object.assign({ 'X-Requested-With': 'XMLHttpRequest' }, options.headers || {});
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }
        return fetch(url, Object.assign({}, options, { headers, credentials: 'same-origin' }));
    };

    /** jQuery AJAX gets the same header automatically. */
    if (window.jQuery && csrfToken && csrfHeader) {
        window.jQuery.ajaxPrefilter(function (opts, original, xhr) {
            if (!opts.crossDomain) {
                xhr.setRequestHeader(csrfHeader, csrfToken);
            }
        });
    }
})();

/** Mobile navigation: the sidebar slides in over the page and closes on Escape or an outside click. */
(function () {
    'use strict';
    const toggle = document.getElementById('sidebarToggle');
    const sidebar = document.getElementById('appSidebar');
    if (!toggle || !sidebar) { return; }
    const close = () => { sidebar.classList.remove('open'); toggle.setAttribute('aria-expanded', 'false'); };
    toggle.addEventListener('click', (e) => {
        e.stopPropagation();
        const open = sidebar.classList.toggle('open');
        toggle.setAttribute('aria-expanded', String(open));
    });
    document.addEventListener('click', (e) => { if (!sidebar.contains(e.target)) { close(); } });
    document.addEventListener('keydown', (e) => { if (e.key === 'Escape') { close(); } });
})();
