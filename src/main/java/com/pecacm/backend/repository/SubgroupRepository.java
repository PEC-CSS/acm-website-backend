package com.pecacm.backend.repository;

import com.pecacm.backend.entities.Subgroup;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubgroupRepository extends JpaRepository<Subgroup, Integer> {
    boolean existsByNameIgnoreCase(String name);
}
