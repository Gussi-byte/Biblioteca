import { atualizarUsuarioAtual, obterUsuarioAtual } from "../api/api-perfil.js";
import {
  criarDadosAtualizacaoPerfil,
  formatarTelefone,
  formatarTelefoneParaEntrada,
  telefoneTemQuantidadeValida,
} from "../regras/regras-dados-perfil.js";
import { notificar } from "../../compartilhado/componentes/toast.js";
import { formatarData } from "../../compartilhado/utilitarios/datas.js";

function criarEditorDadosPerfil({ documento = document, ambiente = globalThis } = {}) {
  const selecionar = (seletor) => documento.querySelector(seletor);
  const definirTexto = (seletor, valor) => {
    const elemento = selecionar(seletor);
    if (elemento) elemento.textContent = valor ?? "—";
  };

  let usuarioConfirmado = null;
  let editando = false;
  let salvando = false;

  const elementos = {
    cartao: selecionar("#personalDataCard"),
    formulario: selecionar("#profileDataForm"),
    campos: selecionar("#profileDataFields"),
    editar: selecionar("#profileEditButton"),
    cancelar: selecionar("#profileCancelButton"),
    salvar: selecionar("#profileSaveButton"),
    acoes: selecionar("#profileDataActions"),
    modo: selecionar("#profileDataMode"),
    status: selecionar("#profileDataStatus"),
    nome: selecionar("#profileNameInput"),
    email: selecionar("#profileEmailInput"),
    telefone: selecionar("#profilePhoneInput"),
    dicaEmail: selecionar("#profileEmailHint"),
    criadoEm: selecionar("#profileCreatedAt"),
    atualizadoEm: selecionar("#profileUpdatedAt"),
  };

  function notificarPerfil(tipo, mensagem, titulo) {
    notificar(tipo, mensagem, titulo ? { title: titulo } : {});
  }

  function definirStatus(mensagem = "", erro = false) {
    if (!elementos.status) return;
    elementos.status.textContent = mensagem;
    elementos.status.classList.toggle("has-error", erro);
  }

  function preencherFormulario(usuario) {
    if (!usuario) return;
    if (elementos.nome) elementos.nome.value = usuario.nomeUsuario || "";
    if (elementos.email) elementos.email.value = usuario.email || "";
    if (elementos.telefone) {
      elementos.telefone.value = formatarTelefoneParaEntrada(usuario.telefone);
      elementos.telefone.setCustomValidity("");
    }
    if (elementos.dicaEmail) {
      elementos.dicaEmail.textContent = usuario.googleVinculado
        ? "Sua conta está vinculada ao Google. Alterar o e-mail não remove esse vínculo."
        : "Usado para acessar sua conta e receber comunicações.";
    }
  }

  function definirModoEdicao(ativo) {
    editando = Boolean(ativo);
    elementos.cartao?.classList.toggle("is-editing", editando);
    elementos.cartao?.classList.toggle("is-locked", !editando);
    if (elementos.campos) elementos.campos.disabled = !editando;
    if (elementos.acoes) elementos.acoes.hidden = !editando;
    if (elementos.editar) elementos.editar.hidden = editando;
    if (elementos.modo) {
      elementos.modo.innerHTML = editando
        ? '<i aria-hidden="true" class="fa-solid fa-lock-open"></i> Em edição'
        : '<i aria-hidden="true" class="fa-solid fa-lock"></i> Somente leitura';
    }
  }

  function definirSalvamento(ativo) {
    salvando = Boolean(ativo);
    if (elementos.campos) elementos.campos.disabled = salvando || !editando;
    if (elementos.editar) {
      elementos.editar.disabled = salvando || !usuarioConfirmado;
    }
    if (elementos.cancelar) elementos.cancelar.disabled = salvando;
    if (elementos.salvar) {
      elementos.salvar.disabled = salvando;
      elementos.salvar.innerHTML = salvando
        ? '<i aria-hidden="true" class="fa-solid fa-spinner fa-spin"></i> Salvando...'
        : '<i aria-hidden="true" class="fa-solid fa-check"></i> Salvar alterações';
    }
  }

  function renderizarUsuario(usuario) {
    definirTexto("#profileName", usuario.nomeUsuario);
    documento.querySelectorAll("[data-profile-name]").forEach((elemento) => {
      elemento.textContent = usuario.nomeUsuario || "Usuário";
    });
    definirTexto("#profileRole", (usuario.perfil || "LEITOR").replaceAll("_", " "));
    definirTexto("#profileEmail", usuario.email);
    definirTexto("#profilePhone", formatarTelefone(usuario.telefone));
    definirTexto(
      "#profileSince",
      usuario.criadoEm
        ? `Membro desde ${formatarData(usuario.criadoEm)}`
        : "Data de cadastro indisponível",
    );
    definirTexto(
      "#profileMemberId",
      usuario.id != null ? `#${String(usuario.id).padStart(6, "0")}` : "—",
    );
    if (elementos.criadoEm) {
      elementos.criadoEm.textContent = formatarData(usuario.criadoEm);
    }
    if (elementos.atualizadoEm) {
      elementos.atualizadoEm.textContent = formatarData(
        usuario.atualizadoEm || usuario.criadoEm,
      );
    }
    preencherFormulario(usuario);
    documento.dispatchEvent(
      new CustomEvent("perfil:usuario-carregado", { detail: usuario }),
    );
  }

  function exibirRetornoDoGoogle() {
    const parametros = new URLSearchParams(ambiente.location.search);
    if (parametros.get("googleVinculado") === "true") {
      notificarPerfil(
        "success",
        "Conta do Google vinculada com sucesso.",
        "Login com Google",
      );
      parametros.delete("googleVinculado");
    } else if (parametros.get("oauth2Erro") === "vinculo") {
      notificarPerfil(
        "error",
        "Não foi possível vincular a conta. Confirme se o Google usa o mesmo e-mail do seu perfil.",
        "Login com Google",
      );
      parametros.delete("oauth2Erro");
    } else {
      return;
    }

    const consulta = parametros.toString();
    const urlLimpa = `${ambiente.location.pathname}${consulta ? `?${consulta}` : ""}${ambiente.location.hash}`;
    ambiente.history.replaceState(null, "", urlLimpa);
  }

  async function carregar() {
    try {
      usuarioConfirmado = { ...(await obterUsuarioAtual()) };
      renderizarUsuario(usuarioConfirmado);
      definirModoEdicao(false);
      definirSalvamento(false);
    } catch (erro) {
      console.error("Perfil: dados pessoais", erro);
      definirTexto("#profileName", "Não foi possível carregar seu perfil");
      if (elementos.editar) elementos.editar.disabled = true;
      definirStatus("Não foi possível carregar os dados do formulário.", true);
      notificarPerfil("error", "Erro ao carregar seus dados pessoais.", "Perfil");
    }
  }

  function validarFormulario() {
    if (!elementos.formulario || !editando || salvando) return null;
    const dados = criarDadosAtualizacaoPerfil({
      nomeUsuario: elementos.nome?.value,
      email: elementos.email?.value,
      telefone: elementos.telefone?.value,
    });

    if (elementos.telefone) {
      elementos.telefone.setCustomValidity(
        telefoneTemQuantidadeValida(dados.telefone)
          ? ""
          : "Informe um telefone válido com DDD.",
      );
    }
    if (!elementos.formulario.checkValidity()) {
      elementos.formulario.reportValidity();
      return null;
    }
    return dados;
  }

  async function salvar(evento) {
    evento.preventDefault();
    const dados = validarFormulario();
    if (!dados) return;

    const controlador = new AbortController();
    const timeout = ambiente.setTimeout(() => controlador.abort(), 15000);
    definirSalvamento(true);
    definirStatus("Salvando alterações...");
    try {
      usuarioConfirmado = {
        ...(await atualizarUsuarioAtual(dados, controlador.signal)),
      };
      definirModoEdicao(false);
      renderizarUsuario(usuarioConfirmado);
      definirStatus("Alterações salvas com sucesso.");
      notificarPerfil("success", "Seus dados foram atualizados.", "Dados pessoais");
    } catch (erro) {
      const mensagemErro = erro?.message || "Não foi possível concluir a atualização.";
      const mensagem = erro?.name === "AbortError"
        ? "O serviço demorou para responder. Os últimos dados salvos foram restaurados."
        : `${mensagemErro} Os últimos dados salvos foram restaurados.`;
      preencherFormulario(usuarioConfirmado);
      definirModoEdicao(false);
      definirStatus(mensagem, true);
      notificarPerfil("error", mensagem, "Não foi possível salvar");
    } finally {
      ambiente.clearTimeout(timeout);
      definirSalvamento(false);
    }
  }

  function iniciarEdicao() {
    if (!usuarioConfirmado || salvando) return;
    preencherFormulario(usuarioConfirmado);
    definirStatus();
    definirModoEdicao(true);
    elementos.nome?.focus();
  }

  function cancelarEdicao() {
    if (salvando) return;
    preencherFormulario(usuarioConfirmado);
    definirStatus();
    definirModoEdicao(false);
  }

  elementos.editar?.addEventListener("click", iniciarEdicao);
  elementos.cancelar?.addEventListener("click", cancelarEdicao);
  elementos.formulario?.addEventListener("submit", salvar);
  elementos.telefone?.addEventListener("input", () => {
    elementos.telefone.value = formatarTelefoneParaEntrada(elementos.telefone.value);
    elementos.telefone.setCustomValidity("");
  });
  documento.addEventListener("profile:tabchange", (evento) => {
    if (evento.detail?.tab !== "dados-pessoais" && editando) cancelarEdicao();
  });
  exibirRetornoDoGoogle();

  return { carregar };
}

export { criarEditorDadosPerfil };
