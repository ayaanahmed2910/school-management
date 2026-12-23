package com.school.management.fee.service;

import com.school.management.fee.dto.FeeInvoiceResponse;
import com.school.management.fee.dto.GenerateInvoicesRequest;
import com.school.management.fee.dto.GenerateInvoicesResponse;

import java.util.List;

public interface FeeInvoiceService {

    GenerateInvoicesResponse generate(Long schoolId, GenerateInvoicesRequest request);

    // one student's bills, with paid / balance / status
    List<FeeInvoiceResponse> forStudent(Long schoolId, Long enrollmentId);

    // dues report: only bills that still have money owed
    List<FeeInvoiceResponse> dues(Long schoolId, Long termId, Long classId);
}
