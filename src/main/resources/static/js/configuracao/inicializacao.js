/* =====================================================
   BIBLIOTECA MUNICIPAL
   SCRIPT PRINCIPAL
===================================================== */

/* =====================================================
   HERO CAROUSEL
===================================================== */

document.addEventListener("DOMContentLoaded", () => {
  const carousel = document.querySelector(".hero-carousel");

  if (!carousel) {
    return;
  }

  const slides = [...carousel.querySelectorAll(".hero-slide")];

  if (slides.length < 2) return;

  const dots = [...carousel.querySelectorAll(".carousel-dots button")];

  const prev = carousel.querySelector(".carousel-prev");
  const next = carousel.querySelector(".carousel-next");
  const counter = carousel.querySelector(".carousel-counter");

  const reduceMotion = window.matchMedia(
    "(prefers-reduced-motion: reduce)",
  ).matches;

  let current = 0;
  let timer = null;

  /* ===================================================
     MOSTRAR SLIDE
  =================================================== */

  const showSlide = (index) => {
    if (slides.length === 0) {
      return;
    }

    current = (index + slides.length) % slides.length;

    slides.forEach((slide, i) => {
      const active = i === current;

      slide.classList.toggle("is-active", active);

      slide.setAttribute("aria-hidden", String(!active));
    });

    dots.forEach((dot, i) => {
      const active = i === current;

      dot.classList.toggle("is-active", active);

      dot.setAttribute("aria-current", active ? "true" : "false");
    });

    if (counter) {
      counter.textContent = `${current + 1} / ${slides.length}`;
    }
  };

  /* ===================================================
     PARAR AUTOPLAY
  =================================================== */

  const stopAutoplay = () => {
    if (timer) {
      window.clearInterval(timer);
    }

    timer = null;
  };

  /* ===================================================
     INICIAR AUTOPLAY
  =================================================== */

  const startAutoplay = () => {
    if (reduceMotion) {
      return;
    }

    stopAutoplay();

    timer = window.setInterval(() => {
      showSlide(current + 1);
    }, 5500);
  };

  /* ===================================================
     BOTÃO ANTERIOR
  =================================================== */

  prev?.addEventListener("click", () => {
    showSlide(current - 1);
    startAutoplay();
  });

  /* ===================================================
     BOTÃO PRÓXIMO
  =================================================== */

  next?.addEventListener("click", () => {
    showSlide(current + 1);
    startAutoplay();
  });

  /* ===================================================
     INDICADORES / DOTS
  =================================================== */

  dots.forEach((dot, index) => {
    dot.addEventListener("click", () => {
      showSlide(index);
      startAutoplay();
    });
  });

  /* ===================================================
     PAUSAR AO PASSAR O MOUSE
  =================================================== */

  carousel.addEventListener("mouseenter", stopAutoplay);

  carousel.addEventListener("mouseleave", startAutoplay);

  /* ===================================================
     PAUSAR AO RECEBER FOCO
  =================================================== */

  carousel.addEventListener("focusin", stopAutoplay);

  carousel.addEventListener("focusout", startAutoplay);

  /* ===================================================
     INICIALIZAÇÃO
  =================================================== */

  showSlide(0);
  startAutoplay();
});

/* =====================================================
   MENU MOBILE
===================================================== */

document.addEventListener("DOMContentLoaded", () => {
  const menuToggle = document.getElementById("mobileMenuToggle");

  const menu = document.getElementById("mobileMenu");

  const menuClose = document.getElementById("mobileMenuClose");

  const overlay = document.getElementById("mobileMenuOverlay");

  /* ===================================================
     VERIFICAÇÃO DOS ELEMENTOS
  =================================================== */

  if (!menuToggle || !menu || !menuClose || !overlay) {
    return;
  }

  /* ===================================================
     ABRIR MENU
  =================================================== */

  function openMobileMenu() {
    menu.classList.add("is-open");

    overlay.classList.add("is-open");

    document.body.classList.add("mobile-menu-open");

    menu.setAttribute("aria-hidden", "false");

    menuToggle.setAttribute("aria-expanded", "true");
  }

  /* ===================================================
     FECHAR MENU
  =================================================== */

  function closeMobileMenu() {
    menu.classList.remove("is-open");

    overlay.classList.remove("is-open");

    document.body.classList.remove("mobile-menu-open");

    menu.setAttribute("aria-hidden", "true");

    menuToggle.setAttribute("aria-expanded", "false");
  }

  /* ===================================================
     ABRIR PELO BOTÃO HAMBÚRGUER
  =================================================== */

  menuToggle.addEventListener("click", openMobileMenu);

  /* ===================================================
     FECHAR PELO BOTÃO X
  =================================================== */

  menuClose.addEventListener("click", closeMobileMenu);

  /* ===================================================
     FECHAR CLICANDO NO OVERLAY
  =================================================== */

  overlay.addEventListener("click", closeMobileMenu);

  /* ===================================================
     FECHAR AO SELECIONAR UM LINK
  =================================================== */

  const mobileLinks = menu.querySelectorAll("a");

  mobileLinks.forEach((link) => {
    link.addEventListener("click", closeMobileMenu);
  });

  /* ===================================================
     FECHAR COM A TECLA ESC
  =================================================== */

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && menu.classList.contains("is-open")) {
      closeMobileMenu();
    }
  });

  /* ===================================================
     FECHAR SE A TELA VOLTAR PARA DESKTOP
  =================================================== */

  window.addEventListener("resize", () => {
    if (window.innerWidth > 960 && menu.classList.contains("is-open")) {
      closeMobileMenu();
    }
  });
});

/* =====================================================
   BOTÃO VOLTAR AO TOPO
===================================================== */

document.addEventListener("DOMContentLoaded", () => {
  const backToTop = document.getElementById("backToTop");

  if (!backToTop) {
    return;
  }

  /* ===================================================
     MOSTRAR / ESCONDER BOTÃO
  =================================================== */

  const updateButton = () => {
    backToTop.classList.toggle("is-visible", window.scrollY > 520);
  };

  /* ===================================================
     MONITORAR SCROLL
  =================================================== */

  window.addEventListener("scroll", updateButton, {
    passive: true,
  });

  /* ===================================================
     VOLTAR AO TOPO
  =================================================== */

  backToTop.addEventListener("click", () => {
    const reduceMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)",
    ).matches;

    window.scrollTo({
      top: 0,
      behavior: reduceMotion ? "auto" : "smooth",
    });
  });

  /* ===================================================
     ESTADO INICIAL
  =================================================== */

  updateButton();
});
