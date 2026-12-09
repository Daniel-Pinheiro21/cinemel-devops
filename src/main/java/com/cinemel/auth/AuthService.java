package com.cinemel.auth;

import com.cinemel.auth.AuthDtos.LoginRequest;
import com.cinemel.auth.AuthDtos.RegistroRequest;
import com.cinemel.auth.AuthDtos.TokenResponse;
import com.cinemel.seguranca.TokenService;
import com.cinemel.seguranca.TokenService.TokenEmitido;
import com.cinemel.usuario.Papel;
import com.cinemel.usuario.Usuario;
import com.cinemel.usuario.UsuarioResponse;
import com.cinemel.usuario.UsuarioService;
import org.springframework.stereotype.Service;

/** Casos de uso de autenticação: entrar e criar conta de cliente. */
@Service
public class AuthService {

    private final UsuarioService usuarioService;
    private final TokenService tokenService;

    public AuthService(UsuarioService usuarioService, TokenService tokenService) {
        this.usuarioService = usuarioService;
        this.tokenService = tokenService;
    }

    public TokenResponse entrar(LoginRequest request) {
        return token(usuarioService.autenticar(request.email(), request.senha()));
    }

    /** O cadastro público sempre cria um CLIENTE; administradores são criados pela gestão. */
    public TokenResponse registrar(RegistroRequest request) {
        return token(usuarioService.cadastrar(request.nome(), request.email(), request.senha(), Papel.CLIENTE));
    }

    private TokenResponse token(Usuario usuario) {
        TokenEmitido emitido = tokenService.emitir(usuario);
        return new TokenResponse(emitido.token(), "Bearer", emitido.expiraEm(), UsuarioResponse.de(usuario));
    }
}
