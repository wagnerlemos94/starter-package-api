package br.com.digidatasistemas.starterPackage.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "mobile_session")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class Session {
    @Id
    @Column(name = "access_id")
    private UUID accessId;

    @JsonIgnore
    @Column(name = "refresh_hash", nullable = false, unique = true, length = 64)
    private String refreshHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "expires_at", nullable = false)
    private long expiresAt;
}
