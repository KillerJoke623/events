package ru.ansi24.controller;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import ru.ansi24.events.grpc.EventRegistrationServiceGrpc;
import ru.ansi24.events.grpc.RegistrationRequest;
import ru.ansi24.events.grpc.RegistrationResponse;
import ru.ansi24.service.RegistrationManager;

// Эта аннотация говорит Spring Boot: "Подними этот класс как gRPC endpoint"
@Slf4j
@GrpcService
@RequiredArgsConstructor
public class RegistrationGrpcController extends EventRegistrationServiceGrpc.EventRegistrationServiceImplBase {

    private final RegistrationManager registrationManager;

    @Override
    public void registerParticipant(RegistrationRequest request, StreamObserver<RegistrationResponse> responseObserver) {
        log.info("Получен gRPC запрос на регистрацию: {}", request.getEmail());

        try {
            // Вызываем нашу бизнес-логику
            Long registrationId = registrationManager.registerUser(
                    request.getEventId(),
                    request.getFullName(),
                    request.getEmail(),
                    request.getPhone()
            );

            // Формируем успешный ответ
            RegistrationResponse response = RegistrationResponse.newBuilder()
                    .setRegistrationId(registrationId)
                    .setStatus("SUCCESS")
                    .build();

            // Отправляем ответ клиенту
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (IllegalArgumentException | IllegalStateException e) {
            // Формируем ответ с ошибкой (например, "Мест нет")
            log.warn("Ошибка регистрации: {}", e.getMessage());
            RegistrationResponse response = RegistrationResponse.newBuilder()
                    .setStatus("ERROR: " + e.getMessage())
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            // Непредвиденная ошибка (упала БД, Кафка и т.д.)
            log.error("Системная ошибка", e);
            responseObserver.onError(io.grpc.Status.INTERNAL
                    .withDescription("Внутренняя ошибка сервера")
                    .asRuntimeException());
        }
    }
}