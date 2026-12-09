package com.cinemel.seguranca;

import com.cinemel.usuario.Papel;
import com.cinemel.usuario.UsuarioRepository;
import com.cinemel.usuario.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Garante que exista um administrador para acessar a gestão logo após a instalação. */
@Component
class AdminInicial implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AdminInicial.class);

    private final AdminPropriedades admin;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;

    AdminInicial(AdminPropriedades admin, UsuarioRepository usuarioRepository, UsuarioService usuarioService) {
        this.admin = admin;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (admin.email() == null || admin.senha() == null || usuarioRepository.countByPapel(Papel.ADMIN) > 0) {
            return;
        }
        usuarioService.cadastrar(admin.nome(), admin.email(), admin.senha(), Papel.ADMIN);
        LOG.info("Administrador inicial criado: {}", admin.email());
    }
}
