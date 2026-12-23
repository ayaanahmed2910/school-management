package com.school.management.academic.repository;

import com.school.management.academic.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findBySchoolIdOrderByNameAsc(Long schoolId);

    Optional<Subject> findByIdAndSchoolId(Long id, Long schoolId);

    boolean existsBySchoolIdAndCode(Long schoolId, String code);
}
