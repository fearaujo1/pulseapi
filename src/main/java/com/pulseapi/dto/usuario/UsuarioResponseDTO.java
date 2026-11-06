package com.pulseapi.dto.usuario;

import com.pulseapi.entity.usuario.StatusUsuario;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
@AllArgsConstructor
public class UsuarioResponseDTO {

    private Long id;
    private String nome;
    private String email;
    private String telefone;

    private String perfil;
    private Long perfilId;

    private StatusUsuario status;

    private Long empresaId;
    private String empresaNome;

    private Set<UsuarioTurnoResponseDTO> turnos;

    private LocalDateTime dataCadastro;
    private LocalDateTime ultimaAtualizacao;

    private Boolean usuarioSistema;
}
