package com.example.eixo.usuarios.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @Email
        @NotBlank(message = "O email e obrigatorio")
        @Size(max = 100, message = "O email pode ter no maximo 100 caracteres")
        String email,
        @NotBlank(message = "Senha e obrigatoria")
        @Size(max = 72, message = "A senha pode ter no maximo 72 caracteres")
        String senha

) {

}
