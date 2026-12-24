package com.school.management.analytics.service;

import com.school.management.analytics.dto.AnalyticsResponse;
import com.school.management.analytics.dto.AnalyticsResponse.AttendanceMonth;
import com.school.management.analytics.dto.AnalyticsResponse.ExamResult;
import com.school.management.analytics.dto.AnalyticsResponse.FeeMonth;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Totals for the charts. The database counts, so we never load thousands of rows. Plain SQL: it only reads.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private record Year(Long id, String name) {
    }

    private final JdbcClient jdbcClient;

    public AnalyticsResponse ofCurrentYear(Long schoolId) {
        Year year = jdbcClient.sql("""
                        SELECT id, name FROM academic_year
                        WHERE school_id = :schoolId AND is_current AND NOT deleted
                        """)
                .param("schoolId", schoolId).query(Year.class).optional().orElse(null);
        if (year == null) {
            return new AnalyticsResponse(null, List.of(), List.of(), List.of());
        }
        return new AnalyticsResponse(year.name(),
                ask(ATTENDANCE, schoolId, year.id(), AttendanceMonth.class),
                ask(EXAMS, schoolId, year.id(), ExamResult.class),
                ask(FEES, schoolId, year.id(), FeeMonth.class));
    }

    private <T> List<T> ask(String sql, Long schoolId, Long yearId, Class<T> row) {
        return jdbcClient.sql(sql).param("schoolId", schoolId).param("yearId", yearId).query(row).list();
    }

    private static final String ATTENDANCE = """
            SELECT date_trunc('month', a.attendance_date)::date AS month,
                   round(100.0 * count(*) FILTER (WHERE a.status IN ('PRESENT', 'LATE')) / count(*), 1) AS percent,
                   count(*) AS marked_days
            FROM attendance a JOIN enrollment e ON e.id = a.enrollment_id
            WHERE a.school_id = :schoolId AND e.academic_year_id = :yearId AND NOT a.deleted AND NOT e.deleted
            GROUP BY 1 ORDER BY 1
            """;

    // First one row per student and exam, then the students per exam name.
    // A student counts when every subject has a mark, and passes when no subject is failed or absent.
    private static final String EXAMS = """
            SELECT exam_name, count(*) AS students, count(*) FILTER (WHERE failed = 0) AS passed
            FROM (SELECT x.name AS exam_name, x.start_date,
                         count(*) FILTER (WHERE m.id IS NULL) AS missing,
                         count(*) FILTER (WHERE m.absent OR m.marks_obtained < es.pass_marks) AS failed
                  FROM exam x
                  JOIN exam_subject es ON es.exam_id = x.id AND NOT es.deleted
                  JOIN enrollment e ON e.school_class_id = x.school_class_id
                       AND e.academic_year_id = x.academic_year_id AND NOT e.deleted
                  LEFT JOIN mark m ON m.exam_subject_id = es.id AND m.enrollment_id = e.id AND NOT m.deleted
                  WHERE x.school_id = :schoolId AND x.academic_year_id = :yearId AND NOT x.deleted
                  GROUP BY x.id, x.name, x.start_date, e.id) AS one_student
            WHERE missing = 0
            GROUP BY exam_name ORDER BY min(start_date)
            """;

    // a cancelled payment is a row with a minus amount, so it subtracts by itself
    private static final String FEES = """
            SELECT date_trunc('month', p.paid_on)::date AS month, sum(p.amount) AS collected
            FROM payment p JOIN fee_invoice i ON i.id = p.fee_invoice_id JOIN enrollment e ON e.id = i.enrollment_id
            WHERE p.school_id = :schoolId AND e.academic_year_id = :yearId AND NOT p.deleted AND NOT i.deleted
            GROUP BY 1 ORDER BY 1
            """;
}
