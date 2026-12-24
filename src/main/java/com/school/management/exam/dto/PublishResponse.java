package com.school.management.exam.dto;

import java.time.Instant;

// emails = how many emails with a report card are on their way
public record PublishResponse(Instant publishedAt, int emails) {
}
