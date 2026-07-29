document.addEventListener("DOMContentLoaded", async () => {
  /* =====================================================
     MENU MOBILE
  ===================================================== */
  const menuToggle = document.querySelector(".menu-toggle");

  const navLinks = document.querySelector(".nav-links");

  const menuOverlay = document.querySelector(".menu-overlay");

  function toggleMobileMenu() {
    if (!menuToggle || !navLinks || !menuOverlay) {
      return;
    }

    navLinks.classList.toggle("active");

    menuOverlay.classList.toggle("active");

    const isOpen = navLinks.classList.contains("active");

    menuToggle.setAttribute("aria-expanded", String(isOpen));

    const icon = menuToggle.querySelector("i");

    if (icon) {
      if (isOpen) {
        icon.classList.remove("fa-bars");

        icon.classList.add("fa-xmark");
      } else {
        icon.classList.remove("fa-xmark");

        icon.classList.add("fa-bars");
      }
    }
  }

  menuToggle?.addEventListener("click", toggleMobileMenu);

  menuOverlay?.addEventListener("click", () => {
    if (navLinks?.classList.contains("active")) {
      toggleMobileMenu();
    }
  });

  navLinks?.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", () => {
      if (navLinks.classList.contains("active")) {
        toggleMobileMenu();
      }
    });
  });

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

function preencherEstante(obra) {
  document.querySelector("#obraTitulo").textContent =
    obra.titulo || "Título não informado";

  document.querySelector("#obraAutor").textContent = obra.autores?.length
    ? obra.autores.join(", ")
    : "Autor não informado";

  document.querySelector("#obraAno").textContent =
    obra.anoPublicacao ?? "Não informado";

  document.querySelector("#obraIsbn").textContent =
    obra.isbn || "Não informado";

  document.querySelector("#obraIdioma").textContent =
    obra.idioma || "Não informado";

  document.querySelector("#obraPaginas").textContent =
    obra.quantidadePaginas ?? "Não informado";

  document.querySelector("#obraDescricao").textContent =
    obra.descricao || "Descrição não informada";

  document.querySelector("#obraEdicao").textContent =
    obra.edicao || "Não informado";

  document.querySelector("#obraVolume").textContent =
    obra.volume || "Não informado";

  const capa = document.querySelector("#obraCapa");

  capa.src = obra.nomeArquivoCapa
    ? `/uploads/${obra.nomeArquivoCapa}`
    : "/img/vazio.gif";

  const categoriasContainer = document.querySelector("#obraCategorias");

  categoriasContainer.innerHTML = "";

  (obra.categorias || []).forEach((categoria) => {
    const tag = document.createElement("span");

    tag.classList.add("tag");

    tag.textContent = categoria;

    categoriasContainer.appendChild(tag);
  });
}
