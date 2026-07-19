/* =====================================================
   HERO SLIDER
===================================================== */

const slides = document.querySelectorAll(".hero-slide");

let currentSlide = 0;

function changeSlide() {
  if (slides.length === 0) return;

  slides[currentSlide].classList.remove("active");

  currentSlide = (currentSlide + 1) % slides.length;

  slides[currentSlide].classList.add("active");
}

if (slides.length > 0) {
  setInterval(changeSlide, 6000);
}

/* =====================================================
   MENU MOBILE
===================================================== */
document.addEventListener("DOMContentLoaded", function () {
  const menuToggle = document.querySelector(".menu-toggle");
  const navLinks = document.querySelector(".nav-links");
  const menuOverlay = document.querySelector(".menu-overlay");

  if (!menuToggle || !navLinks || !menuOverlay) {
    console.error("Algum elemento do menu mobile não foi encontrado.");
    return;
  }

  // Função central para abrir e fechar o menu
  function toggleMobileMenu() {
    navLinks.classList.toggle("active");
    menuOverlay.classList.toggle("active");

    const isOpen = navLinks.classList.contains("active");
    menuToggle.setAttribute("aria-expanded", isOpen);

    const icon = menuToggle.querySelector("i");
    if (isOpen) {
      icon.classList.remove("fa-bars");
      icon.classList.add("fa-xmark");
    } else {
      icon.classList.remove("fa-xmark");
      icon.classList.add("fa-bars");
    }
  }

  // 1. Abre/Fecha clicando no botão hambúrguer
  menuToggle.addEventListener("click", toggleMobileMenu);

  // 2. Fecha clicando fora do menu (no fundo escuro)
  menuOverlay.addEventListener("click", function () {
    if (navLinks.classList.contains("active")) {
      toggleMobileMenu();
    }
  });

  // 3. Fecha ao clicar em qualquer link de navegação
  navLinks.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", function () {
      if (navLinks.classList.contains("active")) {
        toggleMobileMenu();
      }
    });
  });
});
