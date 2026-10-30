/*
 * Dados pessoais e empréstimos do perfil autenticado.
 * Carrega conta, empréstimos e pedidos de renovação; cruza essas coleções para
 * habilitar ações e preencher o modal de detalhes com o estado mais recente.
 */
import {
  formatarData,
} from "../compartilhado/utilitarios/datas.js";
import { lerRespostaHttp } from "../compartilhado/api/http.js";
import { obterUrlCapa } from "../compartilhado/utilitarios/recursos.js";
import { requisicaoComCsrf } from "../compartilhado/api/csrf.js";
import { notificar } from "../compartilhado/componentes/toast.js";

document.addEventListener("DOMContentLoaded", () => {
  const $ = (s) => document.querySelector(s);
  const set = (s, v) => {
    const el = $(s);
    if (el) el.textContent = v ?? "—";
  };
  let renovacoes = [];
  let emprestimoModal = null;
  let ultimoElementoFocado = null;
  let usuarioConfirmado = null;
  let editandoPerfil = false;
  let salvandoPerfil = false;

  const profileDataCard = $("#personalDataCard");
  const profileDataForm = $("#profileDataForm");
  const profileDataFields = $("#profileDataFields");
  const profileEditButton = $("#profileEditButton");
  const profileCancelButton = $("#profileCancelButton");
  const profileSaveButton = $("#profileSaveButton");
  const profileDataActions = $("#profileDataActions");
  const profileDataMode = $("#profileDataMode");
  const profileDataStatus = $("#profileDataStatus");
  const profileNameInput = $("#profileNameInput");
  const profileEmailInput = $("#profileEmailInput");
  const profilePhoneInput = $("#profilePhoneInput");
  const profileEmailHint = $("#profileEmailHint");
  const profileCreatedAt = $("#profileCreatedAt");
  const profileUpdatedAt = $("#profileUpdatedAt");

  const nationalPhoneDigits = (value) => {
    const numbers = String(value || "").replace(/\D/g, "");
    return numbers.length >= 12 && numbers.startsWith("55")
      ? numbers.slice(2, 13)
      : numbers.slice(0, 11);
  };

  const formatPhone = (value) => {
    const n = nationalPhoneDigits(value);
    if (n.length === 11)
      return `(${n.slice(0, 2)}) ${n.slice(2, 7)}-${n.slice(7)}`;
    if (n.length === 10)
      return `(${n.slice(0, 2)}) ${n.slice(2, 6)}-${n.slice(6)}`;
    return value || "Não informado";
  };

  const formatPhoneInput = (value) => {
    const numbers = nationalPhoneDigits(value);
    if (numbers.length <= 2) return numbers;
    const ddd = numbers.slice(0, 2);
    const local = numbers.slice(2);
    if (local.length <= 4) return `(${ddd}) ${local}`;
    const split = local.length > 8 ? 5 : 4;
    return `(${ddd}) ${local.slice(0, split)}-${local.slice(split)}`;
  };

  function setProfileStatus(message = "", error = false) {
    if (!profileDataStatus) return;
    profileDataStatus.textContent = message;
    profileDataStatus.classList.toggle("has-error", error);
  }

  function fillProfileForm(user) {
    if (!user) return;
    if (profileNameInput) profileNameInput.value = user.nomeUsuario || "";
    if (profileEmailInput) profileEmailInput.value = user.email || "";
    if (profilePhoneInput) {
      profilePhoneInput.value = formatPhoneInput(user.telefone);
      profilePhoneInput.setCustomValidity("");
    }
    if (profileEmailHint) {
      profileEmailHint.textContent = user.googleVinculado
        ? "Sua conta está vinculada ao Google. Alterar o e-mail não remove esse vínculo."
        : "Usado para acessar sua conta e receber comunicações.";
    }
  }

  function setProfileEditMode(editing) {
    editandoPerfil = Boolean(editing);
    profileDataCard?.classList.toggle("is-editing", editandoPerfil);
    profileDataCard?.classList.toggle("is-locked", !editandoPerfil);
    if (profileDataFields) profileDataFields.disabled = !editandoPerfil;
    if (profileDataActions) profileDataActions.hidden = !editandoPerfil;
    if (profileEditButton) profileEditButton.hidden = editandoPerfil;
    if (profileDataMode) {
      profileDataMode.innerHTML = editandoPerfil
        ? '<i aria-hidden="true" class="fa-solid fa-lock-open"></i> Em edição'
        : '<i aria-hidden="true" class="fa-solid fa-lock"></i> Somente leitura';
    }
  }

  function setProfileSaving(saving) {
    salvandoPerfil = Boolean(saving);
    if (profileDataFields) {
      profileDataFields.disabled = salvandoPerfil || !editandoPerfil;
    }
    if (profileEditButton) {
      profileEditButton.disabled = salvandoPerfil || !usuarioConfirmado;
    }
    if (profileCancelButton) profileCancelButton.disabled = salvandoPerfil;
    if (profileSaveButton) {
      profileSaveButton.disabled = salvandoPerfil;
      profileSaveButton.innerHTML = salvandoPerfil
        ? '<i aria-hidden="true" class="fa-solid fa-spinner fa-spin"></i> Salvando...'
        : '<i aria-hidden="true" class="fa-solid fa-check"></i> Salvar alterações';
    }
  }

  function renderUser(user) {
    set("#profileName", user.nomeUsuario);
    document.querySelectorAll("[data-profile-name]").forEach((element) => {
      element.textContent = user.nomeUsuario || "Usuário";
    });
    set("#profileRole", (user.perfil || "LEITOR").replaceAll("_", " "));
    set("#profileEmail", user.email);
    set("#profilePhone", formatPhone(user.telefone));
    set(
      "#profileSince",
      user.criadoEm
        ? `Membro desde ${formatarData(user.criadoEm)}`
        : "Data de cadastro indisponível",
    );
    set(
      "#profileMemberId",
      user.id != null ? `#${String(user.id).padStart(6, "0")}` : "—",
    );
    if (profileCreatedAt) {
      profileCreatedAt.textContent = formatarData(user.criadoEm);
    }
    if (profileUpdatedAt) {
      profileUpdatedAt.textContent = formatarData(
        user.atualizadoEm || user.criadoEm,
      );
    }
    fillProfileForm(user);
    document.dispatchEvent(
      new CustomEvent("perfil:usuario-carregado", { detail: user }),
    );
  }

  function toast(tipo, mensagem, titulo) {
    notificar(tipo, mensagem, titulo ? { title: titulo } : {});
  }

  function exibirRetornoDoGoogle() {
    const parametros = new URLSearchParams(window.location.search);

    if (parametros.get("googleVinculado") === "true") {
      toast(
        "success",
        "Conta do Google vinculada com sucesso.",
        "Login com Google",
      );
      parametros.delete("googleVinculado");
    } else if (parametros.get("oauth2Erro") === "vinculo") {
      toast(
        "error",
        "Não foi possível vincular a conta. Confirme se o Google usa o mesmo e-mail do seu perfil.",
        "Login com Google",
      );
      parametros.delete("oauth2Erro");
    } else {
      return;
    }

    const consulta = parametros.toString();
    const urlLimpa = `${window.location.pathname}${consulta ? `?${consulta}` : ""}${window.location.hash}`;
    history.replaceState(null, "", urlLimpa);
  }

  async function obterJson(url) {
    return lerRespostaHttp(
      await fetch(url, {
        credentials: "same-origin",
        headers: { Accept: "application/json" },
      }),
      { redirecionarParaLogin: true },
    );
  }

  async function carregarUsuario() {
    // Dados pessoais vêm de um endpoint autenticado e nunca dos atributos HTML.
    try {
      const u = await obterJson("/api/usuarios/me");
      usuarioConfirmado = { ...u };
      renderUser(usuarioConfirmado);
      setProfileEditMode(false);
      setProfileSaving(false);
    } catch (err) {
      console.error("Perfil: dados pessoais", err);
      set("#profileName", "Não foi possível carregar seu perfil");
      if (profileEditButton) profileEditButton.disabled = true;
      setProfileStatus("Não foi possível carregar os dados do formulário.", true);
      toast("error", "Erro ao carregar seus dados pessoais.", "Perfil");
    }
  }

  function validateProfileForm() {
    if (!profileDataForm || !editandoPerfil || salvandoPerfil) return null;

    const nomeUsuario = profileNameInput?.value.trim() || "";
    const email = profileEmailInput?.value.trim() || "";
    const telefone = profilePhoneInput?.value.trim() || "";
    const phoneDigits = telefone.replace(/\D/g, "");

    if (profilePhoneInput) {
      profilePhoneInput.setCustomValidity(
        phoneDigits.length === 0 || phoneDigits.length === 10 || phoneDigits.length === 11
          ? ""
          : "Informe um telefone válido com DDD.",
      );
    }

    if (!profileDataForm.checkValidity()) {
      profileDataForm.reportValidity();
      return null;
    }

    return {
      nomeUsuario,
      email,
      telefone: telefone || null,
    };
  }

  async function updateProfile(event) {
    event.preventDefault();
    const payload = validateProfileForm();
    if (!payload) return;

    const controller = new AbortController();
    const timeout = window.setTimeout(() => controller.abort(), 15000);
    setProfileSaving(true);
    setProfileStatus("Salvando alterações...");

    try {
      const response = await requisicaoComCsrf("/api/usuarios/me", {
        method: "PUT",
        credentials: "same-origin",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
        signal: controller.signal,
      });
      const updated = await lerRespostaHttp(response, {
        redirecionarParaLogin: true,
      });
      usuarioConfirmado = { ...updated };
      setProfileEditMode(false);
      renderUser(usuarioConfirmado);
      setProfileStatus("Alterações salvas com sucesso.");
      toast("success", "Seus dados foram atualizados.", "Dados pessoais");
    } catch (error) {
      const errorMessage = error?.message || "Não foi possível concluir a atualização.";
      const message = error?.name === "AbortError"
        ? "O serviço demorou para responder. Os últimos dados salvos foram restaurados."
        : `${errorMessage} Os últimos dados salvos foram restaurados.`;
      fillProfileForm(usuarioConfirmado);
      setProfileEditMode(false);
      setProfileStatus(message, true);
      toast("error", message, "Não foi possível salvar");
    } finally {
      window.clearTimeout(timeout);
      setProfileSaving(false);
    }
  }

  function startProfileEditing() {
    if (!usuarioConfirmado || salvandoPerfil) return;
    fillProfileForm(usuarioConfirmado);
    setProfileStatus();
    setProfileEditMode(true);
    profileNameInput?.focus();
  }

  function cancelProfileEditing() {
    if (salvandoPerfil) return;
    fillProfileForm(usuarioConfirmado);
    setProfileStatus();
    setProfileEditMode(false);
  }

  const make = (tag, cls, value) => {
    const el = document.createElement(tag);
    if (cls) el.className = cls;
    if (value != null) el.textContent = String(value);
    return el;
  };
  const active = (l) => l.status === "ATIVO";
  const pendenteDo = (id) =>
    renovacoes.find((r) => r.emprestimoId === id && r.status === "PENDENTE");
  const ultimaDo = (id) => renovacoes.find((r) => r.emprestimoId === id);

  function configurarBotaoRenovar(botao, emprestimo) {
    // O botão combina o estado do empréstimo com o último pedido conhecido para
    // impedir uma nova solicitação enquanto já houver análise pendente.
    if (!botao) return;
    const pendente = pendenteDo(emprestimo.id);
    const atrasado = Number(emprestimo.diasRestantes) < 0;
    botao.dataset.emprestimoId = String(emprestimo.id);
    botao.classList.toggle("is-pending", Boolean(pendente));
    if (pendente) {
      botao.disabled = true;
      botao.title = "Existe uma solicitação aguardando análise da biblioteca.";
      botao.innerHTML =
        '<i class="fa-regular fa-clock"></i> Renovação pendente';
    } else if (atrasado) {
      botao.disabled = true;
      botao.title = "Empréstimos em atraso exigem atendimento da biblioteca.";
      botao.innerHTML = '<i class="fa-solid fa-rotate"></i> Renovar empréstimo';
    } else {
      botao.disabled = false;
      botao.title = "Enviar solicitação de renovação para a biblioteca";
      botao.innerHTML =
        '<i class="fa-solid fa-rotate"></i> Solicitar renovação';
    }
  }

  async function solicitarRenovacao(emprestimo, botao) {
    // O estado temporário evita duplo clique; a resposta confirmada é incorporada
    // à coleção local para atualizar o card sem esperar outro carregamento.
    if (!emprestimo || botao?.disabled) return;
    const textoOriginal = botao.innerHTML;
    botao.disabled = true;
    botao.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Enviando...';
    try {
      const response = await requisicaoComCsrf(
        `/api/renovacoes/emprestimos/${emprestimo.id}`,
        {
          method: "POST",
          credentials: "same-origin",
          headers: { Accept: "application/json" },
        },
      );
      const pedido = await lerRespostaHttp(response, {
        mensagemAcessoNegado: "Seu acesso à biblioteca está suspenso ou não permite renovações. Solicite a reativação à equipe.",
        redirecionarParaLogin: true,
      });
      renovacoes.unshift(pedido);
      toast(
        "success",
        "Sua solicitação foi enviada para análise da biblioteca.",
        "Renovação solicitada",
      );
      await carregarEmprestimos();
    } catch (err) {
      console.error("Solicitação de renovação", err);
      botao.disabled = false;
      botao.innerHTML = textoOriginal;
      toast("error", err.message, "Não foi possível solicitar a renovação");
    }
  }

  function fecharDetalhesEmprestimo() {
    const modal = $("#loanModal");

    if (!modal || modal.hidden) return;

    modal.classList.remove("is-open");
    modal.setAttribute("aria-hidden", "true");
    document.body.classList.remove("modal-open");

    window.setTimeout(() => {
      modal.hidden = true;
      emprestimoModal = null;
      ultimoElementoFocado?.focus?.();
      ultimoElementoFocado = null;
    }, 180);
  }

  function exibirDetalhes(emprestimo, botao) {
    // O modal recebe o empréstimo selecionado e guarda o disparador para devolver
    // o foco quando for fechado.
    emprestimoModal = emprestimo;
    ultimoElementoFocado = botao || document.activeElement;
    const modal = $("#loanModal");
    if (!modal) return;
    const fields = {
      "#modalCategory": emprestimo.categoria,
      "#modalBookTitle": emprestimo.titulo,
      "#modalAuthor": emprestimo.autor,
      "#modalYear": emprestimo.ano,
      "#modalEdition": emprestimo.edicao,
      "#modalIsbn": emprestimo.isbn,
      "#modalPages": emprestimo.paginas,
      "#modalLanguage": emprestimo.idioma,
      "#modalSummary": emprestimo.descricao,
      "#modalLoanDate": formatarData(emprestimo.dataEmprestimo),
      "#modalReturnDate": formatarData(emprestimo.dataDevolucaoPrevista),
      "#modalRemaining":
        emprestimo.status === "DEVOLVIDO"
          ? "Devolvido"
          : emprestimo.diasRestantes < 0
            ? `${Math.abs(emprestimo.diasRestantes)} dia(s) em atraso`
            : `${emprestimo.diasRestantes} dia(s) restantes`,
    };
    Object.entries(fields).forEach(([selector, value]) =>
      set(selector, value || "—"),
    );
    const cover = $("#modalCover");
    if (cover) {
      cover.src = obterUrlCapa(emprestimo.capa);
      cover.onerror = () => {
        cover.onerror = null;
        cover.src = "/img/vazio.gif";
      };
    }

    const status = $("#modalRenewalStatus");
    const ultimo = ultimaDo(emprestimo.id);
    if (status) {
      status.hidden = !ultimo;
      status.className = `modal-renewal-status${ultimo?.status === "PENDENTE" ? " is-pending" : ""}`;
      if (ultimo?.status === "PENDENTE")
        status.textContent = `Renovação solicitada em análise. Prazo atual: ${formatarData(emprestimo.dataDevolucaoPrevista)}.`;
      else if (ultimo?.status === "APROVADA")
        status.textContent = `Última renovação aprovada. Nova devolução: ${formatarData(ultimo.novaDataDevolucao || emprestimo.dataDevolucaoPrevista)}.`;
      else if (ultimo?.status === "REJEITADA")
        status.textContent = `Última solicitação de renovação foi rejeitada${ultimo.observacao ? `: ${ultimo.observacao}` : "."}`;
    }

    const renew = modal.querySelector(".modal-renew");
    configurarBotaoRenovar(renew, emprestimo);
    if (renew) renew.onclick = () => solicitarRenovacao(emprestimo, renew);
    const cancel = modal.querySelector(".modal-cancel-loan");
    if (cancel) {
      cancel.disabled = true;
      cancel.title = "Cancelamento indisponível nesta etapa";
    }
    modal.hidden = false;
    modal.classList.add("is-open");
    modal.setAttribute("aria-hidden", "false");
    document.body.classList.add("modal-open");
    modal.querySelector(".loan-modal")?.focus();
  }

  function renderizarEmprestimos(emprestimosRecebidos) {
    // Cards são construídos com APIs do DOM para que texto vindo do servidor não
    // seja interpretado como HTML.
    const list = $("#profileLoansList"),
      empty = $("#profileLoansEmpty");
    if (!list || !empty) return;
    list.replaceChildren();
    const ongoing = emprestimosRecebidos.filter(active);
    empty.hidden = ongoing.length > 0;
    const title = $("#profileLoansEmptyTitle");
    if (title) title.textContent = "Nenhum empréstimo ativo";
    const msg = empty.querySelector("p");
    if (msg) msg.textContent = "Você não possui obras emprestadas no momento.";

    ongoing.forEach((l) => {
      const card = make("article", "loan-card");
      const img = make("img", "book-cover");
      img.src = obterUrlCapa(l.capa);
      img.alt = `Capa de ${l.titulo || "obra"}`;
      img.onerror = () => {
        img.onerror = null;
        img.src = "/img/vazio.gif";
      };
      const info = make("div", "book-info");
      info.append(
        make("h3", "", l.titulo || "Obra sem título"),
        make("p", "author", l.autor || "Autor não informado"),
        make("span", "category", l.categoria || "Obra"),
      );
      const ultimo = ultimaDo(l.id);
      if (ultimo) {
        const nota = make("p", "loan-renewal-note");
        nota.textContent =
          ultimo.status === "PENDENTE"
            ? "Renovação aguardando análise"
            : ultimo.status === "APROVADA"
              ? "Última renovação aprovada"
              : "Última renovação rejeitada";
        info.append(nota);
      }
      const due = make("div", "return-block");
      due.append(
        make(
          "div",
          "return-date",
          `Devolução prevista: ${formatarData(l.dataDevolucaoPrevista)}`,
        ),
        make(
          "div",
          l.diasRestantes < 0 ? "remaining danger" : "remaining success",
          l.diasRestantes < 0
            ? `${Math.abs(l.diasRestantes)} dia(s) em atraso`
            : `${l.diasRestantes} dia(s) restantes`,
        ),
      );
      const actions = make("div", "loan-actions");
      const details = make("button", "details-button", "Ver detalhes");
      details.type = "button";
      details.addEventListener("click", () => exibirDetalhes(l, details));
      const renew = make("button", "quick-renew-button");
      renew.type = "button";
      configurarBotaoRenovar(renew, l);
      renew.addEventListener("click", () => solicitarRenovacao(l, renew));
      actions.append(
        make(
          "span",
          l.diasRestantes < 0
            ? "status status-warning"
            : "status status-success",
          l.diasRestantes < 0 ? "Atrasado" : "Em dia",
        ),
        details,
        renew,
      );
      card.append(img, info, due, actions);
      list.append(card);
    });

    const summary = $(".summary-item.green strong");
    if (summary) summary.textContent = String(ongoing.length);
    const overdue = $(".summary-item.red strong");
    if (overdue)
      overdue.textContent = String(
        ongoing.filter((l) => l.diasRestantes < 0).length,
      );
    const usage = $(".usage-box");
    if (usage) usage.hidden = true;
  }

  async function carregarRenovacoes() {
    // Pedidos são carregados antes dos empréstimos para configurar ações corretas.
    try {
      const dados = await obterJson("/api/renovacoes/me");
      renovacoes = Array.isArray(dados) ? dados : [];
    } catch (err) {
      console.error("Perfil: renovações", err);
      renovacoes = [];
    }
  }

  async function carregarEmprestimos() {
    // O carregamento principal só renderiza depois de conhecer as renovações.
    try {
      const emprestimosRecebidos = await obterJson("/api/emprestimos/me");
      if (!Array.isArray(emprestimosRecebidos))
        throw new Error("Formato de resposta inesperado");
      renderizarEmprestimos(emprestimosRecebidos);
      if (emprestimoModal) {
        const atualizado = emprestimosRecebidos.find(
          (emprestimo) => emprestimo.id === emprestimoModal.id,
        );
        if (atualizado) emprestimoModal = atualizado;
      }
    } catch (err) {
      console.error("Perfil: empréstimos", err);
      const empty = $("#profileLoansEmpty");
      if (empty) {
        empty.hidden = false;
        const title = $("#profileLoansEmptyTitle");
        if (title) title.textContent = "Falha ao carregar empréstimos";
        const p = empty.querySelector("p");
        if (p)
          p.textContent =
            "Não foi possível carregar os empréstimos. Atualize a página para tentar novamente.";
      }
    }
  }

  profileEditButton?.addEventListener("click", startProfileEditing);
  profileCancelButton?.addEventListener("click", cancelProfileEditing);
  profileDataForm?.addEventListener("submit", updateProfile);
  profilePhoneInput?.addEventListener("input", () => {
    profilePhoneInput.value = formatPhoneInput(profilePhoneInput.value);
    profilePhoneInput.setCustomValidity("");
  });
  const modalEmprestimo = $("#loanModal");
  modalEmprestimo
    ?.querySelectorAll(".modal-close, .modal-secondary-close")
    .forEach((botao) =>
      botao.addEventListener("click", fecharDetalhesEmprestimo),
    );
  modalEmprestimo?.addEventListener("click", (evento) => {
    if (evento.target === modalEmprestimo) fecharDetalhesEmprestimo();
  });
  document.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape") fecharDetalhesEmprestimo();
  });
  document.addEventListener("profile:tabchange", (event) => {
    if (event.detail?.tab !== "dados-pessoais" && editandoPerfil) {
      cancelProfileEditing();
    }
  });

  const reservations = $(".summary-item.blue strong");
  if (reservations) reservations.textContent = "—";
  const usage = $(".usage-box");
  if (usage) usage.hidden = true;

  exibirRetornoDoGoogle();

  (async () => {
    await Promise.all([carregarUsuario(), carregarRenovacoes()]);
    await carregarEmprestimos();
  })();
});
