import { salvarIdentidadeVisual } from "./api/api-identidade-visual.js";
import { criarControladorTema } from "./componentes/controlador-tema.js";
import { criarGerenciadorImagensMarca } from "./componentes/gerenciador-imagens-marca.js";
import { criarNavegacaoPreferencias } from "./componentes/navegacao-preferencias.js";

(() => {
  /*
   * Orquestra o editor visual disponível ao administrador.
   * Navegação, tema e imagens mantêm estado e eventos em componentes próprios.
   */
  const modal = document.getElementById("modalPreferencias");
  const botaoAbrir = document.getElementById("abrirPreferencias");

  // O componente não é renderizado para bibliotecários ou leitores.
  if (!modal || !botaoAbrir) return;

  const dialogo = modal.querySelector(".preferences-modal");
  const botoesFechar = [
    document.getElementById("fecharPreferencias"),
    document.getElementById("cancelarPreferencias"),
  ].filter(Boolean);
  const abas = Array.from(modal.querySelectorAll("[data-preferences-tab]"));
  const paineis = Array.from(modal.querySelectorAll("[data-preferences-panel]"));
  const escalaFonte = document.getElementById("escalaFontePreferencias");
  const valorEscalaFonte = document.getElementById("valorEscalaFonte");
  const arredondamento = document.getElementById("arredondamentoPreferencias");
  const valorArredondamento = document.getElementById("valorArredondamento");
  const botaoValidar = document.getElementById("validarPreferencias");
  const statusRodape = document.getElementById("statusPreferencias");
  const rotuloValidarPadrao = botaoValidar?.innerHTML || "";
  const statusRodapePadrao = statusRodape?.textContent.trim() || "";
  let temporizadorFeedback = null;
  let temaAoAbrir = "verde";

  const controlesCor = {
    primary: document.getElementById("corPrincipal"),
    accent: document.getElementById("corDestaque"),
    background: document.getElementById("corFundo"),
    text: document.getElementById("corTexto"),
    sidebar: document.getElementById("corSidebarAdmin"),
  };
  const radiosTema = Array.from(
    modal.querySelectorAll("input[name='temaBiblioteca']"),
  );
  const cartoesTema = Array.from(modal.querySelectorAll("[data-theme-card]"));

  const atualizarSaidasIntervalo = () => {
    if (valorEscalaFonte) {
      valorEscalaFonte.textContent = `${escalaFonte?.value || 100}%`;
    }
    if (valorArredondamento) {
      valorArredondamento.textContent = `${arredondamento?.value || 14} px`;
    }
  };

  const controladorTema = criarControladorTema({
    radios: radiosTema,
    cartoes: cartoesTema,
    controlesCor,
    status: statusRodape,
  });
  const gerenciadorImagens = criarGerenciadorImagensMarca({ modal });

  criarNavegacaoPreferencias({
    modal,
    dialogo,
    botaoAbrir,
    botoesFechar,
    abas,
    paineis,
    aoAbrir: () => {
      temaAoAbrir = controladorTema.atual();
      controladorTema.sincronizar(temaAoAbrir);
      if (statusRodape) {
        statusRodape.textContent = statusRodapePadrao;
        statusRodape.classList.remove("has-error");
      }
    },
    aoFechar: ({ restaurarTema, restaurarImagens }) => {
      if (restaurarTema) controladorTema.aplicar(temaAoAbrir);
      if (restaurarImagens) gerenciadorImagens.restaurar();
    },
  });

  [escalaFonte, arredondamento]
    .filter(Boolean)
    .forEach((controle) =>
      controle.addEventListener("input", atualizarSaidasIntervalo),
    );

  const salvarPreferenciasVisuais = async (tema) => {
    const resposta = await salvarIdentidadeVisual(
      tema,
      gerenciadorImagens.imagens(),
    );
    gerenciadorImagens.confirmarPersistencia(resposta.imagens || []);
    return resposta;
  };

  botaoValidar?.addEventListener("click", async () => {
    const temaSelecionado = radiosTema.find((radio) => radio.checked)?.value;

    if (!temaSelecionado) {
      if (statusRodape) {
        statusRodape.textContent = "Selecione um tema antes de salvar";
        statusRodape.classList.add("has-error");
      }
      return;
    }

    botaoValidar.disabled = true;
    botaoValidar.innerHTML =
      '<i class="fa-solid fa-spinner fa-spin" aria-hidden="true"></i> Salvando';
    statusRodape?.classList.remove("has-error");

    try {
      await salvarPreferenciasVisuais(temaSelecionado);
      controladorTema.aplicar(temaSelecionado);
      temaAoAbrir = controladorTema.atual();

      if (statusRodape) {
        statusRodape.textContent = "Preferências salvas em todo o sistema";
      }
      botaoValidar.innerHTML =
        '<i class="fa-solid fa-check" aria-hidden="true"></i> Alterações salvas';
      botaoValidar.classList.add("is-confirmed");
    } catch (erro) {
      if (statusRodape) {
        statusRodape.textContent =
          erro instanceof Error
            ? erro.message
            : "Não foi possível salvar o tema";
        statusRodape.classList.add("has-error");
      }
      botaoValidar.innerHTML = rotuloValidarPadrao;
      botaoValidar.classList.remove("is-confirmed");
    } finally {
      botaoValidar.disabled = false;
      window.clearTimeout(temporizadorFeedback);
      temporizadorFeedback = window.setTimeout(() => {
        botaoValidar.innerHTML = rotuloValidarPadrao;
        botaoValidar.classList.remove("is-confirmed");
      }, 2200);
    }
  });

  window.addEventListener("beforeunload", () => {
    gerenciadorImagens.liberarUrlsPendentes();
  });

  atualizarSaidasIntervalo();
  controladorTema.sincronizar(controladorTema.atual());
})();
