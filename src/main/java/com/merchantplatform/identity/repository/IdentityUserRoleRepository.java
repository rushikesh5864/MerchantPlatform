package com.merchantplatform.identity.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.identity.entity.IdentityUserRole;
import com.merchantplatform.identity.entity.UserRoleId;

public interface IdentityUserRoleRepository extends JpaRepository<IdentityUserRole, UserRoleId> {

    /** Codes of the user's ACTIVE global roles. */
    @Query("""
            select r.code
              from IdentityUserRole ur
              join IdentityRole r on r.id = ur.id.roleId
             where ur.id.userId = :userId
               and r.status = com.merchantplatform.common.enums.RecordStatus.ACTIVE
             order by r.code
            """)
    List<String> findActiveRoleCodes(@Param("userId") Long userId);

    /** Codes of the ACTIVE permissions granted through the user's ACTIVE global roles. */
    @Query("""
            select distinct p.code
              from IdentityUserRole ur
              join IdentityRole r on r.id = ur.id.roleId
              join IdentityRolePermission rp on rp.id.roleId = r.id
              join IdentityPermission p on p.id = rp.id.permissionId
             where ur.id.userId = :userId
               and r.status = com.merchantplatform.common.enums.RecordStatus.ACTIVE
               and p.status = com.merchantplatform.common.enums.RecordStatus.ACTIVE
            """)
    List<String> findActivePermissionCodes(@Param("userId") Long userId);

    @Query("""
            select count(ur)
              from IdentityUserRole ur
              join IdentityRole r on r.id = ur.id.roleId
             where r.code = :roleCode
            """)
    long countUsersWithRole(@Param("roleCode") String roleCode);
}
