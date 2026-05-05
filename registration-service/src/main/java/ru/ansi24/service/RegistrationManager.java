package ru.ansi24.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ansi24.model.RegistrationEntry;
import ru.ansi24.repository.EventRepository;
import ru.ansi24.repository.RegistrationRepository;
import ru.ansi24.util.GoogleCalendarUtil;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationManager {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    // То, что полетит в Кафку (Java Record)
    public record EmailNotificationEvent(String email, String subject, String body) {}

    @Transactional
    public Long registerUser(Long eventId, String fullName, String email, String phone) {
        // 1. Ищем мероприятие
        var event = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Мероприятие не найдено"));

        // 2. Проверяем, не регистрировался ли он уже
        if (registrationRepository.existsByEventIdAndEmail(eventId, email)) {
            throw new IllegalStateException("Вы уже зарегистрированы на это мероприятие");
        }

        // 3. Проверяем вместимость (Capacity)
        long currentRegistrations = registrationRepository.countByEventId(eventId);
        if (currentRegistrations >= event.getCapacity()) {
            throw new IllegalStateException("К сожалению, свободных мест больше нет");
        }

        // 4. Сохраняем регистрацию
        var entry = new RegistrationEntry();
        entry.setEvent(event);
        entry.setFullName(fullName);
        entry.setEmail(email);
        entry.setPhone(phone);
        entry.setSmsSent(false); // Дефолтное значение

        registrationRepository.save(entry);

        // 5. Отправляем письмо с календарем асинхронно через Kafka
        String calendarLink = GoogleCalendarUtil.generateLink(event);
        String messageBody = """
                Здравствуйте, %s!
                Вы успешно зарегистрированы на мероприятие "%s".
                Добавьте его в свой календарь: %s
                """.formatted(fullName, event.getTitle(), calendarLink);

        kafkaTemplate.send("email-notifications-topic",
                new EmailNotificationEvent(email, "Регистрация на мероприятие АСИ", messageBody));

        log.info("Пользователь {} успешно зарегистрирован на мероприятие {}", email, eventId);

        return entry.getId(); // Возвращаем ID регистрации
    }
}
