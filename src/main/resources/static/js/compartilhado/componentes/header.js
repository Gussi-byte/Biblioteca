import { notificar } from "./toast.js";

(() => {
  "use strict";

  const CHAVE_FOTO_INDISPONIVEL = "biblioteca.avatar.foto-indisponivel";

  /*
   * Controla menu responsivo e dropdown do cabeçalho compartilhado. O estado
   * visual e os atributos ARIA são atualizados juntos em todas as saídas.
   */

  function iniciarHeader() {
    const header = document.querySelector(".site-header");

    if (!header) {
      return;
    }

    const menuButton = header.querySelector(".mobile-menu-button");
    const navigation = header.querySelector("#main-navigation");
    const overlay = header.querySelector(".mobile-menu-overlay");

    const dropdown = header.querySelector(".dropdown");
    const dropdownButton = header.querySelector(".dropdown-toggle");

    function configurarFallbackDosAvatares() {
      document.querySelectorAll("[data-profile-avatar]").forEach((avatar) => {
        const imagem = avatar.querySelector("[data-avatar-image]");
        const iniciais = avatar.querySelector("[data-avatar-initials]");

        if (!imagem || !iniciais) return;

        const notificarFalha = () => {
          const url = imagem.currentSrc || imagem.getAttribute("src");
          if (!url) return;

          try {
            if (sessionStorage.getItem(CHAVE_FOTO_INDISPONIVEL) === url) return;
            sessionStorage.setItem(CHAVE_FOTO_INDISPONIVEL, url);
          } catch {
            // O fallback visual continua funcionando sem acesso ao armazenamento.
          }

          notificar(
            "warning",
            "Não foi possível carregar sua foto de perfil. Suas iniciais serão exibidas.",
            { title: "Foto de perfil", duration: 6000 },
          );
        };
        const exibirIniciais = (houveFalha = false) => {
          imagem.hidden = true;
          iniciais.hidden = false;
          if (houveFalha) notificarFalha();
        };
        const exibirImagem = () => {
          imagem.hidden = false;
          iniciais.hidden = true;
        };

        imagem.addEventListener("load", exibirImagem);
        imagem.addEventListener("error", () => exibirIniciais(true));

        if (!imagem.getAttribute("src")) {
          exibirIniciais();
        } else if (imagem.complete) {
          if (imagem.naturalWidth > 0) exibirImagem();
          else exibirIniciais(true);
        }
      });
    }

    configurarFallbackDosAvatares();

    function menuEstaAberto() {
      return navigation?.classList.contains("active") ?? false;
    }

    function atualizarIconeMenu(aberto) {
      if (!menuButton) {
        return;
      }

      menuButton.setAttribute("aria-expanded", String(aberto));
      menuButton.setAttribute(
        "aria-label",
        aberto ? "Fechar menu" : "Abrir menu",
      );

      const icon = menuButton.querySelector("i");

      if (!icon) {
        return;
      }

      icon.classList.toggle("fa-bars", !aberto);
      icon.classList.toggle("fa-xmark", aberto);
    }

    function fecharDropdown() {
      if (!dropdown || !dropdownButton) {
        return;
      }

      dropdown.classList.remove("open");
      dropdownButton.setAttribute("aria-expanded", "false");
    }

    function fecharMenu() {
      if (!navigation || !overlay) {
        return;
      }

      navigation.classList.remove("active");
      overlay.classList.remove("active");
      overlay.setAttribute("aria-hidden", "true");

      document.body.classList.remove("header-menu-open");

      atualizarIconeMenu(false);
      fecharDropdown();
    }

    function abrirMenu() {
      if (!navigation || !overlay) {
        return;
      }

      navigation.classList.add("active");
      overlay.classList.add("active");
      overlay.setAttribute("aria-hidden", "false");

      document.body.classList.add("header-menu-open");

      atualizarIconeMenu(true);
    }

    function alternarMenu() {
      if (menuEstaAberto()) {
        fecharMenu();
      } else {
        abrirMenu();
      }
    }

    function alternarDropdown(event) {
      event.stopPropagation();

      if (!dropdown || !dropdownButton) {
        return;
      }

      const vaiAbrir = !dropdown.classList.contains("open");

      dropdown.classList.toggle("open", vaiAbrir);
      dropdownButton.setAttribute("aria-expanded", String(vaiAbrir));
    }

    menuButton?.addEventListener("click", alternarMenu);

    overlay?.addEventListener("click", fecharMenu);

    dropdownButton?.addEventListener("click", alternarDropdown);

    navigation?.querySelectorAll("a").forEach((link) => {
      link.addEventListener("click", () => {
        if (window.matchMedia("(max-width: 1100px)").matches) {
          fecharMenu();
        }
      });
    });

    document.addEventListener("click", (event) => {
      if (dropdown && !dropdown.contains(event.target)) {
        fecharDropdown();
      }
    });

    document.addEventListener("keydown", (event) => {
      if (event.key !== "Escape") {
        return;
      }

      fecharDropdown();

      if (menuEstaAberto()) {
        fecharMenu();
        menuButton?.focus();
      }
    });

    window.addEventListener("resize", () => {
      if (window.innerWidth > 1100 && menuEstaAberto()) {
        fecharMenu();
      }
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", iniciarHeader);
  } else {
    iniciarHeader();
  }
})();
