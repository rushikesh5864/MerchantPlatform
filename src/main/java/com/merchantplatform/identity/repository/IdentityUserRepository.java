package com.merchantplatform.identity.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.identity.entity.IdentityUser;

public interface IdentityUserRepository extends JpaRepository<IdentityUser, Long> {

    Optional<IdentityUser> findByMobileNumber(String mobileNumber);

    boolean existsByMobileNumber(String mobileNumber);

    /** Emails are stored lower-case, so an exact match is a case-insensitive match. */
    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
