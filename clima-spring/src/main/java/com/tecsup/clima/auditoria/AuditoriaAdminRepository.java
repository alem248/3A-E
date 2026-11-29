package com.tecsup.clima.auditoria;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaAdminRepository extends JpaRepository<AuditoriaAdminEntity, Long> {

    List<AuditoriaAdminEntity> findTop100ByOrderByFechaDescIdDesc();
}
