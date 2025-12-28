package me.kmj.vitedemo.teamformation.dto;

import me.kmj.vitedemo.teamformation.enums.Position;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record TeamFormationRequest(
        Set<String> playerIds,
        ConstraintDto constraints,
        Map<Position, List<String>> positionLocks  // 포지션별 고정된 선수 ID 리스트 (최대 2명)
) {
    public TeamFormationRequest {
        // positionLocks가 null이면 빈 Map으로 초기화
        if (positionLocks == null) {
            positionLocks = Map.of();
        }
    }
}

