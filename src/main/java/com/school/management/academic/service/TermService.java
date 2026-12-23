package com.school.management.academic.service;

import com.school.management.academic.dto.TermRequest;
import com.school.management.academic.dto.TermResponse;
import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.Term;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.TermRepository;
import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TermService {

    private final TermRepository termRepository;
    private final AcademicYearRepository academicYearRepository;

    @Transactional
    public TermResponse create(Long schoolId, Long yearId, TermRequest request) {
        AcademicYear year = findYear(schoolId, yearId);

        if (!request.endDate().isAfter(request.startDate())) {
            throw new BusinessRuleException("End date must be after start date");
        }
        if (request.startDate().isBefore(year.getStartDate())
                || request.endDate().isAfter(year.getEndDate())) {
            throw new BusinessRuleException("Term dates must be inside the academic year ("
                    + year.getStartDate() + " to " + year.getEndDate() + ")");
        }
        if (termRepository.existsByAcademicYearIdAndName(yearId, request.name())) {
            throw new DuplicateResourceException("Term already exists: " + request.name());
        }
        if (termRepository.overlapsExisting(yearId, request.startDate(), request.endDate())) {
            throw new BusinessRuleException("Term dates overlap another term in this year");
        }

        Term term = Term.builder()
                .school(year.getSchool())
                .academicYear(year)
                .name(request.name())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .build();
        return toResponse(termRepository.save(term));
    }

    public List<TermResponse> list(Long schoolId, Long yearId) {
        findYear(schoolId, yearId);   // makes sure the year belongs to this school
        return termRepository.findByAcademicYearIdOrderByStartDateAsc(yearId).stream()
                .map(this::toResponse)
                .toList();
    }

    private AcademicYear findYear(Long schoolId, Long yearId) {
        return academicYearRepository.findByIdAndSchoolId(yearId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", yearId));
    }

    private TermResponse toResponse(Term t) {
        return new TermResponse(t.getId(), t.getName(), t.getStartDate(), t.getEndDate(), t.getVersion());
    }
}
