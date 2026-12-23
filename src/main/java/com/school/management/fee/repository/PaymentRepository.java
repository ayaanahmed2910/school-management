package com.school.management.fee.repository;

import com.school.management.fee.dto.InvoicePaid;
import com.school.management.fee.entity.Payment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // total paid on ONE invoice (reversals are negative, so they subtract by themselves)
    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.feeInvoice.id = :invoiceId")
    BigDecimal paidSoFar(Long invoiceId);

    // total paid on MANY invoices at once (for lists)
    @Query("""
            select p.feeInvoice.id as invoiceId, sum(p.amount) as paid
            from Payment p
            where p.feeInvoice.id in :invoiceIds
            group by p.feeInvoice.id
            """)
    List<InvoicePaid> sumPaid(Collection<Long> invoiceIds);

    boolean existsByReversalOfId(Long paymentId);

    @EntityGraph(attributePaths = {"feeInvoice", "receivedBy"})
    Optional<Payment> findByIdAndSchoolId(Long id, Long schoolId);

    @EntityGraph(attributePaths = {"receivedBy", "reversalOf"})
    List<Payment> findBySchoolIdAndFeeInvoiceIdOrderByIdAsc(Long schoolId, Long feeInvoiceId);
}
