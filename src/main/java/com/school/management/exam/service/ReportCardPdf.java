package com.school.management.exam.service;

import com.school.management.common.pdf.PdfPage;
import com.school.management.exam.dto.ReportCard;
import com.school.management.exam.dto.ReportCardLine;
import org.openpdf.text.pdf.PdfPTable;

// Draws a report card as a PDF. It calculates nothing: all numbers come from ReportCardService.
public class ReportCardPdf {

    private ReportCardPdf() {
    }

    public static byte[] make(String schoolName, ReportCard card) {
        PdfPage page = new PdfPage(schoolName, "Report card, " + card.examName() + ", " + card.academicYearName());
        page.facts("Student", card.studentName(), "Class", card.className(),
                "Roll no.", String.valueOf(card.rollNo()), "Admission number", card.admissionNo());

        PdfPTable table = page.table(new float[]{4, 2, 2, 1.5f, 2}, "Subject", "Marks", "Pass at", "Grade", "Result");
        for (ReportCardLine line : card.subjects()) {
            page.row(table, line.subjectName(),
                    (line.marksObtained() == null ? "-" : PdfPage.number(line.marksObtained())) + " / " + PdfPage.number(line.maxMarks()),
                    PdfPage.number(line.passMarks()),
                    line.grade() == null || line.absent() ? "-" : line.grade(),
                    capital(line.status()));
        }
        page.add(table);

        if ("INCOMPLETE".equals(card.result())) {
            page.text("The total and grade appear when all marks are entered.");
        } else {
            page.bold(PdfPage.number(card.percent()) + "%, grade " + card.grade() + ", " + capital(card.result()));
            page.text(PdfPage.number(card.totalObtained()) + " of " + PdfPage.number(card.totalMax()) + " marks");
        }
        if (card.remark() != null) {
            page.text("Principal's remark: " + card.remark());
        }
        return page.finish();
    }

    public static String fileName(ReportCard card) {
        return PdfPage.fileName("report card " + card.studentName() + " " + card.examName());
    }

    // "PASS" -> "Pass"
    private static String capital(String text) {
        return text.charAt(0) + text.substring(1).toLowerCase();
    }
}
