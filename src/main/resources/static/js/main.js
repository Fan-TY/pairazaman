document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('i.bi').forEach(function (icono) {
        icono.setAttribute('aria-hidden', 'true');
    });

    document.querySelectorAll('table thead th:not([scope])').forEach(function (th) {
        th.setAttribute('scope', 'col');
    });

    const path = window.location.pathname;
    document.querySelectorAll('#navbarContent .navbar-nav .nav-link[href]').forEach(function (link) {
        const href = link.getAttribute('href');
        if (href && href !== '#' && (path === href || path.startsWith(href + '/'))) {
            link.classList.add('active');
            link.setAttribute('aria-current', 'page');
        }
    });
});