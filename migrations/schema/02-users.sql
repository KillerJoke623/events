--liquibase formatted sql

--changeset ansi:2
CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);


INSERT INTO users (username, password, role)
VALUES ('admin', '{noop}admin123', 'ROLE_ADMIN');