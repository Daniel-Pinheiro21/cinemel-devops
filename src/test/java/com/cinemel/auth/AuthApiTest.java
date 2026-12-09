package com.cinemel.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.cinemel.usuario.Usuario;
import com.cinemel.usuario.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Fluxo completo de login com tokens JWT reais: autenticação, autorização por papel e erros. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiTest {

    private static final String ADMIN_EMAIL = "admin@cinemel.com";
    private static final String ADMIN_SENHA = "Admin@123";
    private static final String FILME = """
            {"titulo":"Filme protegido","status":"EM_CARTAZ"}
            """;

    @Autowired private MockMvc api;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void loginComCredenciaisValidasDevolveTokenEDadosDoUsuario() throws Exception {
        login(ADMIN_EMAIL, ADMIN_SENHA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEm").isNotEmpty())
                .andExpect(jsonPath("$.usuario.email").value(ADMIN_EMAIL))
                .andExpect(jsonPath("$.usuario.papel").value("ADMIN"))
                .andExpect(jsonPath("$.usuario.senha").doesNotExist())
                .andExpect(jsonPath("$.usuario.senhaHash").doesNotExist());
    }

    @Test
    void loginComSenhaErradaRetorna401ComMensagemGenerica() throws Exception {
        login(ADMIN_EMAIL, "senha-errada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos."));
        login("ninguem@cinemel.com", "qualquer")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos."));
    }

    @Test
    void cadastroComEmailJaUsadoRetorna409() throws Exception {
        String email = emailNovo();
        registrar(email).andExpect(status().isCreated());
        registrar(email.toUpperCase())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um usuário cadastrado com esse e-mail."));
    }

    @Test
    void cadastroComDadosInvalidosRetorna400ComOsCampos() throws Exception {
        api.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"","email":"nao-e-email","senha":"123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.email").value("Informe um e-mail válido."))
                .andExpect(jsonPath("$.campos.senha").value("A senha deve ter entre 6 e 72 caracteres."));
    }

    @Test
    void senhaEArmazenadaComoHashBCrypt() throws Exception {
        String email = emailNovo();
        registrar(email).andExpect(status().isCreated());

        Usuario salvo = usuarios.findByEmail(email).orElseThrow();
        assertThat(salvo.getSenhaHash()).isNotEqualTo("Senha@123").startsWith("$2");
        assertThat(passwordEncoder.matches("Senha@123", salvo.getSenhaHash())).isTrue();
    }

    @Test
    void operacaoDeGestaoSemTokenRetorna401() throws Exception {
        api.perform(post("/filmes").contentType(MediaType.APPLICATION_JSON).content(FILME))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Faça login para acessar este recurso."));
    }

    @Test
    void tokenAdulteradoRetorna401() throws Exception {
        String token = token(login(ADMIN_EMAIL, ADMIN_SENHA));
        api.perform(post("/filmes").header(HttpHeaders.AUTHORIZATION, "Bearer " + token + "x")
                        .contentType(MediaType.APPLICATION_JSON).content(FILME))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Token inválido ou expirado. Faça login novamente."));
    }

    @Test
    void clienteNaoPodeCadastrarFilmeMasAdminPode() throws Exception {
        String cliente = token(registrar(emailNovo()));
        api.perform(post("/filmes").header(HttpHeaders.AUTHORIZATION, "Bearer " + cliente)
                        .contentType(MediaType.APPLICATION_JSON).content(FILME))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso negado"));

        String admin = token(login(ADMIN_EMAIL, ADMIN_SENHA));
        api.perform(post("/filmes").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(FILME))
                .andExpect(status().isCreated());
    }

    @Test
    void consultasDaProgramacaoSaoPublicas() throws Exception {
        api.perform(get("/filmes")).andExpect(status().isOk());
        api.perform(get("/sessoes")).andExpect(status().isOk());
    }

    @Test
    void meDevolveOUsuarioDoTokenEClienteNaoVeAGestaoDeUsuarios() throws Exception {
        String email = emailNovo();
        String cliente = token(registrar(email));
        api.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.papel").value("CLIENTE"));
        api.perform(get("/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + cliente))
                .andExpect(status().isForbidden());

        String admin = token(login(ADMIN_EMAIL, ADMIN_SENHA));
        api.perform(get("/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem(email)))
                .andExpect(jsonPath("$[0].senhaHash").doesNotExist());
    }

    private ResultActions login(String email, String senha) throws Exception {
        return api.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","senha":"%s"}
                        """.formatted(email, senha)));
    }

    private ResultActions registrar(String email) throws Exception {
        return api.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome":"Cliente de teste","email":"%s","senha":"Senha@123"}
                        """.formatted(email)));
    }

    private String token(ResultActions resposta) throws Exception {
        return JsonPath.read(resposta.andReturn().getResponse().getContentAsString(), "$.token");
    }

    private String emailNovo() {
        return "cliente-" + UUID.randomUUID() + "@teste.com";
    }
}
