package com.cinemel.seguranca;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.cinemel.usuario.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Emite tokens JWT assinados (HS256) para usuários autenticados. */
@Service
public class TokenService {

    static final String EMISSOR = "cinemel";

    private final JwtEncoder encoder;
    private final JwtPropriedades propriedades;

    public TokenService(JwtEncoder encoder, JwtPropriedades propriedades) {
        this.encoder = encoder;
        this.propriedades = propriedades;
    }

    public TokenEmitido emitir(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(propriedades.expiracaoMinutos(), ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .subject(usuario.getEmail())
                .claim("nome", usuario.getNome())
                .claim(SecurityConfig.CLAIM_PAPEL, usuario.getPapel().name())
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new TokenEmitido(token, expiraEm);
    }

    public record TokenEmitido(String token, Instant expiraEm) {
    }
}
