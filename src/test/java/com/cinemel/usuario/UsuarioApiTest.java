package com.cinemel.usuario;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** CRUD completo de usuários pela gestão e regras de proteção do administrador. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin@cinemel.com", roles = "ADMIN")
class UsuarioApiTest {

    @Autowired private MockMvc api;
    @Autowired private UsuarioRepository usuarios;

    @Test
    void crudCompletoDeUsuario() throws Exception {
        String email = "func-" + UUID.randomUUID() + "@cinemel.com";
        String location = api.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content(usuario("Funcionário", email, "Senha@123", "CLIENTE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.senhaHash").doesNotExist())
                .andReturn().getResponse().getHeader("Location");
        String recurso = URI.create(location).getPath();

        api.perform(get(recurso)).andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Funcionário"));
        String hashAntes = usuarios.findByEmail(email).orElseThrow().getSenhaHash();
        api.perform(put(recurso).contentType(MediaType.APPLICATION_JSON)
                        .content(usuario("Funcionária", email, "", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Funcionária"))
                .andExpect(jsonPath("$.papel").value("ADMIN"));
        // Senha vazia na atualização mantém a senha anterior.
        org.assertj.core.api.Assertions.assertThat(usuarios.findByEmail(email).orElseThrow().getSenhaHash())
                .isEqualTo(hashAntes);
        api.perform(delete(recurso)).andExpect(status().isNoContent());
        api.perform(get(recurso)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Usuário não encontrado."));
    }

    @Test
    void cadastroPelaGestaoExigeSenha() throws Exception {
        api.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content(usuario("Sem senha", "sem-senha-" + UUID.randomUUID() + "@cinemel.com", null, "CLIENTE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Informe uma senha para o novo usuário."));
    }

    @Test
    void naoPermiteRemoverOUltimoAdministrador() throws Exception {
        usuarios.findAll().stream()
                .filter(usuario -> usuario.getPapel() == Papel.ADMIN && !usuario.getEmail().equals("admin@cinemel.com"))
                .forEach(usuarios::delete);
        Long admin = usuarios.findByEmail("admin@cinemel.com").orElseThrow().getId();

        api.perform(delete("/usuarios/{id}", admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O sistema precisa de pelo menos um administrador."));
    }

    private String usuario(String nome, String email, String senha, String papel) {
        String campoSenha = senha == null ? "" : "\"senha\":\"" + senha + "\",";
        return """
                {"nome":"%s","email":"%s",%s"papel":"%s"}
                """.formatted(nome, email, campoSenha, papel);
    }
}
