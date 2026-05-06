package ru.ansi24.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.twilio.Twilio;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import ru.ansi24.dto.EmailNotificationEvent;
import ru.ansi24.dto.SmsNotificationEvent;

@Slf4j
@Service
public class NotificationListener {

    // Спринг сам даст нам этот парсер JSON
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.auth-token}")
    private String authToken;

    @Value("${twilio.phone-number}")
    private String fromPhoneNumber;

    @PostConstruct
    public void initTwilio() {
        Twilio.init(accountSid, authToken);
        log.info("Twilio SDK инициализирован");
    }

    // Принимаем ПРОСТО СТРОКУ (String messageJson)
    @KafkaListener(topics = "email-notifications-topic")
    public void handleEmailEvent(String messageJson) {
        try {
            // Превращаем текст в наш объект DTO
            EmailNotificationEvent event = objectMapper.readValue(messageJson, EmailNotificationEvent.class);

            log.info(">>> ИМИТАЦИЯ ОТПРАВКИ EMAIL <<<");
            log.info("Кому: {}", event.email());
            log.info("Тема: {}", event.subject());
            log.info("Текст:\n{}", event.body());
            log.info("====================================");

        } catch (Exception e) {
            log.error("Не удалось прочитать сообщение: {}", messageJson, e);
        }
    }

    // Принимаем ПРОСТО СТРОКУ (String messageJson)
    @KafkaListener(topics = "sms-notifications-topic")
    public void handleSmsEvent(String messageJson) {
        try {
            SmsNotificationEvent event = objectMapper.readValue(messageJson, SmsNotificationEvent.class);

            log.info(">>> ОТПРАВКА SMS ЧЕРЕЗ TWILIO <<<");
            log.info("Номер: {}", event.phone());
            log.info("Текст: {}", event.message());
            log.info("SMS успешно обработано.");

        } catch (Exception e) {
            log.error("Не удалось прочитать сообщение: {}", messageJson, e);
        }
    }
}