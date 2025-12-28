package me.kmj.vitedemo.teamformation.dto;

import me.kmj.vitedemo.teamformation.enums.Position;

import java.util.Map;
import java.util.Set;

public record PlayerDto(
        String id,
        String name,
        Position mainPosition,
        Set<Position> subPositions,
        Map<Position, Integer> mmrByPosition
) {
}

