package ru.ansi24.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import ru.ansi24.dto.EmailNotificationEvent;
import ru.ansi24.dto.SmsNotificationEvent;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class NotificationListener {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    // Спринг сам даст нам инструмент для отправки писем
    @Autowired
    private JavaMailSender mailSender;

    // Берем почту отправителя из конфига
    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${smsru.api-id}")
    private String apiId;

    @KafkaListener(topics = "email-notifications-topic")
    public void handleEmailEvent(String messageJson) {
        try {
            EmailNotificationEvent event = objectMapper.readValue(messageJson, EmailNotificationEvent.class);
            log.info(">>> НАЧИНАЮ ОТПРАВКУ EMAIL на {} <<<", event.email());

            // Создаем и отправляем настоящее письмо
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(event.email());
            message.setSubject(event.subject());
            message.setText(event.body());

            mailSender.send(message);

            log.info("Письмо успешно улетело!");

        } catch (Exception e) {
            log.error("Ошибка при отправке email: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "sms-notifications-topic")
    public void handleSmsEvent(String messageJson) {
        try {
            SmsNotificationEvent event = objectMapper.readValue(messageJson, SmsNotificationEvent.class);

            log.info(">>> ОТПРАВКА SMS ЧЕРЕЗ SMS.RU на {} <<<", event.phone());

            String encodedMsg = URLEncoder.encode(event.message(), StandardCharsets.UTF_8);
            String cleanPhone = event.phone().replace("+", "");

            String url = String.format("https://sms.ru/sms/send?api_id=%s&to=%s&msg=%s&json=1",
                    apiId, cleanPhone, encodedMsg);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            log.info("Ответ от SMS.ru: {}", response.body());

        } catch (Exception e) {
            log.error("Ошибка при отправке SMS: {}", e.getMessage());
        }
    }
}