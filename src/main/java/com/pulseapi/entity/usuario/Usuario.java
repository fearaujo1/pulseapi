package com.pulseapi.entity.usuario;

import com.pulseapi.entity.empresa.Empresa;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @ManyToOne
    @JoinColumn(name = "perfil_id", nullable = false)
    private Perfil perfil;

    @ManyToOne
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusUsuario status;

    @Column(name = "primeiro_acesso", nullable = false)
    private Boolean primeiroAcesso;

    /**
     * Identifica a conta administrativa criada durante o setup inicial.
     * Essa conta não pode ter seus dados, perfil ou status alterados.
     *
     * A coluna permanece nullable para permitir a atualização de bancos
     * existentes. Registros antigos com NULL são tratados como false.
     */
    @Builder.Default
    @Column(name = "usuario_sistema")
    private Boolean usuarioSistema = false;

    @Column(name = "data_cadastro")
    private LocalDateTime dataCadastro;

    @Column(name = "ultima_atualizacao")
    private LocalDateTime ultimaAtualizacao;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "usuario_turno",
            joinColumns = @JoinColumn(
                    name = "usuario_id"
            ),
            inverseJoinColumns = @JoinColumn(
                    name = "turno_id"
            ),
            uniqueConstraints = {
                    @UniqueConstraint(
                            columnNames = {
                                    "usuario_id",
                                    "turno_id"
                            }
                    )
            }
    )

    @Builder.Default
    private Set<Turno> turnos = new HashSet<>();

    @PrePersist
    public void prePersist() {
        this.dataCadastro = LocalDateTime.now();
        this.ultimaAtualizacao = LocalDateTime.now();

        if (this.status == null) {
            this.status = StatusUsuario.ATIVO;
        }

        if (this.primeiroAcesso == null) {
            this.primeiroAcesso = true;
        }

        if (this.usuarioSistema == null) {
            this.usuarioSistema = false;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.ultimaAtualizacao = LocalDateTime.now();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + this.perfil.getNome()));
    }

    @Override
    public String getPassword() {
        return this.senhaHash;
    }

    @Override
    public String getUsername() {
        return this.email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return this.status == StatusUsuario.ATIVO;
    }
}

