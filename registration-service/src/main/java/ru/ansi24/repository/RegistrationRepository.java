package ru.ansi24.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.ansi24.model.RegistrationEntry;

import java.time.LocalDateTime;
import java.util.List;

public interface RegistrationRepository extends JpaRepository<RegistrationEntry, Long> {
    // Метод для проверки количества занятых мест
    long countByEventId(Long eventId);

    // Защита от двойной регистрации одного человека
    boolean existsByEventIdAndEmail(Long eventId, String email);

    // Ищем регистрации, где SMS еще не отправлено, а мероприятие начинается в заданный промежуток времени
    @Query("SELECT r FROM RegistrationEntry r JOIN FETCH r.event e " +
            "WHERE r.smsSent = false " +
            "AND e.startTime >= :startWindow " +
            "AND e.startTime <= :endWindow")
    List<RegistrationEntry> findPendingReminders(@Param("startWindow") LocalDateTime startWindow,
                                                 @Param("endWindow") LocalDateTime endWindow);
}
