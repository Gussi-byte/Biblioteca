/*
 * Utilitários compartilhados pela interface da Biblioteca.
 *
 * Este é o único ponto para regras genéricas de apresentação e leitura de
 * respostas HTTP. Regras específicas de uma tela devem permanecer no arquivo
 * da própria funcionalidade.
 */
(function iniciarUtilitariosBiblioteca(global) {
  "use strict";

  function escaparHtml(valor) {
    return String(valor ?? "")
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&#039;");
  }

  function normalizarTexto(valor) {
    return String(valor ?? "")
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .toLowerCase()
      .trim();
  }

  function obterIniciais(nome, alternativa = "?") {
    return (
      String(nome ?? alternativa)
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map((parte) => parte.charAt(0).toUpperCase())
        .join("") || alternativa
    );
  }

  function obterUrlCapa(nomeArquivo, alternativa = "/img/vazio.gif") {
    const nome = String(nomeArquivo ?? "").trim();

    if (!nome) return alternativa;
    if (nome.startsWith("/")) return nome;

    return `/uploads/${encodeURIComponent(nome)}`;
  }

  function formatarDataParaInput(data) {
    const ano = data.getFullYear();
    const mes = String(data.getMonth() + 1).padStart(2, "0");
    const dia = String(data.getDate()).padStart(2, "0");

    return `${ano}-${mes}-${dia}`;
  }

  function formatarData(valor, alternativa = "—") {
    if (!valor) return alternativa;

    const somenteData = /^\d{4}-\d{2}-\d{2}$/.test(String(valor));
    const data = new Date(somenteData ? `${valor}T12:00:00Z` : valor);

    if (Number.isNaN(data.getTime())) return alternativa;

    return new Intl.DateTimeFormat("pt-BR", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      ...(somenteData ? { timeZone: "UTC" } : {}),
    }).format(data);
  }

  function formatarDataHora(valor, alternativa = "—") {
    if (!valor) return alternativa;

    const data = new Date(valor);

    if (Number.isNaN(data.getTime())) return alternativa;

    return new Intl.DateTimeFormat("pt-BR", {
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    }).format(data);
  }

  function extrairMensagemErro(corpo) {
    if (!corpo || typeof corpo !== "object") return corpo;

    return corpo.mensagem || corpo.message || corpo.error;
  }

  async function lerRespostaHttp(resposta, opcoes = {}) {
    const {
      mensagemPadrao = `Não foi possível concluir a operação. HTTP ${resposta.status}`,
      redirecionarParaLogin = false,
    } = opcoes;
    const tipoConteudo = resposta.headers.get("content-type") || "";
    const texto = resposta.status === 204 ? "" : await resposta.text();
    let corpo = texto;

    if (texto && tipoConteudo.includes("application/json")) {
      try {
        corpo = JSON.parse(texto);
      } catch {
        corpo = texto;
      }
    }

    const redirecionadoParaLogin = resposta.redirected
      && new URL(resposta.url, global.location.origin).pathname === "/login";

    if (
      redirecionarParaLogin
      && (resposta.status === 401 || redirecionadoParaLogin)
    ) {
      global.location.assign("/login");
      throw new Error("Sessão expirada.");
    }

    if (!resposta.ok) {
      throw new Error(extrairMensagemErro(corpo) || mensagemPadrao);
    }

    return corpo;
  }

  function notificar(tipo, mensagem, opcoes = {}) {
    const componente = global.toast;

    if (componente && typeof componente[tipo] === "function") {
      return componente[tipo](mensagem, opcoes);
    }

    console.warn(`[biblioteca:${tipo}] ${mensagem}`);
    return undefined;
  }

  global.Biblioteca = Object.freeze({
    escaparHtml,
    formatarData,
    formatarDataHora,
    formatarDataParaInput,
    lerRespostaHttp,
    normalizarTexto,
    notificar,
    obterIniciais,
    obterUrlCapa,
  });
})(window);
