package com.cinemel.reserva;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.cinemel.catalogo.Filme;
import com.cinemel.catalogo.FilmeRepository;
import com.cinemel.catalogo.StatusFilme;
import com.cinemel.sala.Assento;
import com.cinemel.sala.AssentoRepository;
import com.cinemel.sala.Sala;
import com.cinemel.sala.SalaRepository;
import com.cinemel.sala.TipoAssento;
import com.cinemel.sessao.Audio;
import com.cinemel.sessao.Formato;
import com.cinemel.sessao.Sessao;
import com.cinemel.sessao.SessaoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin@cinemel.com", roles = "ADMIN")
class ReservaApiTest {

    @Autowired private MockMvc api;
    @Autowired private FilmeRepository filmes;
    @Autowired private SalaRepository salas;
    @Autowired private AssentoRepository assentos;
    @Autowired private SessaoRepository sessoes;

    @Test
    void reservaAssentoUmaVezPorSessaoEProtegeOsVinculos() throws Exception {
        Filme filme = new Filme();
        filme.setTitulo("Filme para reserva");
        filme.setStatus(StatusFilme.EM_CARTAZ);
        filmes.save(filme);

        Sala sala = salas.save(new Sala(null, "Sala da reserva", 4, 8));
        Sala outraSala = salas.save(new Sala(null, "Outra sala da reserva", 4, 8));
        Long lugar = assentos.save(new Assento(null, sala, "A", 1, TipoAssento.NORMAL)).getId();
        Long outroLugar = assentos.save(new Assento(null, outraSala, "A", 1, TipoAssento.NORMAL)).getId();
        LocalDateTime horario = LocalDateTime.now().plusDays(2).withNano(0);
        Long sessao = sessoes.save(new Sessao(null, filme, sala, horario,
                Formato.DOIS_D, Audio.LEGENDADO, BigDecimal.TEN)).getId();
        Long outraSessao = sessoes.save(new Sessao(null, filme, sala, horario.plusHours(3),
                Formato.DOIS_D, Audio.LEGENDADO, BigDecimal.TEN)).getId();

        reservar(sessao, outroLugar).andExpect(status().isNotFound());
        String comprovante = reservar(sessao, lugar).andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").isString())
                .andExpect(jsonPath("$.assento").value("A1"))
                .andReturn().getResponse().getContentAsString();
        String codigo = JsonPath.read(comprovante, "$.codigo");
        api.perform(get("/reservas/{codigo}/status", codigo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativa").value(true));
        reservar(sessao, lugar).andExpect(status().isConflict());
        String resumo = "$[?(@.sessaoId == " + sessao + ")]";
        api.perform(get("/reservas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(resumo + ".filme").value(org.hamcrest.Matchers.contains("Filme para reserva")))
                .andExpect(jsonPath(resumo + ".sala").value(org.hamcrest.Matchers.contains("Sala da reserva")))
                .andExpect(jsonPath(resumo + ".fileira").value(org.hamcrest.Matchers.contains("A")))
                .andExpect(jsonPath(resumo + ".numero").value(org.hamcrest.Matchers.contains(1)))
                .andExpect(jsonPath(resumo + ".dataHora").isNotEmpty())
                .andExpect(jsonPath(resumo + ".codigo").doesNotExist());
        api.perform(get("/reservas/disponibilidade/{id}", sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservado").value(true));
        api.perform(post("/reservas").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sessaoId": %d, "assentoId": %d, "metodoPagamento": "PIX"}
                        """.formatted(outraSessao, lugar)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.metodoPagamento").value("PIX"));

        api.perform(delete("/assentos/{id}", lugar)).andExpect(status().isConflict());
        api.perform(delete("/sessoes/{id}", sessao)).andExpect(status().isConflict());

        String lista = api.perform(get("/reservas")).andExpect(status().isOk())
                .andExpect(jsonPath(resumo + ".metodoPagamento", org.hamcrest.Matchers.contains(org.hamcrest.Matchers.nullValue())))
                .andExpect(jsonPath("$[?(@.sessaoId == " + outraSessao + ")].metodoPagamento",
                        org.hamcrest.Matchers.contains("PIX")))
                .andReturn().getResponse().getContentAsString();
        List<String> referencias = JsonPath.read(lista, resumo + ".referencia");
        String cancelar = "/reservas/" + sessao + "/" + lugar + "/" + referencias.get(0);
        api.perform(delete(cancelar)).andExpect(status().isNoContent());
        api.perform(get("/reservas/{codigo}/status", codigo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativa").value(false));
        api.perform(get("/reservas/disponibilidade/{id}", sessao))
                .andExpect(jsonPath("$[0].reservado").value(false));
        api.perform(get("/reservas/disponibilidade/{id}", outraSessao))
                .andExpect(jsonPath("$[0].reservado").value(true));
        reservar(sessao, lugar).andExpect(status().isCreated());
        api.perform(delete(cancelar)).andExpect(status().isNotFound());
        api.perform(get("/reservas/disponibilidade/{id}", sessao))
                .andExpect(jsonPath("$[0].reservado").value(true));
    }

    private ResultActions reservar(Long sessao, Long assento) throws Exception {
        return api.perform(post("/reservas").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sessaoId": %d, "assentoId": %d}
                        """.formatted(sessao, assento)));
    }
}
