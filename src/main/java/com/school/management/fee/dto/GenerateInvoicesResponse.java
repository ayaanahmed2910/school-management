package com.school.management.fee.dto;

// what the button did: how many new bills, how many already existed
public record GenerateInvoicesResponse(String termName, String className, int created, int skipped) {
}
