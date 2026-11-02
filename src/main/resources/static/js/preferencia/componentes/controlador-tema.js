import {
  PALETAS,
  normalizarTema,
} from "../regras/regras-identidade-visual.js";

function criarControladorTema({
  radios,
  cartoes,
  controlesCor,
  status,
}) {
  function atualizarSaidaCor(input) {
    const output = input?.parentElement?.querySelector("output");
    if (output && input) output.textContent = input.value.toUpperCase();
  }

  function atual() {
    return normalizarTema(document.documentElement.dataset.theme);
  }

  function sincronizar(tema) {
    const normalizado = normalizarTema(tema);
    const paleta = PALETAS[normalizado];
    radios.forEach((radio) => {
      radio.checked = radio.value === normalizado;
    });
    cartoes.forEach((cartao) => {
      cartao.classList.toggle(
        "is-selected",
        cartao.dataset.themeCard === normalizado,
      );
    });
    Object.entries(paleta).forEach(([nome, valor]) => {
      const input = controlesCor[nome];
      if (!input) return;
      input.value = valor;
      atualizarSaidaCor(input);
    });
  }

  function aplicar(tema) {
    const normalizado = normalizarTema(tema);
    document.documentElement.dataset.theme = normalizado;
    sincronizar(normalizado);
  }

  radios.forEach((radio) => {
    radio.addEventListener("change", () => {
      aplicar(radio.value);
      if (status) {
        status.textContent = "Prévia ativa — salve para aplicar o tema";
        status.classList.remove("has-error");
      }
    });
  });
  Object.values(controlesCor).forEach((input) => {
    input?.addEventListener("input", () => {
      atualizarSaidaCor(input);
      radios.forEach((radio) => {
        radio.checked = false;
      });
      cartoes.forEach((cartao) => {
        cartao.classList.remove("is-selected");
      });
    });
  });

  return Object.freeze({ aplicar, atual, sincronizar });
}

export { criarControladorTema };
