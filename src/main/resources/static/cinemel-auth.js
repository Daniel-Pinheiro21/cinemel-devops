// Sessão do usuário no navegador: guarda o token JWT devolvido por /auth/login
// e o envia no cabeçalho Authorization de cada chamada à API.
const CineMelAuth = (() => {
    const storageKey = "cinemel-sessao";

    function session() {
        try {
            const saved = JSON.parse(localStorage.getItem(storageKey));
            if (!saved?.token) return null;
            if (new Date(saved.expiraEm) <= new Date()) {
                localStorage.removeItem(storageKey);
                return null;
            }
            return saved;
        } catch {
            return null;
        }
    }

    function save(response) {
        localStorage.setItem(storageKey, JSON.stringify({
            token: response.token, expiraEm: response.expiraEm, usuario: response.usuario
        }));
    }

    function user() {
        return session()?.usuario ?? null;
    }

    function headers(extra = {}) {
        const current = session();
        return current ? { ...extra, Authorization: "Bearer " + current.token } : extra;
    }

    function loginUrl() {
        return "/login.html?voltar=" + encodeURIComponent(location.pathname + location.hash);
    }

    function goToLogin() {
        location.href = loginUrl();
    }

    function logout(destination = "/") {
        localStorage.removeItem(storageKey);
        location.href = destination;
    }

    // Token rejeitado pelo servidor (expirado ou usuário removido): encerra a sessão local.
    function handleUnauthorized(response) {
        if (response.status === 401) localStorage.removeItem(storageKey);
    }

    return {
        session, save, user, headers, loginUrl, goToLogin, logout, handleUnauthorized,
        isAdmin: () => user()?.papel === "ADMIN"
    };
})();
