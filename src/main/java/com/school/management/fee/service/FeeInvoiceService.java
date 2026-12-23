package com.school.management.fee.service;

import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Term;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.TermRepository;
import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.fee.dto.FeeInvoiceResponse;
import com.school.management.fee.dto.GenerateInvoicesRequest;
import com.school.management.fee.dto.GenerateInvoicesResponse;
import com.school.management.fee.dto.InvoicePaid;
import com.school.management.fee.entity.FeeInvoice;
import com.school.management.fee.entity.FeeStructure;
import com.school.management.fee.repository.FeeInvoiceRepository;
import com.school.management.fee.repository.FeeStructureRepository;
import com.school.management.fee.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeeInvoiceService {

    private final FeeInvoiceRepository feeInvoiceRepository;
    private final FeeStructureRepository feeStructureRepository;
    private final PaymentRepository paymentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TermRepository termRepository;
    private final SchoolClassRepository schoolClassRepository;

    @Transactional
    public GenerateInvoicesResponse generate(Long schoolId, GenerateInvoicesRequest request) {
        Term term = termRepository.findByIdAndSchoolId(request.termId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Term", request.termId()));
        SchoolClass schoolClass = schoolClassRepository.findByIdAndSchoolId(request.schoolClassId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", request.schoolClassId()));
        Long yearId = term.getAcademicYear().getId();

        // Rule 1: the due date can't be before the term starts
        if (request.dueDate().isBefore(term.getStartDate())) {
            throw new BusinessRuleException("Due date cannot be before the term starts (" + term.getStartDate() + ")");
        }

        // Rule 2: there must be a price list for this class + year
        List<FeeStructure> fees = feeStructureRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByFeeTypeAsc(schoolId, schoolClass.getId(), yearId);
        if (fees.isEmpty()) {
            throw new BusinessRuleException("No fees are set for " + schoolClass.getName() + " in this year");
        }

        List<Enrollment> students = enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId, schoolClass.getId(), yearId);

        // load existing bills ONCE, as keys like "12|tuition"
        Set<String> alreadyBilled = feeInvoiceRepository
                .findByTermIdAndEnrollmentSchoolClassId(term.getId(), schoolClass.getId())
                .stream().map(i -> key(i.getEnrollment().getId(), i.getFeeType()))
                .collect(Collectors.toSet());

        List<FeeInvoice> newInvoices = new ArrayList<>();
        int skipped = 0;
        for (Enrollment student : students) {
            for (FeeStructure fee : fees) {
                if (alreadyBilled.contains(key(student.getId(), fee.getFeeType()))) {
                    skipped++;                       // pressed twice: don't bill again
                    continue;
                }
                newInvoices.add(FeeInvoice.builder()
                        .school(student.getSchool()).enrollment(student).term(term)
                        .feeType(fee.getFeeType())
                        .amount(fee.getAmountPerTerm())        // snapshot of today's price
                        .dueDate(request.dueDate()).build());
            }
        }
        feeInvoiceRepository.saveAll(newInvoices);
        return new GenerateInvoicesResponse(term.getName(), schoolClass.getName(), newInvoices.size(), skipped);
    }

    // one student's bills, with paid / balance / status
    public List<FeeInvoiceResponse> forStudent(Long schoolId, Long enrollmentId) {
        return withPayments(feeInvoiceRepository
                .findBySchoolIdAndEnrollmentIdOrderByDueDateAscFeeTypeAsc(schoolId, enrollmentId));
    }

    // dues report: only bills that still have money owed
    public List<FeeInvoiceResponse> dues(Long schoolId, Long termId, Long classId) {
        return withPayments(feeInvoiceRepository
                .findBySchoolIdAndTermIdAndEnrollmentSchoolClassIdOrderByEnrollmentRollNoAscFeeTypeAsc(schoolId, termId, classId))
                .stream()
                .filter(r -> r.balance().signum() > 0)          // balance > 0
                .toList();
    }

    // ONE query sums the payments of all these invoices
    private List<FeeInvoiceResponse> withPayments(List<FeeInvoice> invoices) {
        if (invoices.isEmpty()) {
            return List.of();
        }
        Map<Long, BigDecimal> paidByInvoice = paymentRepository
                .sumPaid(invoices.stream().map(FeeInvoice::getId).toList())
                .stream().collect(Collectors.toMap(InvoicePaid::getInvoiceId, InvoicePaid::getPaid));

        return invoices.stream()
                .map(i -> toResponse(i, paidByInvoice.getOrDefault(i.getId(), BigDecimal.ZERO)))
                .toList();
    }

    private String key(Long enrollmentId, String feeType) {
        return enrollmentId + "|" + feeType.toLowerCase();
    }

    private FeeInvoiceResponse toResponse(FeeInvoice i, BigDecimal paid) {
        Enrollment e = i.getEnrollment();
        BigDecimal balance = i.getAmount().subtract(paid);
        String status = balance.signum() == 0 ? "PAID" : (paid.signum() > 0 ? "PARTIAL" : "UNPAID");
        boolean overdue = balance.signum() > 0 && i.getDueDate().isBefore(LocalDate.now());

        return new FeeInvoiceResponse(i.getId(), e.getId(), e.getStudent().getUser().getFullName(), e.getRollNo(),
                i.getTerm().getId(), i.getTerm().getName(), i.getFeeType(),
                i.getAmount(), paid, balance, status, i.getDueDate(), overdue);
    }
}
