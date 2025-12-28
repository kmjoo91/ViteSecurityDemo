package me.kmj.vitedemo.teamformation.dto;

import java.util.List;
import java.util.Set;

public record ConstraintDto(
        List<Set<String>> allyGroups,
        List<Pair<String, String>> enemyGroups
) {
    public record Pair<T, U>(
            T first,
            U second
    ) {
    }
}

