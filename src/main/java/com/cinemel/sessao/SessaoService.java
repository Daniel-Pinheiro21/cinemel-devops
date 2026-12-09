package com.cinemel.sessao;

import java.util.List;

import com.cinemel.catalogo.FilmeService;
import com.cinemel.compartilhado.ConflitoException;
import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import com.cinemel.reserva.ReservaRepository;
import com.cinemel.sala.SalaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de negócio da programação de sessões. */
@Service
public class SessaoService {

    static final String TEM_RESERVAS = "Esta sessão tem reservas vinculadas e não pode ser alterada ou excluída.";

    private final SessaoRepository sessaoRepository;
    private final FilmeService filmeService;
    private final SalaService salaService;
    private final ReservaRepository reservaRepository;

    public SessaoService(SessaoRepository sessaoRepository, FilmeService filmeService,
            SalaService salaService, ReservaRepository reservaRepository) {
        this.sessaoRepository = sessaoRepository;
        this.filmeService = filmeService;
        this.salaService = salaService;
        this.reservaRepository = reservaRepository;
    }

    @Transactional
    public Sessao criar(SessaoRequest request) {
        Sessao sessao = new Sessao();
        aplicar(request, sessao);
        return sessaoRepository.save(sessao);
    }

    @Transactional(readOnly = true)
    public List<Sessao> listar() {
        return sessaoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Sessao buscarPorId(Long id) {
        return sessaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sessão não encontrada."));
    }

    /** Sessões com reservas não podem mudar, para não invalidar os comprovantes emitidos. */
    @Transactional
    public Sessao atualizar(Long id, SessaoRequest request) {
        Sessao sessao = buscarParaAlteracao(id);
        garantirSemReservas(id);
        aplicar(request, sessao);
        return sessaoRepository.save(sessao);
    }

    @Transactional
    public void excluir(Long id) {
        buscarParaAlteracao(id);
        garantirSemReservas(id);
        sessaoRepository.deleteById(id);
    }

    private void aplicar(SessaoRequest request, Sessao sessao) {
        sessao.setFilme(filmeService.buscarPorId(request.filmeId()));
        sessao.setSala(salaService.buscarPorId(request.salaId()));
        sessao.setDataHora(request.dataHora());
        sessao.setFormato(request.formato());
        sessao.setAudio(request.audio());
        sessao.setPrecoBase(request.precoBase());
    }

    private Sessao buscarParaAlteracao(Long id) {
        return sessaoRepository.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sessão não encontrada."));
    }

    private void garantirSemReservas(Long id) {
        if (reservaRepository.existsBySessaoId(id)) {
            throw new ConflitoException(TEM_RESERVAS);
        }
    }
}
