package ru.ansi24.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.ansi24.model.Event;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
}
