package ru.ansi24.controller;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;
import ru.ansi24.events.grpc.UserRequest;
import ru.ansi24.events.grpc.UserResponse;
import ru.ansi24.events.grpc.UserServiceGrpc;
import ru.ansi24.repository.UserRepository;

@GrpcService
@RequiredArgsConstructor
public class UserGrpcController extends UserServiceGrpc.UserServiceImplBase {
    private final UserRepository userRepository;

    @Override
    public void getUserByUsername(UserRequest request, StreamObserver<UserResponse> responseObserver) {
        userRepository.findByUsername(request.getUsername())
                .ifPresentOrElse(
                        user -> {
                            UserResponse response = UserResponse.newBuilder()
                                    .setFound(true)
                                    .setUsername(user.getUsername())
                                    .setPassword(user.getPassword())
                                    .setRole(user.getRole())
                                    .build();
                            responseObserver.onNext(response);
                            responseObserver.onCompleted();
                        },
                        () -> { // Если юзер не найден
                            UserResponse response = UserResponse.newBuilder().setFound(false).build();
                            responseObserver.onNext(response);
                            responseObserver.onCompleted();
                        }
                );
    }
}