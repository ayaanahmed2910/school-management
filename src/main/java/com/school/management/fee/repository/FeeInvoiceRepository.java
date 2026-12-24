package com.school.management.fee.repository;

import com.school.management.fee.entity.FeeInvoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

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

    // a bill, but only if the logged-in user is this student, or a parent of this student
    @Query("""
            select i from FeeInvoice i join i.enrollment.student s
            where i.id = :id and i.school.id = :schoolId
              and (s.user.id = :userId
                   or exists (select 1 from ParentStudent link where link.student = s and link.parent.id = :userId))
            """)
    Optional<FeeInvoice> findBillToPay(Long id, Long schoolId, Long userId);

    // "SELECT ... FOR UPDATE": other cashiers wait until we finish
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FeeInvoice> findWithLockByIdAndSchoolId(Long id, Long schoolId);
}
