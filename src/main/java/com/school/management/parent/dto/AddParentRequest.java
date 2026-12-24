package com.school.management.parent.dto;

import com.school.management.parent.entity.Relation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// The name and password are needed only for a NEW parent.
// A parent who already has an account (brother or sister in the school) is only linked.
public record AddParentRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotNull Relation relation,
        @Size(max = 150) String fullName,
        @Size(min = 8, max = 100) String password) {
}
