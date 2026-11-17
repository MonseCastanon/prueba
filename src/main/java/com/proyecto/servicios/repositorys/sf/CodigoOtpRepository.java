package com.proyecto.servicios.repositorys.sf;

import com.proyecto.servicios.entity.sf.CodigoOtp;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CodigoOtpRepository extends JpaRepository<CodigoOtp, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CodigoOtp> findFirstByUsuarioIdAndUtilizadoFalseOrderByFechaCreacionDesc(Long usuarioId);

    Optional<CodigoOtp> findFirstByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE CodigoOtp c SET c.utilizado = true WHERE c.usuarioId = :usuarioId AND c.utilizado = false")
    int invalidarPendientes(@Param("usuarioId") Long usuarioId);
}
