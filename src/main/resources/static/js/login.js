
const passwordInput = document.getElementById("password");
const togglePassword = document.getElementById("togglePassword");

if (passwordInput && togglePassword) {
    togglePassword.addEventListener("click", () => {
        const showingPassword = passwordInput.type === "password";

        passwordInput.type = showingPassword ? "text" : "password";

        togglePassword.setAttribute(
            "aria-label",
            showingPassword ? "Ocultar contraseña" : "Mostrar contraseña"
        );

        togglePassword.setAttribute(
            "aria-pressed",
            String(showingPassword)
        );
    });
}
