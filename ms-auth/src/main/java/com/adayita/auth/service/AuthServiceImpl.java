package com.adayita.auth.service;

import com.adayita.auth.dto.ActualizarUsuarioDTO;
import com.adayita.auth.dto.UsuarioDTO;
import com.adayita.auth.model.Rol;
import com.adayita.auth.model.Usuario;
import com.adayita.auth.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class AuthServiceImpl implements AuthService {

    private final PasswordEncoder passwordEncoder;
    private final UsuarioRepository usuarioRepository;

    public AuthServiceImpl(
            PasswordEncoder passwordEncoder,
            UsuarioRepository usuarioRepository) {

        this.passwordEncoder = passwordEncoder;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional
    public Usuario registrarUsuario(UsuarioDTO dto) {

        String username = dto.getUsername().trim();

        String email = dto.getEmail().trim()
                .toLowerCase(Locale.ROOT);

        validarUsername(username);
        validarPassword(dto.getPassword());
        validarRol(dto.getRol());

        if (usuarioRepository.existsByUsernameIgnoreCase(username)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El nombre de usuario ya existe"
            );
        }

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado"
            );
        }

        Usuario usuario = new Usuario();

        usuario.setUsername(username);

        usuario.setPassword(
                passwordEncoder.encode(dto.getPassword())
        );

        usuario.setEmail(email);
        usuario.setRol(dto.getRol());
        usuario.setActivo(true);

        return usuarioRepository.save(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios() {

        return usuarioRepository
                .findAllByActivoTrueOrderByIdAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuariosInactivos() {

        return usuarioRepository
                .findAllByActivoFalseOrderByIdAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public Usuario obtenerUsuario(Long id) {

        return usuarioRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario no encontrado"
                        ));
    }

    @Override
    @Transactional
    public Usuario actualizarUsuario(
            Long id,
            ActualizarUsuarioDTO dto) {

        bloquearCambios();

        Usuario usuario = obtenerUsuario(id);

        String nombre = dto.username().trim();

        String correo = dto.email().trim()
                .toLowerCase(Locale.ROOT);

        validarUsername(nombre);
        validarRol(dto.rol());

        if (dto.password() != null) {

            validarPassword(dto.password());
        }

        if (propia(usuario)
                && !usuario.getUsername().equals(nombre)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes cambiar tu propio nombre de acceso"
            );
        }

        if (usuario.getRol() != dto.rol()) {

            proteger(usuario);
        }

        boolean usernameExiste = usuarioRepository
                .findOptionalByUsernameIgnoreCase(nombre)
                .filter(u -> !u.getId().equals(id))
                .isPresent();

        boolean correoExiste = usuarioRepository
                .findOptionalByEmailIgnoreCase(correo)
                .filter(u -> !u.getId().equals(id))
                .isPresent();

        if (usernameExiste || correoExiste) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Usuario o correo ya registrado"
            );
        }

        if (!usuario.getUsername().equals(nombre)
                || usuario.getRol() != dto.rol()
                || dto.password() != null) {

            usuario.invalidarSesiones();
        }

        usuario.setUsername(nombre);
        usuario.setEmail(correo);
        usuario.setRol(dto.rol());

        if (dto.password() != null) {

            usuario.setPassword(
                    passwordEncoder.encode(dto.password())
            );
        }

        return usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void eliminarUsuario(Long id) {

        bloquearCambios();

        Usuario usuario = obtenerUsuario(id);

        proteger(usuario);

        if (usuario.isActivo()) {

            usuario.invalidarSesiones();
            usuario.setActivo(false);

            usuarioRepository.save(usuario);
        }
    }

    @Override
    @Transactional
    public Usuario reactivarUsuario(Long id) {

        bloquearCambios();

        Usuario usuario = obtenerUsuario(id);

        if (!usuario.isActivo()) {

            usuario.setActivo(true);
        }

        return usuarioRepository.save(usuario);
    }

    private void bloquearCambios() {

        usuarioRepository.bloquearUsuarios();
    }

    private boolean propia(Usuario usuario) {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        return authentication != null
                && authentication.isAuthenticated()
                && usuario.getUsername().equalsIgnoreCase(
                authentication.getName()
        );
    }

    private void proteger(Usuario usuario) {

        if (propia(usuario)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes desactivar o cambiar el rol de tu propia cuenta"
            );
        }

        if (usuario.isActivo()
                && usuario.getRol() == Rol.ADMIN
                && usuarioRepository
                .countByRolAndActivoTrue(Rol.ADMIN) <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Debe permanecer un administrador activo"
            );
        }
    }

    private void validarUsername(String username) {

        if (username.length() < 3
                || username.length() > 50) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El usuario debe tener entre 3 y 50 caracteres"
            );
        }
    }

    private void validarPassword(String password) {

        if (password == null
                || password.isBlank()
                || password.length() < 10
                || password.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña debe tener al menos 10 caracteres y no superar los 72 bytes"
            );
        }
    }

    private void validarRol(Rol rol) {

        if (rol == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol es obligatorio"
            );
        }
    }
}