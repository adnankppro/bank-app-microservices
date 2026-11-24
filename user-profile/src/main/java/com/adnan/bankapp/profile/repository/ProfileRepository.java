package com.adnan.bankapp.profile.repository;

import com.adnan.bankapp.profile.entity.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProfileRepository extends JpaRepository<Profile, Long>, JpaSpecificationExecutor<Profile> {

    boolean existsByEmailOrId( String email, Long id);

    @Query("SELECT p.name FROM Profile p where p.id = :id")
    Optional<String> getNameById(@Param("id") Long id);
}
