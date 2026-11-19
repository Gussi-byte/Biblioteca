// O marcador pertence à página renderizada. Não sincronizá-lo com outras abas:
// isso esconderia a troca de conta/biblioteca e validaria um formulário antigo.
document.addEventListener("submit", (evento) => {
  const formulario = evento.target;
  if (!(formulario instanceof HTMLFormElement)) return;
  const metodo = (formulario.method || "get").toLowerCase();
  if (metodo === "get" || metodo === "dialog") return;
  if (new URL(formulario.action, location.href).origin !== location.origin) return;
  const contexto = document.querySelector('meta[name="_contexto_navegacao"]')?.content;
  if (!contexto) return;
  let campo = formulario.querySelector('input[name="_contexto_navegacao"]');
  if (!campo) {
    campo = document.createElement("input");
    campo.type = "hidden";
    campo.name = "_contexto_navegacao";
    formulario.append(campo);
  }
  campo.value = contexto;
}, true);
