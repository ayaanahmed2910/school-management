package com.school.management.fee.service;

import com.school.management.fee.dto.FeeAmountUpdateRequest;
import com.school.management.fee.dto.FeeStructureRequest;
import com.school.management.fee.dto.FeeStructureResponse;

import java.util.List;

public interface FeeStructureService {

    FeeStructureResponse create(Long schoolId, FeeStructureRequest request);

    List<FeeStructureResponse> list(Long schoolId, Long classId, Long yearId);

    // new price applies to FUTURE invoices only (old invoices keep their own copy)
    FeeStructureResponse updateAmount(Long schoolId, Long id, FeeAmountUpdateRequest request);
}
