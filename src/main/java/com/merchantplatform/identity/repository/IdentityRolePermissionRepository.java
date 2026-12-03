package com.merchantplatform.identity.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.identity.entity.IdentityRolePermission;
import com.merchantplatform.identity.entity.RolePermissionId;

public interface IdentityRolePermissionRepository extends JpaRepository<IdentityRolePermission, RolePermissionId> {

    /** ACTIVE permission codes granted by an ACTIVE role (used for merchant-scoped roles). */
    @Query("""
            select p.code
              from IdentityRolePermission rp
              join IdentityRole r on r.id = rp.id.roleId
              join IdentityPermission p on p.id = rp.id.permissionId
             where r.code = :roleCode
               and r.status = com.merchantplatform.common.enums.RecordStatus.ACTIVE
               and p.status = com.merchantplatform.common.enums.RecordStatus.ACTIVE
            """)
    List<String> findActivePermissionCodesOfRole(@Param("roleCode") String roleCode);
}
