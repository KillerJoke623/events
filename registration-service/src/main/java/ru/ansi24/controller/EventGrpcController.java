package ru.ansi24.controller;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import ru.ansi24.model.Event;
import ru.ansi24.events.grpc.CreateEventRequest;
import ru.ansi24.events.grpc.Empty;
import ru.ansi24.events.grpc.EventListResponse;
import ru.ansi24.events.grpc.EventManagementServiceGrpc;
import ru.ansi24.events.grpc.EventResponse;
import ru.ansi24.repository.EventRepository;
import ru.ansi24.repository.RegistrationRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@GrpcService
@RequiredArgsConstructor
public class EventGrpcController extends EventManagementServiceGrpc.EventManagementServiceImplBase {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;

    @Override
    public void createEvent(CreateEventRequest request, StreamObserver<EventResponse> responseObserver) {
        log.info("gRPC запрос: Создание нового мероприятия '{}'", request.getTitle());

        try {
            Event event = new Event();
            event.setTitle(request.getTitle());
            event.setDescription(request.getDescription());
            event.setStartTime(LocalDateTime.parse(request.getStartTime()));
            event.setEndTime(LocalDateTime.parse(request.getEndTime()));
            event.setLocation(request.getLocation());
            event.setCapacity(request.getCapacity());

            Event savedEvent = eventRepository.save(event);

            EventResponse response = EventResponse.newBuilder()
                    .setId(savedEvent.getId())
                    .setTitle(savedEvent.getTitle())
                    .setStartTime(savedEvent.getStartTime().toString())
                    .setCapacity(savedEvent.getCapacity())
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("Ошибка при создании мероприятия", e);
            responseObserver.onError(io.grpc.Status.INTERNAL
                    .withDescription("Ошибка сохранения в БД: " + e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getAllEvents(Empty request, StreamObserver<EventListResponse> responseObserver) {
        log.info("gRPC запрос: Получение списка всех мероприятий");

        List<EventResponse> eventResponses = eventRepository.findAll().stream()
                .map(event -> {
                    // ВЫСЧИТЫВАЕМ СВОБОДНЫЕ МЕСТА НА ЛЕТУ!
                    long registeredCount = registrationRepository.countByEventId(event.getId());
                    int availableSeats = (int) (event.getCapacity() - registeredCount);

                    // Защита от отрицательных чисел, если вдруг произошел сбой
                    if (availableSeats < 0) availableSeats = 0;

                    return EventResponse.newBuilder()
                            .setId(event.getId())
                            .setTitle(event.getTitle())
                            .setStartTime(event.getStartTime().toString())
                            // Отправляем на фронтенд именно СВОБОДНЫЕ места, а не общую вместимость
                            .setCapacity(availableSeats)
                            .build();
                })
                .collect(Collectors.toList());

        EventListResponse response = EventListResponse.newBuilder()
                .addAllEvents(eventResponses)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
