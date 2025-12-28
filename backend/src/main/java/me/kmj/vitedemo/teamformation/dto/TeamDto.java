package me.kmj.vitedemo.teamformation.dto;

import java.util.List;

public record TeamDto(
        String teamName,
        List<PlayerAssignmentDto> players,
        Integer totalMmr
) {
}

