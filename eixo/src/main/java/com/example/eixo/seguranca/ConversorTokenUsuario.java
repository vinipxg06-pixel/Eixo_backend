package com.example.eixo.seguranca;

import com.example.eixo.usuarios.model.UsuarioStatus;
import com.example.eixo.usuarios.repository.UsuarioRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

/**
 * Roda em toda requisição com token válido: confere no banco se o usuário ainda existe e está ativo.
 * Assim, inativar ou excluir um usuário corta o acesso na hora, mesmo com o token dentro da validade.
 */
public class ConversorTokenUsuario implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarioRepository;

    public ConversorTokenUsuario(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long usuarioId = Long.valueOf(jwt.getSubject());
        Number oficinaId = jwt.getClaim(TokenService.CLAIM_OFICINA);

        boolean ativo = usuarioRepository.findByIdUsuarioAndOficina_OficinaId(usuarioId, oficinaId.longValue())
                .map(usuario -> usuario.getUsuarioStatus() == UsuarioStatus.Ativo)
                .orElse(false);

        if (!ativo) {
            throw new DisabledException("Usuário inativo ou excluído"); // vira 401
        }
        return new JwtAuthenticationToken(jwt, List.of(), jwt.getSubject());
    }

}