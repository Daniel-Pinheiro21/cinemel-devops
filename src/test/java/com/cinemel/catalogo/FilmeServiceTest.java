package com.cinemel.catalogo;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Testes unitários da regra de negócio de filmes, com o repositório simulado (Mockito). */
@ExtendWith(MockitoExtension.class)
class FilmeServiceTest {

    @Mock
    private FilmeRepository filmeRepository;

    @InjectMocks
    private FilmeService filmeService;

    @Test
    void buscarPorId_quandoFilmeNaoExiste_lancaRecursoNaoEncontrado() {
        when(filmeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> filmeService.buscarPorId(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Filme não encontrado.");
    }

    @Test
    void excluir_quandoFilmeExiste_removeDoRepositorio() {
        when(filmeRepository.existsById(1L)).thenReturn(true);

        filmeService.excluir(1L);

        verify(filmeRepository).deleteById(1L);
    }

    @Test
    void excluir_quandoFilmeNaoExiste_naoRemoveNada() {
        when(filmeRepository.existsById(7L)).thenReturn(false);

        assertThatThrownBy(() -> filmeService.excluir(7L)).isInstanceOf(RecursoNaoEncontradoException.class);
        verify(filmeRepository, never()).deleteById(7L);
    }
}
