package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.MarcaRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.MarcaResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.Marca;
import br.com.marinize.gestaoestoqueveiculos.exception.RegraNegocioException;
import br.com.marinize.gestaoestoqueveiculos.exception.RecursoNaoEncontradoException;
import br.com.marinize.gestaoestoqueveiculos.repository.MarcaRepository;
import br.com.marinize.gestaoestoqueveiculos.repository.ModeloRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class MarcaService {
    private final MarcaRepository repository;
    private final ModeloRepository modeloRepository;
    private final AuditoriaService auditoriaService;
    public MarcaService(MarcaRepository repository, ModeloRepository modeloRepository, AuditoriaService auditoriaService) {
        this.repository = repository;
        this.modeloRepository = modeloRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<MarcaResponse> listar() {
        return repository.findAll().stream().map(this::paraResposta).toList();
    }
    @Transactional(readOnly = true)
    public MarcaResponse buscar(Long id) { return paraResposta(obterEntidade(id)); }
    public MarcaResponse criar(MarcaRequest request) {
        MarcaResponse criada = paraResposta(repository.save(new Marca(request.nome().trim())));
        auditoriaService.registrar("MARCA", criada.id(), "CRIADO", null, criada);
        return criada;
    }
    public MarcaResponse atualizar(Long id, MarcaRequest request) {
        Marca marca = obterEntidade(id);
        MarcaResponse antes = paraResposta(marca);
        marca.setNome(request.nome().trim());
        MarcaResponse atualizada = paraResposta(repository.save(marca));
        auditoriaService.registrar("MARCA", atualizada.id(), "ATUALIZADO", antes, atualizada);
        return atualizada;
    }
    public void excluir(Long id) {
        Marca marca = obterEntidade(id);
        if (modeloRepository.existsByMarca_Id(id)) {
            throw new RegraNegocioException("Não é possível excluir uma marca que ainda possui modelos cadastrados.");
        }
        MarcaResponse antes = paraResposta(marca);
        repository.delete(marca);
        auditoriaService.registrar("MARCA", id, "EXCLUIDO", antes, null);
    }
    private Marca obterEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Marca não encontrada: " + id));
    }
    private MarcaResponse paraResposta(Marca marca) { return new MarcaResponse(marca.getId(), marca.getNome()); }
}
