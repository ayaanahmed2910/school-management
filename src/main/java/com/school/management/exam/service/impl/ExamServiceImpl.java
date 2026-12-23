package com.school.management.exam.service.impl;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.exam.dto.ExamRequest;
import com.school.management.exam.dto.ExamResponse;
import com.school.management.exam.entity.Exam;
import com.school.management.exam.mapper.ExamMapper;
import com.school.management.exam.repository.ExamRepository;
import com.school.management.exam.service.ExamService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExamServiceImpl implements ExamService {

    private final ExamRepository examRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SubjectRepository subjectRepository;

    @Override
    @Transactional
    public ExamResponse create(Long schoolId, ExamRequest request) {
        SchoolClass schoolClass = schoolClassRepository.findByIdAndSchoolId(request.schoolClassId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", request.schoolClassId()));
        AcademicYear year = academicYearRepository.findByIdAndSchoolId(request.academicYearId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", request.academicYearId()));
        String name = request.name().trim();

        // Rule 1: the exam must start inside the academic year
        if (request.startDate().isBefore(year.getStartDate()) || request.startDate().isAfter(year.getEndDate())) {
            throw new BusinessRuleException("Start date is outside academic year " + year.getName());
        }
        // Rule 2: exam names are unique per class per year
        if (examRepository.existsBySchoolClassIdAndAcademicYearIdAndNameIgnoreCase(schoolClass.getId(), year.getId(), name)) {
            throw new DuplicateResourceException(schoolClass.getName() + " already has an exam named " + name);
        }

        Exam exam = Exam.builder().school(schoolClass.getSchool()).schoolClass(schoolClass)
                .academicYear(year).name(name).startDate(request.startDate()).build();

        Set<Long> seen = new HashSet<>();
        for (ExamRequest.SubjectLine line : request.subjects()) {
            // Rule 3: no subject twice
            if (!seen.add(line.subjectId())) {
                throw new BusinessRuleException("Subject " + line.subjectId() + " is listed twice");
            }
            // Rule 4: pass marks <= max marks  (compareTo, because BigDecimal has no > sign)
            if (line.passMarks().compareTo(line.maxMarks()) > 0) {
                throw new BusinessRuleException("Pass marks cannot be more than max marks");
            }
            Subject subject = subjectRepository.findByIdAndSchoolId(line.subjectId(), schoolId)
                    .orElseThrow(() -> new ResourceNotFoundException("Subject", line.subjectId()));
            exam.addSubject(subject, line.maxMarks(), line.passMarks());
        }

        return ExamMapper.toResponse(examRepository.save(exam));   // cascade saves the subjects too
    }

    @Override
    public List<ExamResponse> list(Long schoolId, Long classId, Long yearId) {
        return examRepository.findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByStartDateAsc(schoolId, classId, yearId)
                .stream().map(ExamMapper::toResponse).toList();
    }

    @Override
    public ExamResponse get(Long schoolId, Long examId) {
        return examRepository.findByIdAndSchoolId(examId, schoolId)
                .map(ExamMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", examId));
    }
}
