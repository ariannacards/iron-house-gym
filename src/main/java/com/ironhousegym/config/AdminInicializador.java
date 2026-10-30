
package com.ironhousegym.config;

import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.Console;
import java.util.Scanner;

@Configuration
public class AdminInicializador {

    @Bean
    public CommandLineRunner crearAdministradorInicial(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @org.springframework.beans.factory.annotation.Value("${GYM_ADMIN_PASSWORD:}") String passwordInicial) {

        return args -> {
            if (usuarioRepository.existsByCorreo("admin@ironhousegym.local")) {
                return;
            }

            Console consola = System.console();

            if (consola == null && passwordInicial.isBlank()) {
                System.out.println(
                    "No se puede solicitar la contraseña de forma segura."
                );
                System.out.println(
                    "Ejecuta la aplicación desde una terminal del sistema."
                );
                return;
            }

            String password = passwordInicial.isBlank() ? new String(consola.readPassword("Define la contraseña inicial del administrador: ")) : passwordInicial;

            if (password.length() < 8) {
                System.out.println(
                    "La contraseña debe tener al menos 8 caracteres."
                );
                return;
            }

            Usuario admin = new Usuario();
            admin.setCodigo("USR-001");
            admin.setNombre("Administrador");
            admin.setCorreo("admin@ironhousegym.local");
            admin.setPassword(passwordEncoder.encode(password));
            admin.setRol(Rol.ADMINISTRADOR);
            admin.setActivo(true);
            admin.setDebeCambiarPassword(true);

            usuarioRepository.save(admin);

            System.out.println(
                "Administrador inicial creado correctamente."
            );
        };
    }
}
