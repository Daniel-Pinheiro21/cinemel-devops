package com.cinemel.sala;

import java.util.List;

import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de negócio das salas de exibição. */
@Service
public class SalaService {

    private final SalaRepository salaRepository;

    public SalaService(SalaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Transactional
    public Sala criar(SalaRequest request) {
        Sala sala = new Sala();
        request.aplicarEm(sala);
        return salaRepository.save(sala);
    }

    @Transactional(readOnly = true)
    public List<Sala> listar() {
        return salaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Sala buscarPorId(Long id) {
        return salaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala não encontrada."));
    }

    @Transactional
    public Sala atualizar(Long id, SalaRequest request) {
        Sala sala = buscarPorId(id);
        request.aplicarEm(sala);
        return salaRepository.save(sala);
    }

    /** Salas com assentos ou sessões não podem ser excluídas (o banco recusa e a API responde 409). */
    @Transactional
    public void excluir(Long id) {
        if (!salaRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Sala não encontrada.");
        }
        salaRepository.deleteById(id);
        salaRepository.flush();
    }
}
