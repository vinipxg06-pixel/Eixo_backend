package com.example.eixo.usuarios.api.dto;

public record LoginResponse(
        String token,
        Long oficinaId
) {
}
