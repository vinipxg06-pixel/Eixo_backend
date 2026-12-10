package com.example.eixo.seguranca;

import com.example.eixo.usuarios.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/** Gera o token entregue no login. */
@Service
public class TokenService {

    /** Nome do campo do token que guarda a oficina do usuário. */
    public static final String CLAIM_OFICINA = "oficinaId";

    private final JwtEncoder jwtEncoder;
    private final Duration validade;

    public TokenService(JwtEncoder jwtEncoder, @Value("${eixo.jwt.expiracao}") Duration validade) {
        this.jwtEncoder = jwtEncoder;
        this.validade = validade;
    }

    public String gerarToken(Usuario usuario) {
        Instant agora = Instant.now();
        JwtClaimsSet dados = JwtClaimsSet.builder()
                .subject(String.valueOf(usuario.getIdUsuario()))      // quem é o usuário
                .claim(CLAIM_OFICINA, usuario.getOficina().getOficinaId()) // de qual oficina ele é
                .issuedAt(agora)                                       // quando foi criado
                .expiresAt(agora.plus(validade))                       // quando deixa de valer
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, dados)).getTokenValue();
    }
}
