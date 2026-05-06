package ru.ansi24.dto;

public record EmailNotificationEvent(String email, String subject, String body) {
}
