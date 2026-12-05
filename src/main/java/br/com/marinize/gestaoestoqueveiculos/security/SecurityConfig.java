package br.com.marinize.gestaoestoqueveiculos.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // 1. Arquivos públicos e estáticos da vitrine
                .requestMatchers(
                    HttpMethod.GET,
                    "/",
                    "/index.html",
                    "/login.html",
                    "/login.js",
                    "/vitrine.js",
                    "/vitrine.css",
                    "/app.js",
                    "/styles.css",
                    "/visual-addon.css",
                    "/midnight-theme.css",
                    "/workspace-theme.css",
                    "/assets/**",
                    "/api/csrf",
                    "/api/me",
                    "/api/health"
                ).permitAll()

                .requestMatchers(HttpMethod.GET, "/gestao.html")
                    .hasAnyRole("ADMIN", "VENDEDOR", "ANALISTA")
                .requestMatchers(HttpMethod.GET, "/api/vitrine/**").permitAll()

                // Histórico detalhado contém dados internos e fica restrito a ADMIN
                .requestMatchers("/api/auditoria/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/veiculos/*/movimentacoes").hasAnyRole("ADMIN", "VENDEDOR")
                .requestMatchers(HttpMethod.GET, "/api/veiculos/*/venda").hasAnyRole("ADMIN", "VENDEDOR")
                .requestMatchers(HttpMethod.POST, "/api/veiculos/*/venda").hasAnyRole("ADMIN", "VENDEDOR")

                // 2. Dados completos do estoque só ficam disponíveis à equipe operacional.
                .requestMatchers(HttpMethod.GET, "/api/veiculos/**", "/api/marcas/**", "/api/modelos/**")
                    .hasAnyRole("ADMIN", "VENDEDOR", "ANALISTA")

                // 3. Modificações de dados: restritas a ADMIN (e VENDEDOR quando aplicável)
                .requestMatchers(HttpMethod.POST, "/api/veiculos/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/veiculos/**").hasAnyRole("ADMIN", "VENDEDOR")
                .requestMatchers(HttpMethod.DELETE, "/api/veiculos/**").hasRole("ADMIN")

                .requestMatchers(HttpMethod.POST, "/api/marcas/**", "/api/modelos/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/marcas/**", "/api/modelos/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/marcas/**", "/api/modelos/**").hasRole("ADMIN")
                
                .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                
                // 4. Qualquer outra requisição exige autenticação
                .anyRequest().authenticated()
            )

            // 5. Configuração do formulário de login
            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/gestao.html", true)
                .failureUrl("/login.html?error")
                .permitAll()
            )

            // 6. Logout
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/?logout")
                .permitAll()
            )

            // 7. Resposta JSON 401 para requisições de API não autorizadas
            .exceptionHandling(ex -> ex
                .defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                    PathPatternRequestMatcher.pathPattern("/api/**")
                )
            );

        return http.build();
    }
}
