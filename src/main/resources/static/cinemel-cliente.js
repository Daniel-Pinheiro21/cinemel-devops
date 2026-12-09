const byId = id => document.getElementById(id);
const movieSelect = byId("movie");
const sessionSelect = byId("session");
const confirmation = byId("confirmation");
const receiptDialog = byId("receipt-dialog");
const profileEditor = byId("profile-editor");
const profileForm = byId("profile-form");
const review = byId("review");
const confirm = byId("confirm");
const cancel = byId("cancel");
const featuredTitle = "Os Seis Sem Futuro";
const movieDetails = new Map([
    [featuredTitle, {
        year: "2026",
        genre: "Comédia, tragédia e desemprego",
        tagline: "O futuro era promissor. Até eles se conhecerem.",
        rating: "IMDb: 6,7/10 — Avaliado pelos próprios protagonistas."
    }],
    ["Orelha: O Último Latido", {
        year: "2026",
        genre: "Ação, drama e suspense",
        tagline: "Alguns heróis usam capas. Outros têm orelhas.",
        rating: "⭐ 9,8/10",
        posterLine: "O silêncio nunca foi uma opção."
    }],
    ["Orelha 2: O Cão Biônico", {
        year: "2026",
        genre: "Ação, ficção científica e suspense",
        tagline: "Antes, ele era o melhor amigo do homem. Agora, é o pior inimigo da humanidade.",
        rating: "IMDb: ⭐ 9,7/10 (fictício)"
    }]
]);
const profileKey = "cinemel-perfil";
const defaultProfile = { nome: "Josel", sobrenome: "Gabel", cinema: "CineMel", novidades: "nao" };
const dateFormat = new Intl.DateTimeFormat("pt-BR", {
    dateStyle: "short", timeStyle: "short", timeZone: "UTC"
});
const cinemaClock = new Intl.DateTimeFormat("sv-SE", {
    dateStyle: "short", timeStyle: "medium", timeZone: "America/Sao_Paulo"
});
const shortDate = new Intl.DateTimeFormat("pt-BR", {
    weekday: "short", day: "2-digit", month: "2-digit", timeZone: "UTC"
});
const showFormat = { DOIS_D: "2D", TRES_D: "3D", IMAX: "IMAX" };
const showAudio = { DUBLADO: "Dublado", LEGENDADO: "Legendado" };
let movies = [];
let sessions = [];
let catalogueLoaded = false;
let filter = "EM_CARTAZ";
let receiptFilter = "proximas";
let receiptVersion = 0;
let activeSeat;
let mapVersion = 0;
let submitting = false;

async function request(path, body) {
    const options = body ? {
        method: "POST", headers: CineMelAuth.headers({ "Content-Type": "application/json" }), body: JSON.stringify(body)
    } : { headers: CineMelAuth.headers() };
    const response = await fetch(path, options);
    if (response.ok) return response.json();
    CineMelAuth.handleUnauthorized(response);

    const problem = await response.json().catch(() => null);
    const error = new Error(problem?.detail || "Não foi possível concluir. Tente novamente.");
    error.status = response.status;
    throw error;
}

function dateForDisplay(value) {
    return dateFormat.format(new Date(value + "Z"));
}

function cinemaNow() {
    return cinemaClock.format(new Date()).replace(" ", "T");
}

function sessionInfo(session) {
    return [session.sala?.nome, showFormat[session.formato], showAudio[session.audio]]
        .filter(Boolean).join(" · ");
}

function seatName(seat) {
    return seat.fileira + seat.numero;
}

function showPage() {
    const requested = location.hash.slice(1);
    const filmId = /^filme\/(\d+)$/.exec(requested)?.[1];
    const pages = ["inicio", "filmes", "detalhes", "comprar", "perfil"];
    const active = filmId ? "detalhes" : pages.includes(requested) && requested !== "detalhes" ? requested : "inicio";
    for (const id of pages) byId(id).hidden = id !== active;
    const tab = active === "detalhes" ? "filmes" : active;
    for (const link of document.querySelectorAll("nav a")) {
        if (link.hash === "#" + tab) link.setAttribute("aria-current", "page");
        else link.removeAttribute("aria-current");
    }
    if (active === "detalhes") renderFilm(Number(filmId));
    if (active === "comprar") refreshSeats();
    if (active === "perfil") {
        renderProfile();
        renderReceipts();
    }
}

function setOptions(select, items, placeholder, getLabel, preferred) {
    select.replaceChildren(new Option(placeholder, ""));
    for (const item of items) select.append(new Option(getLabel(item), item.id));
    if (items.some(item => Number(preferred) === item.id)) select.value = preferred;
    else if (items.length === 1) select.value = items[0].id;
    select.disabled = !items.length;
}

function chooseMovie(id, sessionId) {
    if (id) movieSelect.value = id;
    loadSessionsForMovie(sessionId);
    location.hash = "comprar";
}

function allowedPoster(url) {
    if (!url) return null;
    try {
        const parsed = new URL(url, location.origin);
        return parsed.protocol === "http:" || parsed.protocol === "https:" ? parsed.href : null;
    } catch {
        return null;
    }
}

function renderCatalogue() {
    const status = byId("catalogue-status");
    const list = byId("catalogue");
    const visible = movies.filter(movie => movie.status === filter);
    list.replaceChildren();
    status.textContent = visible.length ? "" : "Nenhum filme nesta categoria.";

    for (const movie of visible) {
        const row = document.createElement("li");
        row.className = "movie-card";
        const link = document.createElement("a");
        link.href = "#filme/" + movie.id;
        const poster = posterFor(movie);
        if (poster) {
            const image = document.createElement("img");
            image.src = poster;
            image.alt = "";
            image.loading = "lazy";
            image.addEventListener("error", () => image.remove(), { once: true });
            link.append(image);
        }
        const caption = document.createElement("div");
        const title = document.createElement("span");
        const state = document.createElement("small");
        title.textContent = movie.titulo;
        state.textContent = movie.status === "EM_BREVE" ? "Em breve" : "Em cartaz";
        caption.append(title, state);
        link.append(caption);
        row.append(link);
        list.append(row);
    }
}

function posterFor(movie) {
    return movie.titulo === featuredTitle ? "/os-seis-sem-futuro.png" : allowedPoster(movie.posterUrl);
}

function formatDuration(minutes) {
    if (!minutes) return "";
    const hours = Math.floor(minutes / 60);
    const remainder = minutes % 60;
    return [hours && hours + "h", remainder && remainder + "min"].filter(Boolean).join(" ");
}

function renderFilm(id) {
    const movie = movies.find(item => item.id === id);
    const image = byId("film-image");
    const title = byId("film-title");
    const poster = movie && posterFor(movie);
    byId("film-poster").hidden = !poster;
    if (poster) image.src = poster;
    title.textContent = movie?.titulo || (catalogueLoaded ? "Filme indisponível" : "Carregando filme…");
    const details = movieDetails.get(movie?.titulo);
    const posterLine = byId("film-poster-line");
    posterLine.textContent = details?.posterLine || "";
    posterLine.hidden = !details?.posterLine;
    byId("film-meta").textContent = movie ? [
        movie.status === "EM_BREVE" ? "Em breve" : "Em cartaz",
        details?.year,
        details?.genre,
        formatDuration(movie.duracaoMinutos),
        movie.classificacao ? "Classificação " + movie.classificacao : null
    ].filter(Boolean).join(" · ") : "";
    byId("film-tagline").textContent = details?.tagline || "";
    byId("film-description").textContent = movie?.sinopse || "";
    byId("film-rating").textContent = details?.rating || "";
    const showtimes = sessions.filter(item => item.filme?.id === id);
    const days = [...new Set(showtimes.map(session => session.dataHora.slice(0, 10)))];
    const filters = byId("film-days");
    filters.replaceChildren();
    for (const day of days) {
        const button = document.createElement("button");
        button.type = "button";
        button.textContent = shortDate.format(new Date(day + "T00:00:00Z"));
        button.setAttribute("aria-pressed", String(day === days[0]));
        button.onclick = () => {
            for (const option of filters.children) {
                option.setAttribute("aria-pressed", String(option === button));
            }
            renderShowtimes("film-showtimes", "film-status",
                showtimes.filter(item => item.dataHora.startsWith(day)), false);
        };
        filters.append(button);
    }
    renderShowtimes("film-showtimes", "film-status",
        showtimes.filter(item => item.dataHora.startsWith(days[0])), false);
}

function renderShowtimes(listId, statusId, entries, showFilm) {
    const list = byId(listId);
    list.replaceChildren();
    byId(statusId).textContent = entries.length ? "" : "Nenhuma sessão cadastrada.";
    for (const session of entries) {
        const row = document.createElement("li");
        const button = document.createElement("button");
        const time = document.createElement("strong");
        const subtitle = document.createElement("span");
        time.textContent = dateForDisplay(session.dataHora);
        subtitle.textContent = (showFilm ? session.filme.titulo + " · " : "") + sessionInfo(session);
        button.type = "button";
        button.append(time, subtitle);
        button.onclick = () => chooseMovie(session.filme.id, session.id);
        row.append(button);
        list.append(row);
    }
}

function loadSessionsForMovie(preferredSession) {
    const id = Number(movieSelect.value);
    const options = sessions.filter(session => session.filme?.id === id);
    setOptions(sessionSelect, options, "Escolha uma sessão",
        session => dateForDisplay(session.dataHora) + " · " + session.sala?.nome,
        preferredSession || sessionSelect.value);
    refreshSeats();
}

function selectSeat(seat) {
    activeSeat = seat;
    for (const button of byId("seats").querySelectorAll("button")) {
        button.setAttribute("aria-pressed", String(Number(button.dataset.seatId) === seat.id));
    }
    review.disabled = false;
}

async function refreshSeats() {
    const version = ++mapVersion;
    const sessionId = sessionSelect.value;
    const showtime = sessions.find(item => item.id === Number(sessionId));
    const summary = byId("selected-session");
    summary.textContent = showtime ? sessionInfo(showtime) : "";
    summary.hidden = !showtime;
    const status = byId("booking-status");
    const seats = byId("seats");
    seats.replaceChildren();
    byId("screen").hidden = true;
    activeSeat = undefined;
    review.disabled = true;
    if (!sessionId) {
        status.textContent = movieSelect.value && sessionSelect.disabled
            ? "Este filme está sem sessões na programação."
            : "Escolha uma sessão para ver os lugares.";
        return;
    }
    status.textContent = "Buscando assentos…";
    try {
        const available = await request("/reservas/disponibilidade/" + sessionId);
        if (version !== mapVersion) return;
        if (!available.length) {
            status.textContent = "A sala ainda está sem assentos cadastrados.";
            return;
        }
        byId("screen").hidden = false;
        status.textContent = available.every(seat => seat.reservado)
            ? "Todos os lugares desta sessão estão reservados." : "Toque em um lugar livre para continuar.";
        const rows = new Map();
        for (const seat of available) {
            if (!rows.has(seat.fileira)) {
                const row = document.createElement("div");
                row.className = "seat-row";
                rows.set(seat.fileira, row);
                seats.append(row);
            }
            const button = document.createElement("button");
            button.type = "button";
            button.className = "seat";
            button.dataset.seatId = seat.id;
            button.textContent = seatName(seat);
            button.disabled = seat.reservado;
            button.setAttribute("aria-label", seatName(seat) + (seat.reservado ? " reservado" : ""));
            button.setAttribute("aria-pressed", "false");
            button.onclick = () => selectSeat(seat);
            rows.get(seat.fileira).append(button);
        }
    } catch {
        if (version === mapVersion) status.textContent = "Não foi possível carregar os lugares. Atualize a página.";
    }
}

function readProfile() {
    try {
        return { ...defaultProfile, ...JSON.parse(localStorage.getItem(profileKey) || "{}") };
    } catch {
        return defaultProfile;
    }
}

function renderProfile() {
    const user = CineMelAuth.user();
    const { nome, sobrenome } = readProfile();
    byId("profile-name").textContent = user?.nome || [nome, sobrenome].filter(Boolean).join(" ");
    byId("profile-email").textContent = user ? user.email : "Visitante: entre para reservar";
    byId("account-action-title").textContent = user ? "Sair" : "Entrar";
    byId("account-action-text").textContent = user ? "Encerrar a sessão neste navegador" : "Acesse sua conta para reservar";
    byId("management-link").hidden = !CineMelAuth.isAdmin();
}

function renderAccountLink() {
    const user = CineMelAuth.user();
    const link = byId("account-link");
    link.textContent = user ? "Olá, " + user.nome.split(" ")[0] : "Entrar";
    link.href = user ? "#perfil" : CineMelAuth.loginUrl();
}

byId("account-action").onclick = () => {
    if (CineMelAuth.user()) CineMelAuth.logout("/");
    else CineMelAuth.goToLogin();
};

byId("edit-profile").onclick = () => {
    const values = readProfile();
    for (const field of profileForm.querySelectorAll("[name]")) {
        field.value = values[field.name] ?? "";
    }
    byId("profile-feedback").textContent = "";
    byId("profile-error").textContent = "";
    profileEditor.showModal();
};
byId("cancel-profile").onclick = () => profileEditor.close();
profileForm.addEventListener("submit", event => {
    event.preventDefault();
    const values = Object.fromEntries([...new FormData(profileForm)]
        .map(([key, value]) => [key, value.trim()]));
    if (!values.nome || !values.sobrenome) {
        byId("profile-error").textContent = "Preencha o nome e o sobrenome.";
        return;
    }
    try {
        localStorage.setItem(profileKey, JSON.stringify(values));
    } catch {
        byId("profile-error").textContent = "O navegador não permitiu salvar os dados.";
        return;
    }
    renderProfile();
    profileEditor.close();
    byId("profile-feedback").textContent = "Dados salvos neste navegador.";
});

function receiptSummary(receipt) {
    return receipt.filme + " · " + dateForDisplay(receipt.dataHora)
        + " · " + receipt.sala + " · Assento " + receipt.assento;
}

async function renderReceipts() {
    const version = ++receiptVersion;
    const list = byId("receipts");
    const status = byId("receipts-status");
    const now = cinemaNow();
    const upcoming = receiptFilter === "proximas";
    list.replaceChildren();
    byId("copy-status").textContent = "";
    byId("profile-book").hidden = true;
    if (!CineMelAuth.user()) {
        status.textContent = "Entre na sua conta para ver suas reservas.";
        return;
    }
    status.textContent = "Carregando reservas…";

    // As reservas vêm do servidor (GET /reservas/minhas): valem em qualquer navegador em que o cliente entrar.
    let saved;
    try {
        const mine = await request("/reservas/minhas");
        if (version !== receiptVersion) return;
        saved = mine.filter(receipt => upcoming ? receipt.dataHora > now : receipt.dataHora <= now);
    } catch (error) {
        if (version !== receiptVersion) return;
        status.textContent = error.status === 401
            ? "Sua sessão expirou. Entre novamente para ver suas reservas."
            : "Não foi possível carregar as reservas. Atualize a página para tentar novamente.";
        renderProfile();
        renderAccountLink();
        return;
    }
    saved.sort((first, second) => upcoming ? first.dataHora.localeCompare(second.dataHora)
        : second.dataHora.localeCompare(first.dataHora));
    status.textContent = saved.length ? ""
        : upcoming ? "Você ainda não tem reservas para as próximas sessões." : "Nenhuma reserva no histórico.";
    byId("profile-book").hidden = !upcoming || saved.length > 0;
    for (const receipt of saved) {
        const row = document.createElement("li");
        row.className = "receipt-card";
        const title = document.createElement("h3");
        const info = document.createElement("p");
        const code = document.createElement("p");
        const copy = document.createElement("button");
        title.textContent = receipt.filme;
        info.textContent = dateForDisplay(receipt.dataHora) + " · " + receipt.sala + " · Assento " + receipt.assento;
        code.className = "code";
        code.textContent = receipt.codigo;
        copy.type = "button";
        copy.className = "secondary";
        copy.textContent = "Copiar código";
        copy.onclick = async () => {
            try {
                await navigator.clipboard.writeText(receipt.codigo);
                byId("copy-status").textContent = "Código da reserva copiado.";
            } catch {
                byId("copy-status").textContent = "Não foi possível copiar. Selecione o código no comprovante.";
            }
        };
        row.append(title, info, code, copy);
        list.append(row);
    }
}

const paymentMethod = byId("payment-method");

paymentMethod.onchange = () => {
    byId("payment-preview").hidden = !paymentMethod.value;
    byId("pix-preview").hidden = paymentMethod.value !== "PIX";
    byId("pix-copy-status").textContent = "";
    confirm.textContent = paymentMethod.value ? "Simular e confirmar reserva" : "Confirmar reserva";
};
byId("copy-pix").onclick = async () => {
    const status = byId("pix-copy-status");
    try {
        await navigator.clipboard.writeText(byId("pix-code").textContent);
        status.textContent = "Código de exemplo copiado.";
    } catch {
        status.textContent = "Selecione o código acima para copiar.";
    }
};

review.onclick = () => {
    // Reservar exige login: o visitante vai para a tela de login e volta para a compra depois.
    if (!CineMelAuth.user()) {
        location.href = "/login.html?voltar=" + encodeURIComponent("/#comprar");
        return;
    }
    paymentMethod.value = "";
    paymentMethod.onchange();
    if (!activeSeat) return;
    byId("confirmation-summary").textContent = movieSelect.selectedOptions[0].textContent
        + " · " + sessionSelect.selectedOptions[0].textContent + " · Assento " + seatName(activeSeat);
    byId("confirmation-error").textContent = "";
    confirm.disabled = false;
    confirmation.showModal();
};
cancel.onclick = () => {
    confirmation.close();
    refreshSeats();
};
confirmation.addEventListener("cancel", event => {
    if (submitting) event.preventDefault();
    else refreshSeats();
});
confirm.onclick = async () => {
    if (submitting || !activeSeat) return;
    submitting = true;
    confirm.disabled = true;
    cancel.disabled = true;
    paymentMethod.disabled = true;
    try {
        const receipt = await request("/reservas", {
            sessaoId: Number(sessionSelect.value), assentoId: activeSeat.id,
            metodoPagamento: paymentMethod.value || null
        });
        byId("receipt-summary").textContent = receiptSummary(receipt);
        const payment = byId("receipt-payment");
        payment.hidden = !receipt.metodoPagamento;
        payment.textContent = receipt.metodoPagamento
            ? paymentMethod.selectedOptions[0].textContent + " · Sem cobrança." : "";
        byId("receipt-code").textContent = receipt.codigo;
        confirmation.close();
        receiptDialog.showModal();
        refreshSeats();
    } catch (error) {
        if (error.status === 401) {
            byId("confirmation-error").textContent = "Sua sessão expirou. Entre novamente para concluir a reserva.";
            setTimeout(() => { location.href = "/login.html?voltar=" + encodeURIComponent("/#comprar"); }, 1500);
            return;
        }
        byId("confirmation-error").textContent = error.status === 409
            ? error.message + " Volte e escolha outro lugar." : error.message;
        if (error.status !== 409) confirm.disabled = false;
    } finally {
        submitting = false;
        cancel.disabled = false;
        paymentMethod.disabled = false;
    }
};
byId("open-profile").onclick = () => {
    receiptDialog.close();
    location.hash = "perfil";
};
byId("feature-book").onclick = () => chooseMovie();
byId("feature-details").onclick = () => { location.hash = "filmes"; };
movieSelect.onchange = () => loadSessionsForMovie();
sessionSelect.onchange = refreshSeats;
window.addEventListener("focus", () => {
    if (location.hash === "#perfil") renderReceipts();
});
window.addEventListener("hashchange", () => {
    showPage();
    window.scrollTo(0, 0);
});
for (const button of document.querySelectorAll("[data-filter]")) {
    button.onclick = () => {
        filter = button.dataset.filter;
        for (const option of document.querySelectorAll("[data-filter]")) {
            option.setAttribute("aria-pressed", String(option === button));
        }
        if (catalogueLoaded) renderCatalogue();
    };
}
for (const button of document.querySelectorAll("[data-receipts]")) {
    button.onclick = () => {
        receiptFilter = button.dataset.receipts;
        for (const option of document.querySelectorAll("[data-receipts]")) {
            option.setAttribute("aria-pressed", String(option === button));
        }
        renderReceipts();
    };
}

function setupFeaturedMovies() {
    const highlights = movies.filter(movie => movie.status === "EM_CARTAZ" && posterFor(movie));
    const preferredIndex = highlights.findIndex(movie => movie.titulo === featuredTitle);
    if (preferredIndex > 0) {
        highlights.unshift(...highlights.splice(preferredIndex, 1));
    }
    if (!highlights.length) return;

    let index = 0;
    const renderHighlight = () => {
        const movie = highlights[index];
        const details = movieDetails.get(movie.titulo);
        const image = byId("feature-image");
        image.src = posterFor(movie);
        image.alt = "Pôster do filme " + movie.titulo;
        const year = details?.year || movie.dataEstreia?.slice(0, 4);
        byId("feature-year").textContent = year ? "Em cartaz · " + year : "Em cartaz";
        byId("feature-title").textContent = movie.titulo;
        byId("feature-tagline").textContent = details?.tagline || "";
        byId("feature-book").onclick = () => chooseMovie(movie.id);
        byId("feature-details").onclick = () => { location.hash = "filme/" + movie.id; };
    };
    const advance = direction => {
        index = (index + direction + highlights.length) % highlights.length;
        renderHighlight();
    };
    byId("feature-prev").onclick = () => advance(-1);
    byId("feature-next").onclick = () => advance(1);
    byId("feature-nav").hidden = highlights.length < 2;
    renderHighlight();
}

async function loadCatalogue() {
    try {
        [movies, sessions] = await Promise.all([request("/filmes"), request("/sessoes")]);
        catalogueLoaded = true;
        sessions = sessions.filter(session => session.dataHora > cinemaNow());
        sessions.sort((first, second) => first.dataHora.localeCompare(second.dataHora));
        const featured = movies.find(movie => movie.titulo === featuredTitle);
        setupFeaturedMovies();
        setOptions(movieSelect, movies, "Escolha um filme", movie => movie.titulo, featured?.id);
        renderCatalogue();
        renderShowtimes("home-showtimes", "home-status", sessions.slice(0, 4), true);
        loadSessionsForMovie();
        showPage();
    } catch {
        byId("catalogue-status").textContent = "Não foi possível carregar a programação. Atualize a página.";
        byId("home-status").textContent = "Não foi possível carregar os horários.";
    }
}
renderAccountLink();
setOptions(movieSelect, [], "Carregando filmes…", () => "");
setOptions(sessionSelect, [], "Escolha um filme primeiro", () => "");
showPage();
loadCatalogue();
