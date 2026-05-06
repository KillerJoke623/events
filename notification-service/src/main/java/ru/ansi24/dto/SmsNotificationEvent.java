package ru.ansi24.dto;

public record SmsNotificationEvent(String phone, String message) {
}
