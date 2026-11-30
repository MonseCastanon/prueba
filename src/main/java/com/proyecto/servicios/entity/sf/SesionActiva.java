package com.proyecto.servicios.entity.sf;

import com.proyecto.servicios.enums.Plataforma;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sesiones_activas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SesionActiva {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "usuario_id", nullable = false, updatable = false)
    private Long usuarioId;

    @Column(name = "token_hash", nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "plataforma", nullable = false, updatable = false, length = 10)
    private Plataforma plataforma;

    @Column(name = "dispositivo_info", length = 255)
    private String dispositivoInfo;

    @Column(name = "ip_origen", length = 45)
    private String ipOrigen;

    @Column(name = "activa", nullable = false)
    private boolean activa;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_ultima_actividad", nullable = false)
    private Instant fechaUltimaActividad;
}
