package com.cinemel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin@cinemel.com", roles = "ADMIN")
class FluxosCineMelApiTest {

    private static final String FILME = """
            {"titulo":"Filme de teste","status":"EM_CARTAZ"}
            """;
    private static final String SALA = """
            {"nome":"Sala de teste","totalFileiras":4,"assentosPorFileira":8}
            """;

    @Autowired
    private MockMvc api;

    @ParameterizedTest
    @ValueSource(strings = {"/filmes", "/salas", "/assentos", "/sessoes"})
    void listaConsultaAtualizaEExcluiRegistro(String rota) throws Exception {
        String sala = rota.equals("/assentos") || rota.equals("/sessoes") ? criar("/salas", SALA) : "";
        String filme = rota.equals("/sessoes") ? criar("/filmes", FILME) : "";
        String original;
        String alterado;
        String campo;
        Object valor;
        switch (rota) {
            case "/filmes" -> {
                original = FILME;
                alterado = FILME.replace("Filme de teste", "Filme atualizado");
                campo = "titulo";
                valor = "Filme atualizado";
            }
            case "/salas" -> {
                original = SALA;
                alterado = SALA.replace("Sala de teste", "Sala atualizada");
                campo = "nome";
                valor = "Sala atualizada";
            }
            case "/assentos" -> {
                original = assento(id(sala), 1);
                alterado = assento(id(sala), 2);
                campo = "numero";
                valor = 2;
            }
            case "/sessoes" -> {
                original = sessao(id(filme), id(sala), "DUBLADO");
                alterado = sessao(id(filme), id(sala), "LEGENDADO");
                campo = "audio";
                valor = "LEGENDADO";
            }
            default -> throw new IllegalArgumentException(rota);
        }

        String registro = criar(rota, original);
        api.perform(get(rota)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(Math.toIntExact(id(registro)))));
        api.perform(get(registro)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id(registro)));
        api.perform(put(registro).contentType(MediaType.APPLICATION_JSON).content(alterado))
                .andExpect(status().isOk()).andExpect(jsonPath("$." + campo).value(valor));
        api.perform(get(registro)).andExpect(jsonPath("$." + campo).value(valor));
        api.perform(delete(registro)).andExpect(status().isNoContent());
        api.perform(get(registro)).andExpect(status().isNotFound());
        api.perform(put(registro).contentType(MediaType.APPLICATION_JSON).content(alterado))
                .andExpect(status().isNotFound());
        api.perform(delete(registro)).andExpect(status().isNotFound());
    }

    @Test
    void cadastroDeAssentoComSalaInexistenteRetorna404() throws Exception {
        api.perform(post("/assentos").contentType(MediaType.APPLICATION_JSON)
                .content(assento(-1, 1))).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{}", "{\"sessaoId\":1}", "{\"assentoId\":1}"})
    void reservaComJsonInvalidoOuSemIdentificadoresRetorna400(String corpo) throws Exception {
        api.perform(post("/reservas").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void disponibilidadeDeSessaoInexistenteRetorna404() throws Exception {
        api.perform(get("/reservas/disponibilidade/-1")).andExpect(status().isNotFound());
    }

    @Test
    void duasTentativasConcorrentesGeramSomenteUmaReserva() throws Exception {
        long filme = id(criar("/filmes", FILME));
        long sala = id(criar("/salas", SALA));
        long lugar = id(criar("/assentos", assento(sala, 1)));
        long sessao = id(criar("/sessoes", sessao(filme, sala, "DUBLADO")));
        String pedido = """
                {"sessaoId":%d,"assentoId":%d}
                """.formatted(sessao, lugar);
        CyclicBarrier inicio = new CyclicBarrier(2);
        Callable<Integer> reservar = () -> {
            inicio.await(5, TimeUnit.SECONDS);
            // Cada thread envia o próprio usuário: o contexto de segurança do teste é por thread.
            return api.perform(post("/reservas").with(user("admin@cinemel.com").roles("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON).content(pedido))
                    .andReturn().getResponse().getStatus();
        };

        var executor = Executors.newFixedThreadPool(2);
        try {
            var primeira = executor.submit(reservar);
            var segunda = executor.submit(reservar);
            assertThat(List.of(primeira.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        } finally {
            executor.shutdownNow();
        }
        api.perform(get("/reservas/disponibilidade/{id}", sessao))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].reservado").value(true));
    }

    @Test
    void siteGestaoEContratoOpenApiSaoServidos() throws Exception {
        api.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
        api.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cinemel-cliente.js")));
        api.perform(get("/gestao.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cadastrar assento")));
        api.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/sessoes'].post.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/assentos'].post.responses['409']").exists());
    }

    private String criar(String rota, String corpo) throws Exception {
        String location = api.perform(post(rota).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
        assertThat(location).isNotBlank();
        return URI.create(location).getPath();
    }

    private long id(String caminho) {
        return Long.parseLong(caminho.substring(caminho.lastIndexOf('/') + 1));
    }

    private String assento(long sala, int numero) {
        return """
                {"salaId":%d,"fileira":"A","numero":%d,"tipo":"NORMAL"}
                """.formatted(sala, numero);
    }

    private String sessao(long filme, long sala, String audio) {
        return """
                {"filmeId":%d,"salaId":%d,"dataHora":"%s","formato":"DOIS_D","audio":"%s","precoBase":20}
                """.formatted(filme, sala, LocalDateTime.now().plusDays(2).withNano(0), audio);
    }
}
