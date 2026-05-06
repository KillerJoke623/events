package ru.ansi24.config;

import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import ru.ansi24.events.grpc.UserRequest;
import ru.ansi24.events.grpc.UserResponse;
import ru.ansi24.events.grpc.UserServiceGrpc;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Подключаемся к Registration Service по gRPC
    @GrpcClient("registration-service")
    private UserServiceGrpc.UserServiceBlockingStub userStub;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable) // Отключаем CSRF для REST API
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN") // Админка только для админов
                        .anyRequest().permitAll() // Всё остальное (чтение, регистрация) доступно всем
                )
                .httpBasic(basic -> basic.authenticationEntryPoint((request, response, authException) ->
                        response.sendError(401, "Unauthorized")
                ));
        ; // Включаем базовую аутентификацию (логин/пароль в заголовке)

        return http.build();
    }

    // Говорим Спрингу, что пароли в базе лежат зашифрованные BCrypt'ом
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }


    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            System.out.println("\n==================================================");
            System.out.println("1. SPRING SECURITY ПРОВЕРЯЕТ ЛОГИН: " + username);
            try {
                UserRequest request = UserRequest.newBuilder().setUsername(username).build();
                UserResponse response = userStub.getUserByUsername(request);

                System.out.println("2. ОТВЕТ ОТ gRPC СЕРВИСА (найден ли?): " + response.getFound());

                if (!response.getFound()) {
                    System.out.println("3. ОШИБКА: Пользователь не найден в БД!");
                    throw new UsernameNotFoundException("Пользователь не найден");
                }

                System.out.println("3. УСПЕХ: Юзер найден! Пароль из БД: " + response.getPassword());
                System.out.println("==================================================\n");

                return User.builder()
                        .username(response.getUsername())
                        .password(response.getPassword())
                        .authorities(response.getRole())
                        .build();
            } catch (Exception e) {
                System.out.println("!!! ЖЕСТКАЯ ОШИБКА ПРИ ВЫЗОВЕ gRPC !!! -> " + e.getMessage());
                throw new UsernameNotFoundException("gRPC Error", e);
            }
        };
    }
}