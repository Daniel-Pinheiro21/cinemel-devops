package com.cinemel.usuario;

import java.util.List;
import java.util.Locale;

import com.cinemel.compartilhado.ConflitoException;
import com.cinemel.compartilhado.RecursoNaoEncontradoException;
import com.cinemel.compartilhado.RegraNegocioException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de negócio de usuários: cadastro, credenciais e perfis de acesso. */
@Service
public class UsuarioService {

    static final String EMAIL_EM_USO = "Já existe um usuário cadastrado com esse e-mail.";
    static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";
    static final String ULTIMO_ADMIN = "O sistema precisa de pelo menos um administrador.";
    static final String SESSAO_INVALIDA = "Sua sessão não é mais válida. Faça login novamente.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario cadastrar(String nome, String email, String senha, Papel papel) {
        if (senha == null || senha.isBlank()) {
            throw new RegraNegocioException("Informe uma senha para o novo usuário.");
        }
        String emailNormalizado = normalizar(email);
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new ConflitoException(EMAIL_EM_USO);
        }
        return usuarioRepository.saveAndFlush(
                new Usuario(nome.trim(), emailNormalizado, passwordEncoder.encode(senha), papel));
    }

    /** Confere e-mail e senha. A mensagem é sempre a mesma para não revelar quais e-mails existem. */
    @Transactional(readOnly = true)
    public Usuario autenticar(String email, String senha) {
        return usuarioRepository.findByEmail(normalizar(email))
                .filter(usuario -> passwordEncoder.matches(senha, usuario.getSenhaHash()))
                .orElseThrow(() -> new BadCredentialsException(CREDENCIAIS_INVALIDAS));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(normalizar(email))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    /** Usuário dono do token. Se ele foi excluído depois do login, a sessão deixa de valer (HTTP 401). */
    @Transactional(readOnly = true)
    public Usuario buscarAutenticado(String email) {
        return usuarioRepository.findByEmail(normalizar(email))
                .orElseThrow(() -> new InsufficientAuthenticationException(SESSAO_INVALIDA));
    }

    @Transactional
    public Usuario atualizar(Long id, UsuarioRequest request) {
        Usuario usuario = buscarPorId(id);
        String email = normalizar(request.email());
        if (usuarioRepository.existsByEmailAndIdNot(email, id)) {
            throw new ConflitoException(EMAIL_EM_USO);
        }
        if (usuario.getPapel() == Papel.ADMIN && request.papel() != Papel.ADMIN) {
            garantirOutroAdmin();
        }
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setPapel(request.papel());
        if (request.senha() != null && !request.senha().isBlank()) {
            usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        }
        return usuarioRepository.saveAndFlush(usuario);
    }

    /** Usuários com reservas não podem ser excluídos (o banco recusa e a API responde 409). */
    @Transactional
    public void excluir(Long id) {
        Usuario usuario = buscarPorId(id);
        if (usuario.getPapel() == Papel.ADMIN) {
            garantirOutroAdmin();
        }
        usuarioRepository.delete(usuario);
        usuarioRepository.flush();
    }

    private void garantirOutroAdmin() {
        if (usuarioRepository.countByPapel(Papel.ADMIN) <= 1) {
            throw new ConflitoException(ULTIMO_ADMIN);
        }
    }

    private String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
