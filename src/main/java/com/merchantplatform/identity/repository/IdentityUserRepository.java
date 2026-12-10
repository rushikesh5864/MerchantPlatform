package com.merchantplatform.identity.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.identity.entity.IdentityUser;

public interface IdentityUserRepository extends JpaRepository<IdentityUser, Long> {

    Optional<IdentityUser> findByMobileNumber(String mobileNumber);

    boolean existsByMobileNumber(String mobileNumber);

    /** Emails are stored lower-case, so an exact match is a case-insensitive match. */
    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from IdentityUser user where user.id = :id")
    Optional<IdentityUser> findByIdForUpdate(@Param("id") Long id);
}
