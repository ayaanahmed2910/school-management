package com.school.management.exam.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// an empty remark removes it from the report card
public record RemarkRequest(@NotNull @Size(max = 500) String remark) {
}
