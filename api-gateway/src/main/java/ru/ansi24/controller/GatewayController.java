package ru.ansi24.controller;

import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.web.bind.annotation.*;
import ru.ansi24.events.grpc.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class GatewayController {

    // Спринг сам внедрит сюда gRPC-клиента, подключенного к registration-service
    @GrpcClient("registration-service")
    private EventManagementServiceGrpc.EventManagementServiceBlockingStub eventStub;

    @GrpcClient("registration-service")
    private EventRegistrationServiceGrpc.EventRegistrationServiceBlockingStub registrationStub;

    // --- ПУБЛИЧНЫЕ ЭНДПОИНТЫ ---

    @GetMapping("/events")
    public List<Map<String, Object>> getAllEvents() {
        EventListResponse response = eventStub.getAllEvents(Empty.newBuilder().build());

        // Превращаем gRPC ответ в красивый JSON
        return response.getEventsList().stream().map(e -> Map.<String, Object>of(
                "id", e.getId(),
                "title", e.getTitle(),
                "start_time", e.getStartTime(),
                "capacity", e.getCapacity()
        )).collect(Collectors.toList());
    }

    // Используем Map<String, String> для простоты вместо создания лишних DTO
    @PostMapping("/registrations")
    public Map<String, String> register(@RequestBody Map<String, String> payload) {
        RegistrationRequest request = RegistrationRequest.newBuilder()
                .setEventId(Long.parseLong(payload.get("event_id")))
                .setFullName(payload.get("full_name"))
                .setEmail(payload.get("email"))
                .setPhone(payload.get("phone"))
                .build();

        RegistrationResponse response = registrationStub.registerParticipant(request);
        return Map.of("status", response.getStatus(), "registration_id", String.valueOf(response.getRegistrationId()));
    }

    // --- АДМИНСКИЕ ЭНДПОИНТЫ (защищены Spring Security) ---

    @PostMapping("/admin/events")
    public Map<String, String> createEvent(@RequestBody Map<String, String> payload) {
        CreateEventRequest request = CreateEventRequest.newBuilder()
                .setTitle(payload.get("title"))
                .setDescription(payload.get("description"))
                .setStartTime(payload.get("start_time"))
                .setEndTime(payload.get("end_time"))
                .setLocation(payload.get("location"))
                .setCapacity(Integer.parseInt(payload.get("capacity")))
                .build();

        EventResponse response = eventStub.createEvent(request);
        return Map.of("message", "Мероприятие создано", "id", String.valueOf(response.getId()));
    }
}