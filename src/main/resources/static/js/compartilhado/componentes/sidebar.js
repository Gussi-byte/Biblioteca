(() => {
  /*
   * Controla a sidebar administrativa no modo móvel e mantém classes visuais,
   * overlay e estado ARIA consistentes ao abrir, fechar ou redimensionar.
   */
  const sidebar = document.getElementById("sidebar");
  const overlay = document.getElementById("sidebarOverlay");
  const openButton = document.getElementById("abrirMenuMobile");
  const closeButton = document.getElementById("fecharMenuMobile");

  if (!sidebar || !overlay) return;

  const open = () => {
    sidebar.classList.add("active");
    overlay.classList.add("active");
    overlay.setAttribute("aria-hidden", "false");
    openButton?.setAttribute("aria-expanded", "true");
    document.body.classList.add("sidebar-open");
  };

  const close = () => {
    sidebar.classList.remove("active");
    overlay.classList.remove("active");
    overlay.setAttribute("aria-hidden", "true");
    openButton?.setAttribute("aria-expanded", "false");
    document.body.classList.remove("sidebar-open");
  };

  openButton?.addEventListener("click", open);
  closeButton?.addEventListener("click", close);
  overlay.addEventListener("click", close);

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && sidebar.classList.contains("active")) close();
  });

  window.addEventListener("resize", () => {
    if (window.innerWidth > 900) close();
  });
})();
