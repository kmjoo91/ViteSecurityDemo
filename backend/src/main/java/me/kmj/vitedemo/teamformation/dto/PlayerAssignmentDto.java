package me.kmj.vitedemo.teamformation.dto;

import me.kmj.vitedemo.teamformation.enums.Position;

public record PlayerAssignmentDto(
        String playerId,
        String playerName,
        Position position,
        Integer mmr
) {
}

