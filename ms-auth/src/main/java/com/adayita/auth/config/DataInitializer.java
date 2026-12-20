package com.adayita.auth.config;

import com.adayita.auth.model.Rol;
import com.adayita.auth.model.Usuario;
import com.adayita.auth.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner createDefaultAdmin(
            UsuarioRepository repository,
            PasswordEncoder encoder,
            @Value("${app.admin.username:admin}") String username,
            @Value("${app.admin.password:}") String password,
            @Value("${app.admin.email:}") String email) {

        return args -> {

            if (repository.countByRolAndActivoTrue(Rol.ADMIN) > 0) {
                return;
            }

            if (username.isBlank()
                    || username.trim().length() < 3
                    || username.trim().length() > 50
                    || password.isBlank()
                    || password.length() < 10
                    || password.getBytes(StandardCharsets.UTF_8).length > 72
                    || email.isBlank()
                    || email.trim().length() > 120
                    || !email.contains("@")) {

                throw new IllegalStateException(
                        "Configura correctamente las credenciales del administrador inicial"
                );
            }

            String nombre = username.trim();
            String correo = email.trim().toLowerCase(Locale.ROOT);

            if (repository.existsByUsernameIgnoreCase(nombre)
                    || repository.existsByEmailIgnoreCase(correo)) {

                throw new IllegalStateException(
                        "El usuario o correo del administrador inicial ya existe"
                );
            }

            Usuario admin = new Usuario();

            admin.setUsername(nombre);
            admin.setPassword(encoder.encode(password));
            admin.setEmail(correo);
            admin.setRol(Rol.ADMIN);
            admin.setActivo(true);

            repository.save(admin);
        };
    }
}