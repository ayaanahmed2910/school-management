package com.school.management.parent.dto;

// id = the parent's user id
public record ParentResponse(Long id, String fullName, String email, String relation) {
}
