package com.loja.virtual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = false)
public record TokenDTO(
        String accessToken,
        String tokenType,
        long expiresIn,
        String role,
        Long clienteId
) {
    public TokenDTO(String accessToken, long expiresIn, String role, Long clienteId) {
        this(accessToken, "Bearer", expiresIn, role, clienteId);
    }
}
