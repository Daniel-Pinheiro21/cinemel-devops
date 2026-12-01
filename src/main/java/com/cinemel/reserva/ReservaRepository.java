package com.cinemel.reserva;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReservaRepository extends JpaRepository<Reserva, UUID> {

    @Query("""
            select r.codigo as codigo, s.id as sessaoId, f.titulo as filme, sala.nome as sala, s.dataHora as dataHora,
                   a.id as assentoId, a.fileira as fileira, a.numero as numero, r.pagamento.metodo as metodoPagamento
            from Reserva r
            join r.sessao s join s.filme f join s.sala sala join r.assento a
            order by s.dataHora desc, s.id, a.fileira, a.numero
            """)
    List<Resumo> listarResumos();

    interface Resumo {
        UUID getCodigo();
        Long getSessaoId();
        Long getAssentoId();
        String getFilme();
        String getSala();
        LocalDateTime getDataHora();
        String getFileira();
        Integer getNumero();
        PagamentoSimulado.Metodo getMetodoPagamento();
    }

    Optional<Reserva> findBySessaoIdAndAssentoId(Long sessaoId, Long assentoId);

    boolean existsBySessaoIdAndAssentoId(Long sessaoId, Long assentoId);

    boolean existsBySessaoId(Long sessaoId);

    boolean existsByAssentoId(Long assentoId);

    @Query("select r.assento.id from Reserva r where r.sessao.id = :sessaoId")
    Set<Long> buscarAssentosReservados(Long sessaoId);
}
