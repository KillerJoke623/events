package ru.ansi24.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.ansi24.model.RegistrationEntry;
import ru.ansi24.repository.RegistrationRepository;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmsReminderJob {
    private final RegistrationRepository registrationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    // DTO для отправки в Kafka (используем Record)
    public record SmsNotificationEvent(String phone, String message) {}

    // Для локального тестирования запускаем каждую минуту: fixedRate = 60000
    // В продакшене тут был бы cron = "0 0 * * * *" (каждый час)
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void sendSmsReminders() {
        LocalDateTime now = LocalDateTime.now();
        // Ищем мероприятия, которые начнутся ровно через 24 часа
        LocalDateTime targetStart = now.plusHours(24);
        // Берем окно в 1 час (допустим, планировщик работает раз в час)
        LocalDateTime targetEnd = targetStart.plusMinutes(60);

        List<RegistrationEntry> pending = registrationRepository.findPendingReminders(targetStart, targetEnd);

        if (pending.isEmpty()) {
            log.info("Нет участников для отправки SMS-напоминаний.");
            return;
        }

        for (RegistrationEntry entry : pending) {
            String message = "Напоминание от АСИ: завтра состоится мероприятие \"%s\"!".formatted(entry.getEvent().getTitle());

            // Кидаем команду на отправку SMS в Kafka
            kafkaTemplate.send("sms-notifications-topic", new SmsNotificationEvent(entry.getPhone(), message));

            // Обновляем флаг, чтобы больше не спамить этого человека
            entry.setSmsSent(true);
        }

        // Сохраняем обновленные флаги в БД
        registrationRepository.saveAll(pending);
        log.info("Отправлено {} SMS-напоминаний в очередь Kafka.", pending.size());
    }
}
