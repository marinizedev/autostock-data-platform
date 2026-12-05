package br.com.marinize.gestaoestoqueveiculos.security;

import br.com.marinize.gestaoestoqueveiculos.controller.VeiculoController;
import br.com.marinize.gestaoestoqueveiculos.service.VeiculoService;
import br.com.marinize.gestaoestoqueveiculos.service.VendaService;
import br.com.marinize.gestaoestoqueveiculos.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = VeiculoController.class)
@Import({SecurityConfig.class, AdminUserConfig.class})
class AnalistaAcessoOperacionalTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VeiculoService veiculoService;

    @MockitoBean
    private VendaService vendaService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    void analistaPodeConsultarListaDeVeiculos() throws Exception {
        mockMvc.perform(get("/api/veiculos")
                        .with(user("analista1").roles("ANALISTA")))
                .andExpect(status().isOk());
    }

    @Test
    void analistaNaoPodeConsultarMovimentacoesOperacionais() throws Exception {
        mockMvc.perform(get("/api/veiculos/10/movimentacoes")
                        .with(user("analista1").roles("ANALISTA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeConsultarVendaDetalhadaDoVeiculo() throws Exception {
        mockMvc.perform(get("/api/veiculos/10/venda")
                        .with(user("analista1").roles("ANALISTA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeCriarVeiculo() throws Exception {
        mockMvc.perform(post("/api/veiculos")
                        .with(user("analista1").roles("ANALISTA"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(corpoVeiculoValido()))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeAlterarVeiculo() throws Exception {
        mockMvc.perform(put("/api/veiculos/10")
                        .with(user("analista1").roles("ANALISTA"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(corpoVeiculoValido()))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeExcluirVeiculo() throws Exception {
        mockMvc.perform(delete("/api/veiculos/10")
                        .with(user("analista1").roles("ANALISTA"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeRegistrarVenda() throws Exception {
        mockMvc.perform(post("/api/veiculos/10/venda")
                        .with(user("analista1").roles("ANALISTA"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(corpoVendaValido()))
                .andExpect(status().isForbidden());
    }

    @Test
    void visitanteNaoPodeConsultarEstoqueInterno() throws Exception {
        mockMvc.perform(get("/api/veiculos"))
                .andExpect(status().isUnauthorized());
    }

    private String corpoVeiculoValido() {
        return """
            {
              "modeloId": 1,
              "tipo": "SUV",
              "anoFabricacao": 2023,
              "cor": "Preto",
              "preco": 89900.00,
              "quilometragem": 25000,
              "status": "DISPONIVEL",
              "dataEntradaEstoque": "2026-11-27",
              "motivoStatus": null
            }
            """;
    }

    private String corpoVendaValido() {
        return """
            {
              "clienteNome": "Cliente de teste",
              "valorFinal": 85000.00,
              "dataVenda": "2026-11-27",
              "formaPagamento": "PIX",
              "observacao": "Teste automatizado"
            }
            """;
    }
}