package me.kmj.vitedemo.auth.dto;

public record LoginRequest(
    String id,
    String password
) {
}
