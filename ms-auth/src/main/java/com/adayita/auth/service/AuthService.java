package com.adayita.auth.service;

import com.adayita.auth.dto.ActualizarUsuarioDTO;
import com.adayita.auth.dto.UsuarioDTO;
import com.adayita.auth.model.Usuario;

import java.util.List;

public interface AuthService {

    Usuario registrarUsuario(UsuarioDTO usuarioDTO);

    List<Usuario> listarUsuarios();

    List<Usuario> listarUsuariosInactivos();

    Usuario obtenerUsuario(Long id);

    Usuario actualizarUsuario(Long id, ActualizarUsuarioDTO dto);

    Usuario reactivarUsuario(Long id);

    void eliminarUsuario(Long id);
}