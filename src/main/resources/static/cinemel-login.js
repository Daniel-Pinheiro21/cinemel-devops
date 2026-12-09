const tabs = { entrar: document.getElementById("tab-entrar"), criar: document.getElementById("tab-criar") };
const forms = { entrar: document.getElementById("form-entrar"), criar: document.getElementById("form-criar") };

// Destino depois do login: a página que pediu o login (somente caminhos internos) ou o padrão do papel.
function destination(user) {
    const requested = new URLSearchParams(location.search).get("voltar");
    const internal = requested && requested.startsWith("/") && !requested.startsWith("//");
    if (internal && !requested.startsWith("/login.html")) {
        return requested.startsWith("/gestao.html") && user.papel !== "ADMIN" ? "/" : requested;
    }
    return user.papel === "ADMIN" ? "/gestao.html#filmes" : "/";
}

function showTab(name) {
    for (const key of Object.keys(tabs)) {
        tabs[key].setAttribute("aria-selected", String(key === name));
        forms[key].hidden = key !== name;
    }
    forms[name].querySelector("input")?.focus();
}

function showError(form, message) {
    const error = form.querySelector(".error");
    error.textContent = message;
    error.hidden = !message;
}

function problemMessage(problem, status) {
    if (problem?.campos) return Object.values(problem.campos).join(" ");
    if (problem?.detail) return problem.detail;
    return status ? "Não foi possível concluir (HTTP " + status + ")." : "Não foi possível conectar à API.";
}

async function submit(form, path) {
    showError(form, "");
    if (!form.reportValidity()) return;
    const button = form.querySelector("button[type=submit]");
    button.disabled = true;
    try {
        const body = Object.fromEntries([...new FormData(form)].map(([key, value]) => [key, value.trim()]));
        const response = await fetch(path, {
            method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body)
        });
        const data = await response.json().catch(() => null);
        if (!response.ok) {
            showError(form, problemMessage(data, response.status));
            return;
        }
        CineMelAuth.save(data);
        location.replace(destination(data.usuario));
    } catch {
        showError(form, problemMessage(null));
    } finally {
        button.disabled = false;
    }
}

tabs.entrar.addEventListener("click", () => showTab("entrar"));
tabs.criar.addEventListener("click", () => showTab("criar"));
forms.entrar.addEventListener("submit", event => {
    event.preventDefault();
    submit(forms.entrar, "/auth/login");
});
forms.criar.addEventListener("submit", event => {
    event.preventDefault();
    submit(forms.criar, "/auth/registrar");
});

const current = CineMelAuth.user();
if (current) location.replace(destination(current));
else if (location.hash === "#criar") showTab("criar");
else showTab("entrar");
