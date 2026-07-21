  const passwordInput = document.getElementById("password");
      const passwordToggle = document.getElementById("passwordToggle");
      const passwordIcon = passwordToggle.querySelector("i");

      passwordToggle.addEventListener("click", () => {
        const isHidden = passwordInput.type === "password";

        passwordInput.type = isHidden ? "text" : "password";
        passwordIcon.classList.toggle("fa-eye", !isHidden);
        passwordIcon.classList.toggle("fa-eye-slash", isHidden);

        passwordToggle.setAttribute(
          "aria-label",
          isHidden ? "Ocultar senha" : "Mostrar senha",
        );
      });