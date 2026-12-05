package br.com.marinize.gestaoestoqueveiculos.controller;

import br.com.marinize.gestaoestoqueveiculos.dto.AuditoriaResponse;
import br.com.marinize.gestaoestoqueveiculos.service.AuditoriaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private static final ZoneId ZONA_DADOS = ZoneId.systemDefault();

    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @GetMapping
    public Page<AuditoriaResponse> listar(
            @RequestParam(required = false) String entidade,
            @RequestParam(required = false) String acao,
            @RequestParam(required = false) String ator,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "50") int tamanho) {

        if (pagina < 0 || tamanho < 1 || tamanho > 100) {
            throw new IllegalArgumentException("Use página não negativa e tamanho entre 1 e 100.");
        }

        if (desde != null && ate != null && desde.isAfter(ate)) {
            throw new IllegalArgumentException("A data inicial não pode ser posterior à data final.");
        }

        Long desdeEpoch = desde == null
                ? null
                : desde.atStartOfDay(ZONA_DADOS).toInstant().toEpochMilli();

        Long ateEpochExclusivo = ate == null
                ? null
                : ate.plusDays(1).atStartOfDay(ZONA_DADOS).toInstant().toEpochMilli();

        return auditoriaService.listar(
                entidade,
                acao,
                ator,
                desdeEpoch,
                ateEpochExclusivo,
                PageRequest.of(
                        pagina,
                        tamanho,
                        Sort.by(Sort.Direction.DESC, "ocorridoEmEpochMs")));
    }
}