package me.kmj.vitedemo.teamformation.dto;

import java.util.List;

public record TeamFormationResponse(
        boolean success,
        String failureReason,
        List<TeamFormationResult> results
) {
    public static TeamFormationResponse success(List<TeamFormationResult> results) {
        return new TeamFormationResponse(true, null, results);
    }

    public static TeamFormationResponse failure(String failureReason) {
        return new TeamFormationResponse(false, failureReason, null);
    }

    public record TeamFormationResult(
            TeamDto teamA,
            TeamDto teamB,
            Integer fairnessScore
    ) {}
}

