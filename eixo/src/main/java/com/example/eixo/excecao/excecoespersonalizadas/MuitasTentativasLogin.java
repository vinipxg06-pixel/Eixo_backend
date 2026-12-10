package com.example.eixo.excecao.excecoespersonalizadas;

public class MuitasTentativasLogin extends RuntimeException {
    public MuitasTentativasLogin(String message) {
        super(message);
    }
}
