package com.school.management.common.pdf;

import org.openpdf.text.*;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// One A4 page with the look of the school's papers. Used by the report card and the fee receipt.
//   PdfPage page = new PdfPage("Greenwood", "Fee receipt");  page.facts(...);  byte[] file = page.finish();
public class PdfPage {

    private static final Color INK = new Color(28, 35, 51);
    private static final Color GREY = new Color(91, 100, 120);
    private static final Color LINE = new Color(214, 218, 228);
    private static final Font NORMAL = new Font(Font.HELVETICA, 10.5f, Font.NORMAL, INK);
    private static final Font BOLD = new Font(Font.HELVETICA, 10.5f, Font.BOLD, INK);
    private static final Font SMALL = new Font(Font.HELVETICA, 9.5f, Font.NORMAL, GREY);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final ByteArrayOutputStream file = new ByteArrayOutputStream();
    private final Document document = new Document(PageSize.A4, 50, 50, 50, 50);

    public PdfPage(String schoolName, String title) {
        PdfWriter.getInstance(document, file);
        document.open();
        add(new Paragraph(schoolName, new Font(Font.HELVETICA, 18, Font.BOLD, INK)), 2);
        add(new Paragraph(title, SMALL), 16);
    }

    // label and value next to each other, two pairs in a row: facts("Student", "Asha", "Class", "Class 3")
    public void facts(String... labelsAndValues) {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        for (int i = 0; i < labelsAndValues.length; i += 2) {
            PdfPCell cell = new PdfPCell();
            cell.setBorder(Rectangle.NO_BORDER);
            cell.setPaddingBottom(8);
            cell.addElement(new Paragraph(labelsAndValues[i], SMALL));
            cell.addElement(new Paragraph(labelsAndValues[i + 1], BOLD));
            table.addCell(cell);
        }
        table.getDefaultCell().setBorder(Rectangle.NO_BORDER);      // the empty place at the end
        table.completeRow();
        table.setSpacingAfter(14);
        document.add(table);
    }

    public PdfPTable table(float[] widths, String... headings) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        table.setSpacingAfter(16);
        for (String heading : headings) {
            table.addCell(cell(heading, SMALL));
        }
        return table;
    }

    public void row(PdfPTable table, String... values) {
        for (String value : values) {
            table.addCell(cell(value, NORMAL));
        }
    }

    public void add(PdfPTable table) {
        document.add(table);
    }

    public void text(String text) {
        add(new Paragraph(text, NORMAL), 6);
    }

    public void bold(String text) {
        add(new Paragraph(text, new Font(Font.HELVETICA, 14, Font.BOLD, INK)), 6);
    }

    public byte[] finish() {
        document.close();
        return file.toByteArray();
    }

    private void add(Paragraph paragraph, float spaceAfter) {
        paragraph.setSpacingAfter(spaceAfter);
        document.add(paragraph);
    }

    private PdfPCell cell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(LINE);
        cell.setPadding(7);
        cell.setPaddingLeft(2);
        return cell;
    }

    public static String date(LocalDate date) {
        return DAY.format(date);
    }

    // 125000 -> "Rs. 1,25,000.00" (the normal PDF letters have no rupee sign)
    public static String money(BigDecimal amount) {
        String[] parts = amount.abs().setScale(2, RoundingMode.HALF_UP).toPlainString().split("\\.");
        // a comma before the last 3 digits, and then after every 2 digits
        String rupees = parts[0].replaceAll("(?<=\\d)(?=(\\d\\d)*\\d{3}$)", ",");
        return (amount.signum() < 0 ? "-Rs. " : "Rs. ") + rupees + "." + parts[1];
    }

    // 33.50 -> "33.5", 40.00 -> "40"
    public static String number(BigDecimal value) {
        return value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString();
    }

    // for the name of the file: only simple letters
    public static String fileName(String text) {
        return text.replaceAll("[^A-Za-z0-9]+", "-").replaceAll("^-|-$", "").toLowerCase(Locale.ENGLISH) + ".pdf";
    }
}
