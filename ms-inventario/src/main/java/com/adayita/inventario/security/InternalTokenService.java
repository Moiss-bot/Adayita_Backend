package com.adayita.inventario.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class InternalTokenService {

    private final byte[] tokenConfigurado;

    public InternalTokenService(
            @Value("${inventario.internal.token}")
            String tokenConfigurado
    ) {

        if (tokenConfigurado == null
                || tokenConfigurado.isBlank()
                || tokenConfigurado.length() < 32) {

            throw new IllegalStateException(
                    "El token interno de inventario no está configurado correctamente"
            );
        }

        this.tokenConfigurado = tokenConfigurado.getBytes(
                StandardCharsets.UTF_8
        );
    }

    public boolean validar(String tokenRecibido) {

        if (tokenRecibido == null
                || tokenRecibido.isBlank()) {

            return false;
        }

        return MessageDigest.isEqual(
                tokenConfigurado,
                tokenRecibido.getBytes(StandardCharsets.UTF_8)
        );
    }
}