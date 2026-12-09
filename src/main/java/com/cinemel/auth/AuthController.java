package com.cinemel.auth;

import com.cinemel.auth.AuthDtos.LoginRequest;
import com.cinemel.auth.AuthDtos.RegistroRequest;
import com.cinemel.auth.AuthDtos.TokenResponse;
import com.cinemel.usuario.UsuarioResponse;
import com.cinemel.usuario.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Login e cadastro. O token devolvido deve ser enviado no botão Authorize.")
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    public AuthController(AuthService authService, UsuarioService usuarioService) {
        this.authService = authService;
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Entrar com e-mail e senha", description = "Devolve um token JWT válido pelo tempo configurado.")
    @ApiResponse(responseCode = "200", description = "Login realizado")
    @ApiResponse(responseCode = "400", description = "Campos inválidos", content = @Content)
    @ApiResponse(responseCode = "401", description = "E-mail ou senha inválidos", content = @Content)
    @PostMapping("/login")
    public TokenResponse entrar(@Valid @RequestBody LoginRequest request) {
        return authService.entrar(request);
    }

    @Operation(summary = "Criar conta de cliente", description = "Cria um usuário CLIENTE e já devolve o token de acesso.")
    @ApiResponse(responseCode = "201", description = "Conta criada")
    @ApiResponse(responseCode = "400", description = "Campos inválidos", content = @Content)
    @ApiResponse(responseCode = "409", description = "E-mail já cadastrado", content = @Content)
    @PostMapping("/registrar")
    public ResponseEntity<TokenResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }

    @Operation(summary = "Dados do usuário logado", security = @SecurityRequirement(name = "bearer"))
    @ApiResponse(responseCode = "200", description = "Usuário autenticado")
    @ApiResponse(responseCode = "401", description = "Sem token ou token inválido", content = @Content)
    @GetMapping("/me")
    public UsuarioResponse eu(Authentication autenticacao) {
        return UsuarioResponse.de(usuarioService.buscarAutenticado(autenticacao.getName()));
    }
}
