package ru.ansi24.util;

import ru.ansi24.model.Event;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class GoogleCalendarUtil {

    // Google Calendar ожидает формат дат: 20260505T120000Z
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    public static String generateLink(Event event) {
        String baseUrl = "https://calendar.google.com/calendar/render?action=TEMPLATE";
        String dates = FORMATTER.format(event.getStartTime()) + "/" + FORMATTER.format(event.getEndTime());

        return baseUrl +
                "&text=" + encode(event.getTitle()) +
                "&dates=" + dates +
                "&details=" + encode(event.getDescription()) +
                "&location=" + encode(event.getLocation());
    }

    private static String encode(String value) {
        if (value == null) return "";
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
