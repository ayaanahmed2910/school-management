package com.school.management.fee.repository;

import com.school.management.fee.entity.PaymentOrder;
import com.school.management.fee.entity.PaymentOrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {

    // LOCK: if the same order is checked twice at the same moment, the second one waits.
    // startedBy = only the student who started the payment can use it.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PaymentOrder> findWithLockByIdAndSchoolIdAndStartedById(Long id, Long schoolId, Long userId);

    // payments of this bill that were started but not finished
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<PaymentOrder> findWithLockByFeeInvoiceIdAndStatusOrderByIdAsc(Long feeInvoiceId, PaymentOrderStatus status);
}
