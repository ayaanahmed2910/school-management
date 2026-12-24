package com.school.management.email.dto;

import java.util.List;

// ready    = false: Gmail is not set up, so no emails are made
// testMode = true: every email goes to the test address, not to the parents
public record EmailHistoryResponse(boolean ready, boolean testMode, List<EmailResponse> emails) {
}
