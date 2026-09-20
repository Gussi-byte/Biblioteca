document.addEventListener("DOMContentLoaded", async () => {
  /* =====================================================
     CARREGAMENTO DA OBRA
  ===================================================== */

  const partesUrl = window.location.pathname.split("/");

  const id = partesUrl[partesUrl.length - 1];

  if (!id) {
    console.error("ID da obra não encontrado na URL.");
    return;
  }

  try {
    const resposta = await fetch(`/api/acervo/${id}`);

    if (!resposta.ok) {
      throw new Error(`Erro ao carregar obra. Status: ${resposta.status}`);
    }

    const obra = await resposta.json();

    preencherEstante(obra);
  } catch (erro) {
    console.error("Erro ao carregar os detalhes da obra:", erro);
  }
});

/* =====================================================
   PREENCHIMENTO DOS DADOS DA OBRA
===================================================== */

function preencherEstante(obra) {
  /* ===================================================
     TÍTULO
  =================================================== */

  const titulo = document.querySelector("#obraTitulo");

  if (titulo) {
    titulo.textContent = obra.titulo || "Título não informado";
  }

  /* ===================================================
     AUTOR
  =================================================== */

  const autor = document.querySelector("#obraAutor");

  if (autor) {
    autor.textContent = obra.autores?.length
      ? obra.autores.join(", ")
      : "Autor não informado";
  }

  /* ===================================================
     ANO
  =================================================== */

  const ano = document.querySelector("#obraAno");

  if (ano) {
    ano.textContent = obra.anoPublicacao ?? "Não informado";
  }

  /* ===================================================
     ISBN
  =================================================== */

  const isbn = document.querySelector("#obraIsbn");

  if (isbn) {
    isbn.textContent = obra.isbn || "Não informado";
  }

  /* ===================================================
     IDIOMA
  =================================================== */

  const idioma = document.querySelector("#obraIdioma");

  if (idioma) {
    idioma.textContent = obra.idioma || "Não informado";
  }

  /* ===================================================
     QUANTIDADE DE PÁGINAS
  =================================================== */

  const paginas = document.querySelector("#obraPaginas");

  if (paginas) {
    paginas.textContent = obra.quantidadePaginas ?? "Não informado";
  }

  /* ===================================================
     DESCRIÇÃO
  =================================================== */

  const descricao = document.querySelector("#obraDescricao");

  if (descricao) {
    descricao.textContent = obra.descricao || "Descrição não informada";
  }

  /* ===================================================
     EDIÇÃO
  =================================================== */

  const edicao = document.querySelector("#obraEdicao");

  if (edicao) {
    edicao.textContent = obra.edicao || "Não informado";
  }

  /* ===================================================
     VOLUME
  =================================================== */

  const volume = document.querySelector("#obraVolume");

  if (volume) {
    volume.textContent = obra.volume || "Não informado";
  }

  /* ===================================================
     CAPA
  =================================================== */

  const capa = document.querySelector("#obraCapa");

  if (capa) {
    capa.src = obra.nomeArquivoCapa
      ? `/uploads/${obra.nomeArquivoCapa}`
      : "/img/vazio.gif";

    capa.alt = `Capa da obra ${obra.titulo || ""}`;
  }

  /* ===================================================
     CATEGORIAS / TAGS
  =================================================== */

  const categoriasContainer = document.querySelector("#obraCategorias");

  if (categoriasContainer) {
    categoriasContainer.innerHTML = "";

    const categorias = obra.categorias || [];

    categorias.forEach((categoria) => {
      const tag = document.createElement("span");

      tag.classList.add("tag");

      tag.textContent = categoria;

      categoriasContainer.appendChild(tag);
    });
  }
}
