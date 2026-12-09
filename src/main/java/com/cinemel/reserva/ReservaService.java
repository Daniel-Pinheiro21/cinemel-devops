package com.cinemel.reserva;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.cinemel.compartilhado.ConflitoException;
import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import com.cinemel.reserva.ReservaDtos.Comprovante;
import com.cinemel.reserva.ReservaDtos.Lugar;
import com.cinemel.reserva.ReservaDtos.Pedido;
import com.cinemel.reserva.ReservaDtos.ReservaGestao;
import com.cinemel.sala.Assento;
import com.cinemel.sala.AssentoRepository;
import com.cinemel.sessao.Sessao;
import com.cinemel.sessao.SessaoRepository;
import com.cinemel.usuario.Usuario;
import com.cinemel.usuario.UsuarioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de negócio das reservas:
 * um assento só pode ser reservado uma vez por sessão, deve pertencer à sala da sessão
 * e cada reserva fica vinculada ao cliente autenticado.
 */
@Service
public class ReservaService {

    static final String SESSAO_INEXISTENTE = "Sessão inexistente.";
    static final String ASSENTO_FORA_DA_SALA = "Esse assento não pertence à sala da sessão.";
    static final String ASSENTO_OCUPADO = "Esse assento já foi reservado para esta sessão.";

    private final ReservaRepository reservas;
    private final SessaoRepository sessoes;
    private final AssentoRepository assentos;
    private final UsuarioService usuarios;

    public ReservaService(ReservaRepository reservas, SessaoRepository sessoes, AssentoRepository assentos,
            UsuarioService usuarios) {
        this.reservas = reservas;
        this.sessoes = sessoes;
        this.assentos = assentos;
        this.usuarios = usuarios;
    }

    /**
     * Reserva um lugar. A sessão é bloqueada (lock pessimista) durante a operação para que
     * duas compras simultâneas do mesmo assento não gerem duas reservas.
     */
    @Transactional
    public Comprovante reservar(Pedido pedido, String emailDoCliente) {
        Usuario cliente = usuarios.buscarAutenticado(emailDoCliente);
        Sessao sessao = sessoes.buscarParaAlteracao(pedido.sessaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(SESSAO_INEXISTENTE));
        Assento assento = assentos.buscarParaAlteracao(pedido.assentoId())
                .filter(lugar -> lugar.getSala().getId().equals(sessao.getSala().getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException(ASSENTO_FORA_DA_SALA));
        if (reservas.existsBySessaoIdAndAssentoId(sessao.getId(), assento.getId())) {
            throw new ConflitoException(ASSENTO_OCUPADO);
        }

        Reserva reserva = reservas.save(new Reserva(sessao, assento, cliente, pedido.metodoPagamento()));
        return new Comprovante(reserva.getCodigo(), sessao.getFilme().getTitulo(), sessao.getSala().getNome(),
                sessao.getDataHora(), assento.getFileira() + assento.getNumero(), pedido.metodoPagamento());
    }

    @Transactional(readOnly = true)
    public List<ReservaGestao> listarTodas() {
        return reservas.listarResumos().stream()
                .map(resumo -> new ReservaGestao(resumo.getSessaoId(), resumo.getAssentoId(),
                        resumo.getFilme(), resumo.getSala(), resumo.getDataHora(),
                        resumo.getFileira(), resumo.getNumero(), resumo.getMetodoPagamento(),
                        resumo.getCliente(), referencia(resumo.getCodigo())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Comprovante> listarDoCliente(String emailDoCliente) {
        return reservas.listarResumosDoCliente(emailDoCliente).stream()
                .map(resumo -> new Comprovante(resumo.getCodigo(), resumo.getFilme(), resumo.getSala(),
                        resumo.getDataHora(), resumo.getFileira() + resumo.getNumero(), resumo.getMetodoPagamento()))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean estaAtiva(UUID codigo) {
        return reservas.existsById(codigo);
    }

    @Transactional(readOnly = true)
    public List<Lugar> consultarDisponibilidade(Long sessaoId) {
        Sessao sessao = sessoes.findById(sessaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(SESSAO_INEXISTENTE));
        Set<Long> ocupados = reservas.buscarAssentosReservados(sessaoId);
        return assentos.findBySalaIdOrderByFileiraAscNumeroAsc(sessao.getSala().getId()).stream()
                .map(assento -> new Lugar(assento.getId(), assento.getFileira(), assento.getNumero(),
                        ocupados.contains(assento.getId())))
                .toList();
    }

    /**
     * Cancela uma reserva pela gestão. A referência é derivada do código do comprovante,
     * assim a lista da gestão não expõe o código que o cliente recebeu.
     */
    @Transactional
    public void cancelar(Long sessaoId, Long assentoId, UUID referencia) {
        if (sessoes.buscarParaAlteracao(sessaoId).isEmpty()) {
            throw new RecursoNaoEncontradoException(SESSAO_INEXISTENTE);
        }
        Reserva reserva = reservas.findBySessaoIdAndAssentoId(sessaoId, assentoId)
                .filter(encontrada -> referencia(encontrada.getCodigo()).equals(referencia))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Essa reserva não existe mais. Atualize a lista."));
        reservas.delete(reserva);
    }

    private UUID referencia(UUID codigo) {
        return UUID.nameUUIDFromBytes(codigo.toString().getBytes(StandardCharsets.UTF_8));
    }
}
