package br.com.marinize.gestaoestoqueveiculos.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/me")
public class UsuarioLogadoController {

    @GetMapping
    public Map<String, Object> usuarioAtual(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() 
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return Map.of(
                "autenticado", false,
                "roles", Collections.emptySet()
            );
        }

        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        return Map.of(
            "autenticado", true,
            "username", authentication.getName(),
            "roles", roles
        );
    }
}
