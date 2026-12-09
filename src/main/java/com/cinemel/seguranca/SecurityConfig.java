package com.cinemel.seguranca;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Segurança da API: autenticação stateless por token JWT (Bearer) e autorização por papel.
 *
 * <ul>
 *   <li>Público: páginas, documentação, login/cadastro e consultas (GET) da programação.</li>
 *   <li>Usuário logado (CLIENTE ou ADMIN): reservar e ver as próprias reservas.</li>
 *   <li>ADMIN: todo o resto (cadastros, gestão de reservas e de usuários).</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties({JwtPropriedades.class, AdminPropriedades.class})
public class SecurityConfig {

    static final String CLAIM_PAPEL = "papel";

    private static final String[] PAGINAS_E_ARQUIVOS = {
            "/", "/index.html", "/login.html", "/gestao.html", "/favicon.ico", "/*.css", "/*.js", "/*.png"};
    private static final String[] DOCUMENTACAO = {
            "/docs", "/docs/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**"};
    private static final String[] CONSULTAS_PUBLICAS = {
            "/filmes", "/filmes/*", "/salas", "/salas/*", "/assentos", "/assentos/*",
            "/sessoes", "/sessoes/*", "/reservas/disponibilidade/*", "/reservas/*/status"};

    @Bean
    SecurityFilterChain filtroDeSeguranca(HttpSecurity http, RespostasDeSeguranca respostas,
            JwtAuthenticationConverter conversorJwt) throws Exception {
        return http
                .csrf(csrf -> csrf.disable()) // API stateless com Bearer token: não usa cookies de sessão
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(regras -> regras
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, PAGINAS_E_ARQUIVOS).permitAll()
                        .requestMatchers(DOCUMENTACAO).permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/registrar").permitAll()
                        .requestMatchers(HttpMethod.GET, "/reservas/minhas", "/auth/me").authenticated()
                        .requestMatchers(HttpMethod.GET, CONSULTAS_PUBLICAS).permitAll()
                        .requestMatchers(HttpMethod.POST, "/reservas").authenticated()
                        .anyRequest().hasRole("ADMIN"))
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorJwt))
                        .authenticationEntryPoint(respostas)
                        .accessDeniedHandler(respostas))
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(respostas)
                        .accessDeniedHandler(respostas))
                .build();
    }

    /** BCrypt gera um hash com "sal" aleatório: a senha original nunca é armazenada. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    JwtEncoder jwtEncoder(JwtPropriedades propriedades) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave(propriedades)));
    }

    @Bean
    JwtDecoder jwtDecoder(JwtPropriedades propriedades) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chave(propriedades))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(TokenService.EMISSOR));
        return decoder;
    }

    /** Converte a claim "papel" do token na autoridade ROLE_ADMIN ou ROLE_CLIENTE. */
    @Bean
    JwtAuthenticationConverter conversorJwt() {
        JwtGrantedAuthoritiesConverter papeis = new JwtGrantedAuthoritiesConverter();
        papeis.setAuthoritiesClaimName(CLAIM_PAPEL);
        papeis.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(papeis);
        return conversor;
    }

    private SecretKey chave(JwtPropriedades propriedades) {
        return new SecretKeySpec(propriedades.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
