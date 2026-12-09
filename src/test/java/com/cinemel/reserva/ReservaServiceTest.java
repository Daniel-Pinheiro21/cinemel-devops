package com.cinemel.reserva;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import com.cinemel.catalogo.Filme;
import com.cinemel.compartilhado.ConflitoException;
import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import com.cinemel.reserva.ReservaDtos.Pedido;
import com.cinemel.sala.Assento;
import com.cinemel.sala.AssentoRepository;
import com.cinemel.sala.Sala;
import com.cinemel.sala.TipoAssento;
import com.cinemel.sessao.Audio;
import com.cinemel.sessao.Formato;
import com.cinemel.sessao.Sessao;
import com.cinemel.sessao.SessaoRepository;
import com.cinemel.usuario.Papel;
import com.cinemel.usuario.Usuario;
import com.cinemel.usuario.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Testes unitários das regras de reserva, sem banco de dados. */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    private static final String CLIENTE = "cliente@cinemel.com";

    @Mock private ReservaRepository reservas;
    @Mock private SessaoRepository sessoes;
    @Mock private AssentoRepository assentos;
    @Mock private UsuarioService usuarios;
    @InjectMocks private ReservaService reservaService;

    private Sala sala;
    private Sessao sessao;

    @BeforeEach
    void prepararSessao() {
        Filme filme = new Filme();
        filme.setTitulo("Filme de teste");
        sala = new Sala(1L, "Sala 1", 5, 5);
        sessao = new Sessao(10L, filme, sala, LocalDateTime.now().plusDays(1), Formato.DOIS_D,
                Audio.DUBLADO, BigDecimal.TEN);
        when(usuarios.buscarAutenticado(CLIENTE)).thenReturn(new Usuario("Cliente", CLIENTE, "hash", Papel.CLIENTE));
        when(sessoes.buscarParaAlteracao(10L)).thenReturn(Optional.of(sessao));
    }

    @Test
    void assentoJaReservadoNaSessaoGeraConflitoENaoSalva() {
        when(assentos.buscarParaAlteracao(20L))
                .thenReturn(Optional.of(new Assento(20L, sala, "A", 1, TipoAssento.NORMAL)));
        when(reservas.existsBySessaoIdAndAssentoId(10L, 20L)).thenReturn(true);

        assertThatThrownBy(() -> reservaService.reservar(new Pedido(10L, 20L, null), CLIENTE))
                .isInstanceOf(ConflitoException.class)
                .hasMessage(ReservaService.ASSENTO_OCUPADO);
        verify(reservas, never()).save(any());
    }

    @Test
    void assentoDeOutraSalaNaoPodeSerReservado() {
        Sala outraSala = new Sala(2L, "Sala 2", 5, 5);
        when(assentos.buscarParaAlteracao(30L))
                .thenReturn(Optional.of(new Assento(30L, outraSala, "A", 1, TipoAssento.NORMAL)));

        assertThatThrownBy(() -> reservaService.reservar(new Pedido(10L, 30L, null), CLIENTE))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage(ReservaService.ASSENTO_FORA_DA_SALA);
        verify(reservas, never()).save(any());
    }

    @Test
    void reservaValidaGeraComprovanteComAssentoEPagamento() {
        when(assentos.buscarParaAlteracao(20L))
                .thenReturn(Optional.of(new Assento(20L, sala, "B", 3, TipoAssento.NORMAL)));
        when(reservas.save(any(Reserva.class))).thenAnswer(chamada -> chamada.getArgument(0));

        var comprovante = reservaService.reservar(new Pedido(10L, 20L, PagamentoSimulado.Metodo.PIX), CLIENTE);

        assertThat(comprovante.assento()).isEqualTo("B3");
        assertThat(comprovante.filme()).isEqualTo("Filme de teste");
        assertThat(comprovante.metodoPagamento()).isEqualTo(PagamentoSimulado.Metodo.PIX);
    }
}
