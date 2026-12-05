package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.ModeloRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.ModeloResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.Marca;
import br.com.marinize.gestaoestoqueveiculos.entity.Modelo;
import br.com.marinize.gestaoestoqueveiculos.exception.RegraNegocioException;
import br.com.marinize.gestaoestoqueveiculos.exception.RecursoNaoEncontradoException;
import br.com.marinize.gestaoestoqueveiculos.repository.MarcaRepository;
import br.com.marinize.gestaoestoqueveiculos.repository.ModeloRepository;
import br.com.marinize.gestaoestoqueveiculos.repository.VeiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class ModeloService {
    private final ModeloRepository modeloRepository;
    private final MarcaRepository marcaRepository;
    private final VeiculoRepository veiculoRepository;
    private final AuditoriaService auditoriaService;
    public ModeloService(ModeloRepository modeloRepository, MarcaRepository marcaRepository,
                         VeiculoRepository veiculoRepository, AuditoriaService auditoriaService) {
        this.modeloRepository = modeloRepository;
        this.marcaRepository = marcaRepository;
        this.veiculoRepository = veiculoRepository;
        this.auditoriaService = auditoriaService;
    }
    @Transactional(readOnly = true)
    public List<ModeloResponse> listar() { return modeloRepository.findAll().stream().map(this::paraResposta).toList(); }
    @Transactional(readOnly = true)
    public ModeloResponse buscar(Long id) { return paraResposta(obterModelo(id)); }
    public ModeloResponse criar(ModeloRequest request) {
        Marca marca = obterMarca(request.marcaId());
        ModeloResponse criado = paraResposta(modeloRepository.save(new Modelo(request.nome().trim(), marca)));
        auditoriaService.registrar("MODELO", criado.id(), "CRIADO", null, criado);
        return criado;
    }
    public ModeloResponse atualizar(Long id, ModeloRequest request) {
        Modelo modelo = obterModelo(id);
        ModeloResponse antes = paraResposta(modelo);
        modelo.setNome(request.nome().trim());
        modelo.setMarca(obterMarca(request.marcaId()));
        ModeloResponse atualizado = paraResposta(modeloRepository.save(modelo));
        auditoriaService.registrar("MODELO", atualizado.id(), "ATUALIZADO", antes, atualizado);
        return atualizado;
    }
    public void excluir(Long id) {
        Modelo modelo = obterModelo(id);
        if (veiculoRepository.existsByModelo_Id(id)) {
            throw new RegraNegocioException("Não é possível excluir um modelo que ainda possui veículos cadastrados.");
        }
        ModeloResponse antes = paraResposta(modelo);
        modeloRepository.delete(modelo);
        auditoriaService.registrar("MODELO", id, "EXCLUIDO", antes, null);
    }
    private Modelo obterModelo(Long id) {
        return modeloRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Modelo não encontrado: " + id));
    }
    private Marca obterMarca(Long id) {
        return marcaRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Marca não encontrada: " + id));
    }
    private ModeloResponse paraResposta(Modelo modelo) {
        return new ModeloResponse(modelo.getId(), modelo.getNome(), modelo.getMarca().getId(), modelo.getMarca().getNome());
    }
}
