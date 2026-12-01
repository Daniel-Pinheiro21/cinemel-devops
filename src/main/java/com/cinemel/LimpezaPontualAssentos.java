package com.cinemel;

import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
@Profile("render")
@ConditionalOnProperty(name = "RENDER_SERVICE_ID", havingValue = "srv-dc3qjd7f3r2c739daq7g")
class LimpezaPontualAssentos {

    @Bean
    ApplicationRunner limparReservasEAssentosDaDemonstracao(JdbcTemplate banco, TransactionTemplate transacoes) {
        return args -> transacoes.executeWithoutResult(transacao -> {
            banco.execute("""
                    create table if not exists cinemel_operacao_administrativa (
                        operacao varchar(100) primary key
                    )
                    """);
            int primeiraExecucao = banco.update("""
                    insert into cinemel_operacao_administrativa (operacao)
                    values ('limpeza_assentos_2026_12_01') on conflict do nothing
                    """);
            if (primeiraExecucao == 0) {
                return;
            }

            banco.execute("lock table assento, reserva in exclusive mode");
            int reservasRemovidas = banco.update("delete from reserva");
            int assentosRemovidos = banco.update("delete from assento");
            LoggerFactory.getLogger(LimpezaPontualAssentos.class)
                    .info("Limpeza pontual: {} reservas e {} assentos removidos.", reservasRemovidas, assentosRemovidos);
        });
    }
}
