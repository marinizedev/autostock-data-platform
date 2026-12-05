package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.AuditoriaResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.AuditoriaEvento;
import br.com.marinize.gestaoestoqueveiculos.repository.AuditoriaEventoRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.time.Instant;

@Service
public class AuditoriaService {

    private final AuditoriaEventoRepository repository;
    private final JsonMapper jsonMapper;

    public AuditoriaService(AuditoriaEventoRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String entidade, Long registroId, String acao, Object antes, Object depois) {
        var evento = new AuditoriaEvento(
                entidade,
                registroId,
                acao,
                atorAtual(),
                paraJson(antes),
                paraJson(depois),
                System.currentTimeMillis());
        repository.save(evento);
    }

    @Transactional(readOnly = true)
        public Page<AuditoriaResponse> listar(Pageable pageable) {
            return listar(null, null, null, null, null, pageable);
        }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponse> listar(
            String entidade,
            String acao,
            String ator,
            Long desdeEpoch,
            Long ateEpochExclusivo,
            Pageable pageable) {

        String entidadeNormalizada = normalizarFiltroExato(entidade);
        String acaoNormalizada = normalizarFiltroExato(acao);
        String atorNormalizado = normalizarFiltroTexto(ator);

        if (desdeEpoch != null && ateEpochExclusivo != null
                && desdeEpoch >= ateEpochExclusivo) {
            throw new IllegalArgumentException("O período informado para a auditoria é inválido.");
        }

        return repository.pesquisar(
                        entidadeNormalizada,
                        acaoNormalizada,
                        atorNormalizado,
                        desdeEpoch,
                        ateEpochExclusivo,
                        pageable)
                .map(this::paraResposta);
    }

    private String normalizarFiltroExato(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizarFiltroTexto(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private AuditoriaResponse paraResposta(AuditoriaEvento evento) {
        return new AuditoriaResponse(
                evento.getId(),
                evento.getEntidade(),
                evento.getRegistroId(),
                evento.getAcao(),
                evento.getAtor(),
                evento.getAntesJson(),
                evento.getDepoisJson(),
                Instant.ofEpochMilli(evento.getOcorridoEmEpochMs())
        );
    }

    private String atorAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "sistema";
        }
        return authentication.getName();
    }

    private String paraJson(Object valor) {
        if (valor == null) return null;
        try {
            return jsonMapper.writeValueAsString(valor);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Não foi possível registrar o histórico da alteração.", ex);
        }
    }
}
