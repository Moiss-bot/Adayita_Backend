package com.adayita.auth.dto;

import com.adayita.auth.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActualizarUsuarioDTO(

        @NotBlank(message = "El usuario es obligatorio")
        @Size(min = 3, max = 50)
        String username,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es válido")
        @Size(max = 120)
        String email,

        @NotNull(message = "El rol es obligatorio")
        Rol rol,

        @Size(min = 10, max = 72)
        String password

) {}