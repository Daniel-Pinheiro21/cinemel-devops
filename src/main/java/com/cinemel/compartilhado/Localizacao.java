package com.cinemel.compartilhado;

import java.net.URI;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Monta o cabeçalho Location (URI do recurso recém-criado) a partir da requisição atual. */
public final class Localizacao {

    private Localizacao() {
    }

    public static URI doRecurso(Object id) {
        return ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri();
    }
}
