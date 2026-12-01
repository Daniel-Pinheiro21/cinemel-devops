package com.cinemel.reserva;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReservaRepository extends JpaRepository<Reserva, UUID> {

    @Query("""
            select s.id as sessaoId, f.titulo as filme, sala.nome as sala, s.dataHora as dataHora,
                   a.fileira as fileira, a.numero as numero
            from Reserva r
            join r.sessao s join s.filme f join s.sala sala join r.assento a
            order by s.dataHora desc, s.id, a.fileira, a.numero
            """)
    List<Resumo> listarResumos();

    interface Resumo {
        Long getSessaoId();
        String getFilme();
        String getSala();
        LocalDateTime getDataHora();
        String getFileira();
        Integer getNumero();
    }

    boolean existsBySessaoIdAndAssentoId(Long sessaoId, Long assentoId);

    boolean existsBySessaoId(Long sessaoId);

    boolean existsByAssentoId(Long assentoId);

    @Query("select r.assento.id from Reserva r where r.sessao.id = :sessaoId")
    Set<Long> buscarAssentosReservados(Long sessaoId);
}
