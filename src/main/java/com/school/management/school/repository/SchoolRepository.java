package com.school.management.school.repository;

import com.school.management.school.entity.School;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolRepository extends JpaRepository<School, Long> {

    boolean existsByCode(String code);
}
