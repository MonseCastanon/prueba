package com.proyecto.servicios.repositorys.sf;

import com.proyecto.servicios.entity.sf.SesionActiva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SesionActivaRepository extends JpaRepository<SesionActiva, UUID> {

    Optional<SesionActiva> findByUsuarioIdAndActivaTrue(Long usuarioId);

    Optional<SesionActiva> findByTokenHashAndActivaTrue(String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE SesionActiva s SET s.activa = false WHERE s.usuarioId = :usuarioId AND s.activa = true")
    void deshabilitarSesionesPrevias(@Param("usuarioId") Long usuarioId);
}
