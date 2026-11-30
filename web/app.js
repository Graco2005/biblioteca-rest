const STORAGE_API_KEY = "biblioteca.apiUrl";

function getDefaultApiUrl() {
    const saved = localStorage.getItem(STORAGE_API_KEY);
    if (saved) return saved;
    if (window.location.port === "8081" || window.location.hostname.endsWith(".onrender.com")) {
        return window.location.origin;
    }
    if (window.location.hostname.endsWith(".github.io")) {
        return "https://biblioteca-rest-ohhu.onrender.com";
    }
    return "http://127.0.0.1:8081";
}

function createLocalController(storageKey, fieldLabel) {
    function read() {
        try {
            return JSON.parse(localStorage.getItem(storageKey)) || [];
        } catch {
            return [];
        }
    }

    function write(items) {
        localStorage.setItem(storageKey, JSON.stringify(items));
    }

    function validate(text) {
        if (!text || !text.trim()) {
            throw new Error(`${fieldLabel} obrigatório.`);
        }
        return text.trim();
    }

    return {
        async listar() {
            return read();
        },
        async criar(texto) {
            const valor = validate(texto);
            const items = read();
            const nextId = items.reduce((max, item) => Math.max(max, item.id), 0) + 1;
            items.push({ id: nextId, texto: valor });
            write(items);
        },
        async atualizar(id, texto) {
            const valor = validate(texto);
            const items = read();
            const alvo = items.find((item) => item.id === id);
            if (!alvo) throw new Error("Registro não encontrado.");
            alvo.texto = valor;
            write(items);
        },
        async excluir(id) {
            const items = read().filter((item) => item.id !== id);
            write(items);
        },
    };
}

function getApiBaseUrl() {
    return document.getElementById("api-url").value.trim().replace(/\/+$/, "");
}

const livrosController = {
    async request(path, options = {}) {
        let response;
        try {
            response = await fetch(`${getApiBaseUrl()}/livros${path}`, {
                headers: {
                    Accept: "application/json",
                    ...(options.body ? { "Content-Type": "application/json" } : {}),
                },
                ...options,
            });
        } catch {
            throw new Error(
                "Falha na comunicação com o catálogo. Confira o serviço e clique em Recarregar."
            );
        }

        if (!response.ok) {
            let mensagem = `Erro HTTP ${response.status}`;
            try {
                const erro = await response.json();
                if (erro && erro.erro) mensagem = erro.erro;
            } catch {
                // Ignora corpo não-JSON
            }
            throw new Error(mensagem);
        }

        if (response.status === 204) return null;
        return response.json();
    },

    async listar() {
        const dados = await this.request("");
        return dados.map((livro) => ({ id: livro.id, texto: livro.nome }));
    },

    async criar(nome) {
        await this.request("", {
            method: "POST",
            body: JSON.stringify({ nome }),
        });
    },

    async atualizar(id, nome) {
        await this.request(`/${id}`, {
            method: "PUT",
            body: JSON.stringify({ nome }),
        });
    },

    async excluir(id) {
        await this.request(`/${id}`, { method: "DELETE" });
    },
};

const tabsConfig = {
    livros: {
        placeholder: "Nome do livro...",
        coluna: "Nome",
        controller: livrosController,
    },
    usuarios: {
        placeholder: "Nome do usuário...",
        coluna: "Nome",
        controller: createLocalController("biblioteca.usuarios", "Nome"),
    },
    emprestimos: {
        placeholder: "Descrição do empréstimo...",
        coluna: "Descrição",
        controller: createLocalController("biblioteca.emprestimos", "Descrição"),
    },
};

let activeTab = "livros";
let busy = false;

const apiUrlInput = document.getElementById("api-url");
const btnSalvarApi = document.getElementById("btn-salvar-api");
const formNovo = document.getElementById("form-novo");
const inputNovo = document.getElementById("input-novo");
const btnNovo = document.getElementById("btn-novo");
const btnRecarregar = document.getElementById("btn-recarregar");
const colTexto = document.getElementById("col-texto");
const tabelaCorpo = document.getElementById("tabela-corpo");
const statusEl = document.getElementById("status");
const tabButtons = document.querySelectorAll(".tab");

function setStatus(mensagem, isError = false) {
    statusEl.textContent = mensagem;
    statusEl.classList.toggle("error", isError);
}

function setBusy(state) {
    busy = state;
    btnNovo.disabled = state;
    btnRecarregar.disabled = state;
    tabelaCorpo.querySelectorAll("button").forEach((btn) => {
        btn.disabled = state;
    });
}

function renderRows(registros) {
    tabelaCorpo.innerHTML = "";
    if (registros.length === 0) {
        const tr = document.createElement("tr");
        tr.className = "empty-row";
        tr.innerHTML = '<td colspan="3">Nenhum registro encontrado.</td>';
        tabelaCorpo.appendChild(tr);
        return;
    }

    for (const item of registros) {
        const tr = document.createElement("tr");

        const tdId = document.createElement("td");
        tdId.textContent = item.id;

        const tdTexto = document.createElement("td");
        tdTexto.textContent = item.texto;

        const tdAcoes = document.createElement("td");
        tdAcoes.className = "acoes";

        const btnEditar = document.createElement("button");
        btnEditar.type = "button";
        btnEditar.className = "btn btn-secondary btn-sm";
        btnEditar.textContent = "Editar";
        btnEditar.addEventListener("click", () => editarItem(item));

        const btnExcluir = document.createElement("button");
        btnExcluir.type = "button";
        btnExcluir.className = "btn btn-danger btn-sm";
        btnExcluir.textContent = "Excluir";
        btnExcluir.addEventListener("click", () => executar(() => currentController().excluir(item.id)));

        tdAcoes.append(btnEditar, btnExcluir);
        tr.append(tdId, tdTexto, tdAcoes);
        tabelaCorpo.appendChild(tr);
    }
}

function currentController() {
    return tabsConfig[activeTab].controller;
}

async function executar(acao = null) {
    if (busy) return;
    setBusy(true);
    setStatus("Carregando...");
    try {
        if (acao) await acao();
        const registros = await currentController().listar();
        renderRows(registros);
        setStatus(`Registros: ${registros.length}`);
    } catch (erro) {
        setStatus(erro.message || "Erro inesperado.", true);
    } finally {
        setBusy(false);
    }
}

function editarItem(item) {
    const novoValor = window.prompt("Novo valor:", item.texto);
    if (novoValor !== null) {
        executar(() => currentController().atualizar(item.id, novoValor));
    }
}

function selecionarAba(tab) {
    activeTab = tab;
    tabButtons.forEach((btn) => {
        const ativo = btn.dataset.tab === tab;
        btn.classList.toggle("active", ativo);
        btn.setAttribute("aria-selected", String(ativo));
    });
    inputNovo.placeholder = tabsConfig[tab].placeholder;
    inputNovo.value = "";
    colTexto.textContent = tabsConfig[tab].coluna;
    executar();
}

tabButtons.forEach((btn) => {
    btn.addEventListener("click", () => selecionarAba(btn.dataset.tab));
});

formNovo.addEventListener("submit", async (event) => {
    event.preventDefault();
    const valor = inputNovo.value;
    await executar(() => currentController().criar(valor));
    if (!statusEl.classList.contains("error")) {
        inputNovo.value = "";
    }
});

btnRecarregar.addEventListener("click", () => executar());

btnSalvarApi.addEventListener("click", () => {
    const url = getApiBaseUrl();
    if (url) {
        localStorage.setItem(STORAGE_API_KEY, url);
        if (activeTab === "livros") executar();
    }
});

apiUrlInput.value = getDefaultApiUrl();
selecionarAba("livros");

