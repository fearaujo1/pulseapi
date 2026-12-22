package com.pulseapi.service;

import com.pulseapi.dto.ocorrencia.OcorrenciaRequestDTO;
import com.pulseapi.dto.ocorrencia.OcorrenciaResponseDTO;
import com.pulseapi.dto.ocorrencia.OcorrenciaStatusDTO;
import com.pulseapi.entity.equipamento.Equipamento;
import com.pulseapi.entity.ocorrencia.Ocorrencia;
import com.pulseapi.entity.ocorrencia.StatusOcorrencia;
import com.pulseapi.entity.usuario.Usuario;
import com.pulseapi.exception.BusinessException;
import com.pulseapi.exception.ResourceNotFoundException;
import com.pulseapi.event.OcorrenciaAtualizadaEvent;
import com.pulseapi.repository.EquipamentoRepository;
import com.pulseapi.repository.OcorrenciaRepository;
import com.pulseapi.repository.UsuarioRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;
import com.pulseapi.entity.ocorrencia.OrigemOcorrencia;
import com.pulseapi.entity.ocorrencia.TipoOcorrencia;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OcorrenciaService {

    private final OcorrenciaRepository ocorrenciaRepository;
    private final EquipamentoRepository equipamentoRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final UsuarioRepository usuarioRepository;
    private final InicioParadaValidator inicioParadaValidator;

    public OcorrenciaService(OcorrenciaRepository ocorrenciaRepository,
                             EquipamentoRepository equipamentoRepository,
                             ApplicationEventPublisher eventPublisher,
                             UsuarioRepository usuarioRepository,
                             InicioParadaValidator inicioParadaValidator) {
        this.ocorrenciaRepository = ocorrenciaRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.eventPublisher = eventPublisher;
        this.usuarioRepository = usuarioRepository;
        this.inicioParadaValidator = inicioParadaValidator;
    }

    @Transactional
    public OcorrenciaResponseDTO registrarOcorrencia(OcorrenciaRequestDTO dto, Usuario usuarioAutenticado) {
        Usuario usuario = carregarUsuarioComTurnos(usuarioAutenticado);

        inicioParadaValidator.validar(dto.getDetectadoEm(), usuario);

        Equipamento equipamento = equipamentoRepository.findById(dto.getEquipamentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipamento não encontrado com ID: " + dto.getEquipamentoId()));

        Ocorrencia ocorrencia = Ocorrencia.builder()
                .titulo(dto.getTitulo())
                .descricao(dto.getDescricao())
                .tipo(dto.getTipo())
                .status(StatusOcorrencia.ABERTA)
                .equipamento(equipamento)
                .origem(OrigemOcorrencia.MANUAL)
                .detectadoEm(dto.getDetectadoEm())
                .registradoPor(usuario)
                .build();

        Ocorrencia salva = ocorrenciaRepository.save(ocorrencia);

        publicarAtualizacao("OCORRENCIA_CRIADA", salva.getId());

        return toResponseDTO(salva);
    }

    public List<OcorrenciaResponseDTO> listarTodos() {
        return ocorrenciaRepository.findAll()
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    public OcorrenciaResponseDTO buscarPorId(Long id) {
        Ocorrencia ocorrencia = ocorrenciaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ocorrência não encontrada com ID: " + id));

        return toResponseDTO(ocorrencia);
    }

    public List<OcorrenciaResponseDTO> listarPorEquipamento(Long equipamentoId) {
        if (!equipamentoRepository.existsById(equipamentoId)) {
            throw new ResourceNotFoundException("Equipamento não encontrado com ID: " + equipamentoId);
        }

        return ocorrenciaRepository.findByEquipamentoId(equipamentoId)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Transactional
    public OcorrenciaResponseDTO atualizar(Long id, OcorrenciaRequestDTO dto, Usuario usuarioAutenticado) {
        Ocorrencia ocorrencia = ocorrenciaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ocorrência não encontrada com ID: " + id));

        Equipamento equipamento = equipamentoRepository.findById(dto.getEquipamentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipamento não encontrado com ID: " + dto.getEquipamentoId()));

        ocorrencia.setTitulo(dto.getTitulo());
        ocorrencia.setDescricao(dto.getDescricao());
        ocorrencia.setTipo(dto.getTipo());
        ocorrencia.setEquipamento(equipamento);

        /*
         * Só o início de paradas manuais pode ser editado. Em ocorrências
         * automáticas, detectadoEm vem do equipamento e é preservado.
         */
        if (dto.getDetectadoEm() != null && isManual(ocorrencia)) {
            inicioParadaValidator.validar(
                    dto.getDetectadoEm(),
                    carregarUsuarioComTurnos(usuarioAutenticado)
            );
            ocorrencia.setDetectadoEm(dto.getDetectadoEm());
        }

        Ocorrencia atualizada = ocorrenciaRepository.save(ocorrencia);

        publicarAtualizacao("OCORRENCIA_ATUALIZADA", atualizada.getId());

        return toResponseDTO(atualizada);
    }

    @Transactional
    public void deletar(Long id) {
        Ocorrencia ocorrencia = ocorrenciaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ocorrência não encontrada com ID: " + id));

        ocorrenciaRepository.delete(ocorrencia);

        publicarAtualizacao("OCORRENCIA_EXCLUIDA", id);
    }


    @Transactional
    public OcorrenciaResponseDTO atualizarStatus(Long id, OcorrenciaStatusDTO dto) {
        Ocorrencia parada = ocorrenciaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ocorrência não encontrada com ID: " + id));

        parada.setStatus(dto.getStatus());

        Ocorrencia atualizada = ocorrenciaRepository.save(parada);

        publicarAtualizacao("OCORRENCIA_STATUS_ALTERADO", atualizada.getId());

        return toResponseDTO(atualizada);
    }

    private OcorrenciaResponseDTO toResponseDTO(Ocorrencia ocorrencia) {
        return new OcorrenciaResponseDTO(
                ocorrencia.getId(),
                ocorrencia.getTitulo(),
                ocorrencia.getDescricao(),
                ocorrencia.getTipo(),
                ocorrencia.getStatus(),
                ocorrencia.getEquipamento() != null ? ocorrencia.getEquipamento().getId() : null,
                ocorrencia.getEquipamento() != null ? ocorrencia.getEquipamento().getNome() : null,
                ocorrencia.getEquipamento() != null ? ocorrencia.getEquipamento().getCodigo() : null,
                ocorrencia.getOrigem(),
                ocorrencia.getDetectadoEm(),
                ocorrencia.getRegistradoPor() != null ? ocorrencia.getRegistradoPor().getNome() : null
        );
    }

    private boolean isManual(Ocorrencia ocorrencia) {
        return ocorrencia.getOrigem() == null
                || ocorrencia.getOrigem() == OrigemOcorrencia.MANUAL;
    }

    private Usuario carregarUsuarioComTurnos(Usuario usuarioAutenticado) {
        if (usuarioAutenticado == null) {
            throw new BusinessException("Usuário autenticado não identificado.");
        }

        return usuarioRepository.findComTurnosByEmail(usuarioAutenticado.getEmail())
                .orElseThrow(() -> new BusinessException("Usuário autenticado não encontrado."));
    }

    @Transactional
    public Ocorrencia registrarPerdaConexao(
            Equipamento equipamento,
            Long producaoId,
            LocalDateTime detectadoEm
    ) {
        String descricao =
                "A conexão com o equipamento "
                        + equipamento.getNome()
                        + " foi perdida durante a execução da produção "
                        + producaoId
                        + ". A produção foi pausada automaticamente.";

        Ocorrencia ocorrencia =
                Ocorrencia.builder()
                        .titulo("Perda de conexão com equipamento")
                        .descricao(descricao)
                        .tipo(TipoOcorrencia.FALHA_EQUIPAMENTO)
                        .status(StatusOcorrencia.ABERTA)
                        .equipamento(equipamento)
                        .origem(OrigemOcorrencia.SISTEMA)
                        .detectadoEm(detectadoEm)
                        .build();

        Ocorrencia salva = ocorrenciaRepository.save(ocorrencia);

        publicarAtualizacao("OCORRENCIA_CRIADA", salva.getId());

        return salva;
    }

    private void publicarAtualizacao(
            String tipo,
            Long ocorrenciaId
    ) {
        eventPublisher.publishEvent(
                OcorrenciaAtualizadaEvent.criar(
                        tipo,
                        ocorrenciaId
                )
        );
    }
}
