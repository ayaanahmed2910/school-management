package com.school.management.email.entity;

// WAITING -> SENDING -> SENT, or back to WAITING for another try, or FAILED after the last try
public enum EmailStatus {
    WAITING, SENDING, SENT, FAILED
}
