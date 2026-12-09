package com.cinemel.usuario;

/** Perfil de acesso do usuário. */
public enum Papel {
    /** Gerencia o cinema: filmes, salas, assentos, sessões, reservas e usuários. */
    ADMIN,
    /** Consulta a programação e faz reservas em seu nome. */
    CLIENTE
}
