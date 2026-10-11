const CHAVE_ULTIMA_VERSAO = "biblioteca.changelog.ultima-versao";

function deveExibirChangelog(armazenamento, versao) {
  if (!versao) return false;

  try {
    return armazenamento?.getItem(CHAVE_ULTIMA_VERSAO) !== versao;
  } catch {
    return true;
  }
}

function registrarVisualizacao(armazenamento, versao) {
  if (!versao) return false;

  try {
    armazenamento?.setItem(CHAVE_ULTIMA_VERSAO, versao);
    return true;
  } catch {
    return false;
  }
}

function iniciarChangelog(raiz = document, armazenamento = window.localStorage) {
  const backdrop = raiz.getElementById("releaseChangelog");
  const dialogo = backdrop?.querySelector(".changelog-dialog");
  const botoesFechar = [...(backdrop?.querySelectorAll("[data-changelog-close]") || [])];
  const botaoPrincipal = raiz.getElementById("releaseChangelogClose");
  const versao = backdrop?.dataset.releaseVersion?.trim();

  if (!backdrop || !dialogo || !botaoPrincipal || !botoesFechar.length || !versao) return;
  if (!deveExibirChangelog(armazenamento, versao)) return;

  registrarVisualizacao(armazenamento, versao);
  const focoAnterior = raiz.activeElement;
  backdrop.hidden = false;
  backdrop.setAttribute("aria-hidden", "false");
  raiz.body?.classList.add("changelog-open");

  requestAnimationFrame(() => {
    requestAnimationFrame(() => {
      backdrop.classList.add("is-visible");
      botaoPrincipal.focus();
    });
  });

  let fechando = false;
  const fechar = () => {
    if (backdrop.hidden || fechando) return;
    fechando = true;

    focoAnterior?.focus?.();
    if (backdrop.contains(raiz.activeElement)) {
      raiz.activeElement?.blur?.();
    }

    backdrop.classList.remove("is-visible");
    backdrop.setAttribute("aria-hidden", "true");
    raiz.body?.classList.remove("changelog-open");

    const finalizar = () => {
      backdrop.hidden = true;
    };

    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      finalizar();
    } else {
      window.setTimeout(finalizar, 280);
    }
  };

  botoesFechar.forEach((botao) => botao.addEventListener("click", fechar));
  backdrop.addEventListener("click", (evento) => {
    if (evento.target === backdrop) fechar();
  });
  backdrop.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape") {
      fechar();
      return;
    }

    if (evento.key !== "Tab") return;

    const controles = [...dialogo.querySelectorAll("button:not([disabled]), a[href]")];
    const primeiro = controles[0];
    const ultimo = controles.at(-1);
    if (!primeiro || !ultimo) return;

    if (evento.shiftKey && raiz.activeElement === primeiro) {
      evento.preventDefault();
      ultimo.focus();
    } else if (!evento.shiftKey && raiz.activeElement === ultimo) {
      evento.preventDefault();
      primeiro.focus();
    }
  });
}

if (typeof document !== "undefined") {
  document.addEventListener("DOMContentLoaded", () => iniciarChangelog());
}

export {
  CHAVE_ULTIMA_VERSAO,
  deveExibirChangelog,
  iniciarChangelog,
  registrarVisualizacao,
};
