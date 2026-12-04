/** Consulta compartilhada da minuta; não coleta nem persiste aceite contratual. */
const documentosIniciados = new WeakSet();

export function iniciarTermosUso(raiz = document) {
  const conteudo = raiz.querySelector("[data-terms-document]");
  const atalhos = [...raiz.querySelectorAll("[data-terms-open]")];
  if (!conteudo || !atalhos.length || documentosIniciados.has(conteudo)) return false;

  const dialogo = raiz.createElement("dialog");
  // Sem suporte a dialog, o documento continua legível na própria página.
  if (typeof dialogo.showModal !== "function") return false;
  documentosIniciados.add(conteudo);
  dialogo.className = "portal-terms-dialog";
  dialogo.id = "portal-terms-dialog";
  dialogo.setAttribute("aria-labelledby", "portal-terms-title");
  dialogo.setAttribute("aria-describedby", "portal-terms-version");
  conteudo.before(dialogo);
  dialogo.append(conteudo);

  let origem = null;
  for (const atalho of atalhos) {
    atalho.setAttribute("aria-haspopup", "dialog");
    atalho.setAttribute("aria-controls", dialogo.id);
    atalho.setAttribute("aria-expanded", "false");
    atalho.addEventListener("click", (evento) => {
      evento.preventDefault();
      if (dialogo.open) return;
      origem = atalho;
      dialogo.showModal();
      raiz.body.classList.add("portal-terms-open");
      atalho.setAttribute("aria-expanded", "true");
      conteudo.querySelector(".portal-terms__body").scrollTop = 0;
      conteudo.querySelector("#portal-terms-title").focus();
    });
  }

  const fechar = conteudo.querySelector("[data-terms-close]");
  fechar.hidden = false;
  fechar.addEventListener("click", () => dialogo.close());
  // Escape e contenção de foco são tratados pelo dialog nativo.
  dialogo.addEventListener("close", () => {
    raiz.body.classList.remove("portal-terms-open");
    for (const atalho of atalhos) atalho.setAttribute("aria-expanded", "false");
    origem?.focus();
  });
  return true;
}

if (typeof document !== "undefined") {
  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", () => iniciarTermosUso(), { once: true });
  } else {
    iniciarTermosUso();
  }
}
