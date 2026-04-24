package com.loja.virtual.dto;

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
