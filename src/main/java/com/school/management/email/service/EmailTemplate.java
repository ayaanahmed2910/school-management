package com.school.management.email.service;

import org.springframework.web.util.HtmlUtils;

// The one design for every email. All text is escaped, so a name can never become HTML code.
public class EmailTemplate {

    private EmailTemplate() {
    }

    public static String page(String schoolName, String title, String... paragraphs) {
        StringBuilder text = new StringBuilder();
        for (String paragraph : paragraphs) {
            text.append("<p style=\"margin:0 0 14px;font-size:15px;line-height:1.6\">")
                    .append(HtmlUtils.htmlEscape(paragraph)).append("</p>");
        }
        return """
                <!doctype html>
                <html><body style="margin:0;padding:24px;background:#f4f5f8;color:#1c2333;font-family:Arial,Helvetica,sans-serif">
                <div style="max-width:560px;margin:0 auto;padding:28px;background:#ffffff;border-radius:12px">
                <p style="margin:0 0 6px;font-size:14px;color:#5b6478">%s</p>
                <h1 style="margin:0 0 18px;font-size:21px">%s</h1>
                %s
                <p style="margin:22px 0 0;font-size:13px;color:#5b6478">This email was sent by the school. Please contact the school office if something is not right.</p>
                </div></body></html>
                """.formatted(HtmlUtils.htmlEscape(schoolName), HtmlUtils.htmlEscape(title), text);
    }
}
