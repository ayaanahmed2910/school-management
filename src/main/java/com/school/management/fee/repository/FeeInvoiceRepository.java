package com.school.management.fee.repository;

import com.school.management.fee.entity.FeeInvoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface FeeInvoiceRepository extends JpaRepository<FeeInvoice, Long> {

    // invoices that already exist for this term + class (to skip them)
    List<FeeInvoice> findByTermIdAndEnrollmentSchoolClassId(Long termId, Long schoolClassId);

    // one student's bills
    @EntityGraph(attributePaths = {"term", "enrollment", "enrollment.student", "enrollment.student.user"})
    List<FeeInvoice> findBySchoolIdAndEnrollmentIdOrderByDueDateAscFeeTypeAsc(Long schoolId, Long enrollmentId);

    // all bills of a class for a term (dues report)
    @EntityGraph(attributePaths = {"term", "enrollment", "enrollment.student", "enrollment.student.user"})
    List<FeeInvoice> findBySchoolIdAndTermIdAndEnrollmentSchoolClassIdOrderByEnrollmentRollNoAscFeeTypeAsc(
            Long schoolId, Long termId, Long schoolClassId);

    // a bill, but only if it belongs to the student who is logged in
    Optional<FeeInvoice> findByIdAndSchoolIdAndEnrollmentStudentUserId(Long id, Long schoolId, Long userId);

    // "SELECT ... FOR UPDATE": other cashiers wait until we finish
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FeeInvoice> findWithLockByIdAndSchoolId(Long id, Long schoolId);
}
