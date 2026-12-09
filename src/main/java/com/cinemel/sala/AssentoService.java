package com.cinemel.sala;

import java.util.List;
import java.util.Locale;

import com.cinemel.compartilhado.ConflitoException;
import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import com.cinemel.reserva.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de negócio dos assentos de cada sala. */
@Service
public class AssentoService {

    static final String TEM_RESERVAS = "Este assento tem reservas vinculadas e não pode ser alterado ou excluído.";

    private final AssentoRepository assentoRepository;
    private final SalaService salaService;
    private final ReservaRepository reservaRepository;

    public AssentoService(AssentoRepository assentoRepository, SalaService salaService,
            ReservaRepository reservaRepository) {
        this.assentoRepository = assentoRepository;
        this.salaService = salaService;
        this.reservaRepository = reservaRepository;
    }

    @Transactional
    public Assento criar(AssentoRequest request) {
        Sala sala = salaService.buscarPorId(request.salaId());
        return assentoRepository.saveAndFlush(
                new Assento(null, sala, normalizarFileira(request.fileira()), request.numero(), request.tipo()));
    }

    @Transactional(readOnly = true)
    public List<Assento> listar() {
        return assentoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Assento buscarPorId(Long id) {
        return assentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Assento não encontrado."));
    }

    /** Assentos já reservados não podem mudar de lugar, para não invalidar comprovantes. */
    @Transactional
    public Assento atualizar(Long id, AssentoRequest request) {
        Assento assento = buscarParaAlteracao(id);
        garantirSemReservas(id);
        assento.setSala(salaService.buscarPorId(request.salaId()));
        assento.setFileira(normalizarFileira(request.fileira()));
        assento.setNumero(request.numero());
        assento.setTipo(request.tipo());
        return assentoRepository.saveAndFlush(assento);
    }

    @Transactional
    public void excluir(Long id) {
        buscarParaAlteracao(id);
        garantirSemReservas(id);
        assentoRepository.deleteById(id);
    }

    private Assento buscarParaAlteracao(Long id) {
        return assentoRepository.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Assento não encontrado."));
    }

    private void garantirSemReservas(Long id) {
        if (reservaRepository.existsByAssentoId(id)) {
            throw new ConflitoException(TEM_RESERVAS);
        }
    }

    private String normalizarFileira(String fileira) {
        return fileira.trim().toUpperCase(Locale.ROOT);
    }
}
