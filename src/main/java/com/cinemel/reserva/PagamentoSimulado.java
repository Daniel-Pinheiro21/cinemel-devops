package com.cinemel.reserva;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class PagamentoSimulado {

    public enum Metodo { PIX, CREDITO, DEBITO, BOLETO }

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pagamento_simulado", length = 16)
    private Metodo metodo;

    protected PagamentoSimulado() {
    }

    PagamentoSimulado(Metodo metodo) {
        this.metodo = metodo;
    }
}
