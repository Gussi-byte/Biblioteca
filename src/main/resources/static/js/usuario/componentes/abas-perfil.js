/* ==========================================================
   PERFIL — NAVEGAÇÃO POR ABAS
   Coordena as seções do perfil sem conhecer as regras de cada painel.
   ========================================================== */

document.addEventListener("DOMContentLoaded", () => {
  const tabs = [
    ...document.querySelectorAll(".profile-tabs [data-profile-tab]"),
  ];
  const panels = [...document.querySelectorAll("[data-profile-panel]")];

  if (!tabs.length || !panels.length) {
    return;
  }

  const validTabs = new Set(tabs.map((tab) => tab.dataset.profileTab));

  function normalizeTab(value) {
    const tab = (value || "").replace(/^#/, "").trim();
    return validTabs.has(tab) ? tab : "emprestimos";
  }

  function activateTab(tabName, { updateHistory = true, focus = false } = {}) {
    const target = normalizeTab(tabName);

    tabs.forEach((tab) => {
      const active = tab.dataset.profileTab === target;

      tab.classList.toggle("active", active);
      tab.setAttribute("aria-selected", String(active));
      tab.setAttribute("tabindex", active ? "0" : "-1");

      if (active && focus) {
        tab.focus();
      }
    });

    panels.forEach((panel) => {
      const active = panel.dataset.profilePanel === target;

      panel.hidden = !active;
      panel.setAttribute("aria-hidden", String(!active));
    });

    if (updateHistory) {
      const nextHash = `#${target}`;

      if (window.location.hash !== nextHash) {
        history.replaceState(null, "", nextHash);
      }
    }

    document.dispatchEvent(
      new CustomEvent("profile:tabchange", {
        detail: { tab: target },
      }),
    );
  }

  tabs.forEach((tab, index) => {
    tab.addEventListener("click", (event) => {
      event.preventDefault();
      activateTab(tab.dataset.profileTab);
    });

    tab.addEventListener("keydown", (event) => {
      if (!["ArrowLeft", "ArrowRight", "Home", "End"].includes(event.key)) {
        return;
      }

      event.preventDefault();

      let nextIndex = index;

      if (event.key === "ArrowRight") {
        nextIndex = (index + 1) % tabs.length;
      } else if (event.key === "ArrowLeft") {
        nextIndex = (index - 1 + tabs.length) % tabs.length;
      } else if (event.key === "Home") {
        nextIndex = 0;
      } else if (event.key === "End") {
        nextIndex = tabs.length - 1;
      }

      activateTab(tabs[nextIndex].dataset.profileTab, {
        focus: true,
      });
    });
  });

  window.addEventListener("hashchange", () => {
    activateTab(window.location.hash, {
      updateHistory: false,
    });
  });

  activateTab(window.location.hash, {
    updateHistory: false,
  });
});
