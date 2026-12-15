const CAMPOS = ["titulo", "autores", "data", "tag"];
const ROTULOS = { titulo: "Título", autores: "Autor", data: "Data", tag: "Tag" };

// A navegação GET preserva o formulário e seus contratos; não filtra só os cards da página.
function iniciarPainelObras(raiz = document, ambiente = globalThis) {
  const formulario = raiz.getElementById("formBuscaRepositorio");
  if (!formulario) return;
  const campo = raiz.getElementById("campoFiltroInput");
  const busca = raiz.getElementById("campoBusca");
  const botao = raiz.getElementById("botaoCampoFiltro");
  const rotulo = raiz.getElementById("campoFiltroTexto");
  let timer;
  const atualizarRotulo = () => { if (rotulo) rotulo.textContent = ROTULOS[campo.value] || ROTULOS.titulo; };
  const submeter = () => { ambiente.clearTimeout(timer); formulario.requestSubmit(); };
  busca?.addEventListener("input", () => {
    ambiente.clearTimeout(timer);
    timer = ambiente.setTimeout(submeter, 500);
  });
  formulario.addEventListener("submit", () => ambiente.clearTimeout(timer));
  botao?.addEventListener("click", () => {
    campo.value = CAMPOS[(CAMPOS.indexOf(campo.value) + 1) % CAMPOS.length];
    atualizarRotulo();
    if (busca?.value.trim()) submeter();
  });
  atualizarRotulo();
}

export { iniciarPainelObras };
