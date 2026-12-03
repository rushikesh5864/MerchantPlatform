package com.merchantplatform.identity.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.identity.entity.IdentityRole;

public interface IdentityRoleRepository extends JpaRepository<IdentityRole, Long> {

    Optional<IdentityRole> findByCodeAndStatus(String code, RecordStatus status);

    List<IdentityRole> findByCodeIn(Collection<String> codes);
}
