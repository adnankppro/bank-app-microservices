package com.adnan.bankapp.authentication.repository;

import com.adnan.bankapp.authentication.entity.Credentials;
import com.bankapp.common.enums.UserStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<Credentials, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndStatus(String email, UserStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT c From Credentials c
    WHERE c.id = :id
    """)
    Optional<Credentials> getByIdForUpdate(@Param("id") Long id);

    Optional<Credentials> getByEmail(String email);

    Optional<Credentials> getByEmailAndStatus(String email, UserStatus status);

}
