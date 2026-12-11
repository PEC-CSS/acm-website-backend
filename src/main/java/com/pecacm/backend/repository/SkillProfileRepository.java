package com.pecacm.backend.repository;

import com.pecacm.backend.entities.SkillProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SkillProfileRepository extends JpaRepository<SkillProfile, Integer>, JpaSpecificationExecutor<SkillProfile> {

    @Query("SELECT sp FROM SkillProfile sp JOIN FETCH sp.user WHERE sp.user.id = :userId")
    Optional<SkillProfile> findWithUserByUserId(@Param("userId") Integer userId);

    @Query("SELECT sp FROM SkillProfile sp JOIN FETCH sp.user WHERE sp.user.email = :email")
    Optional<SkillProfile> findWithUserByUserEmail(@Param("email") String email);
}
