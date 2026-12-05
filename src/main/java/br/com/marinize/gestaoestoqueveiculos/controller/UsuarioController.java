package br.com.marinize.gestaoestoqueveiculos.controller;

import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioCriacaoRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioPerfisRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioResponse;
import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioSenhaRequest;
import br.com.marinize.gestaoestoqueveiculos.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioCriacaoRequest request) {
        return usuarioService.criar(request);
    }

    @PutMapping("/{id}/perfis")
    public UsuarioResponse alterarPerfis(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioPerfisRequest request) {
        return usuarioService.alterarPerfis(id, request);
    }

    @PatchMapping("/{id}/status")
    public UsuarioResponse alterarStatus(
            @PathVariable Long id,
            @RequestParam boolean ativo) {
        return usuarioService.alterarStatus(id, ativo);
    }

    @PostMapping("/{id}/redefinir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void redefinirSenha(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioSenhaRequest request) {
        usuarioService.redefinirSenha(id, request);
    }
}