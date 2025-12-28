package me.kmj.vitedemo.teamformation.service;

import me.kmj.vitedemo.teamformation.dto.ConstraintDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class ConstraintService {
    private static final Logger logger = LoggerFactory.getLogger(ConstraintService.class);
    
    // 메모리에 제약조건 저장 (앱 재시작 시 초기화됨)
    private final List<Set<String>> allyGroups = new CopyOnWriteArrayList<>();
    private final List<ConstraintDto.Pair<String, String>> enemyGroups = new CopyOnWriteArrayList<>();

    public ConstraintDto getConstraints() {
        return new ConstraintDto(
                new ArrayList<>(allyGroups),
                new ArrayList<>(enemyGroups)
        );
    }

    public void addAllyGroup(Set<String> playerIds) {
        if (playerIds == null || playerIds.size() < 2) {
            throw new IllegalArgumentException("Ally group must contain at least 2 players");
        }
        
        // 중복 제거를 위해 Set으로 변환
        Set<String> normalizedGroup = new HashSet<>(playerIds);
        
        // 이미 존재하는 그룹인지 확인
        for (Set<String> existingGroup : allyGroups) {
            if (existingGroup.equals(normalizedGroup)) {
                logger.warn("Ally group already exists: {}", normalizedGroup);
                return;
            }
        }
        
        // enemyGroups에 이미 다른팀으로 설정되어 있는지 확인
        // normalizedGroup 내의 모든 선수 쌍이 enemyGroups에 있는지 확인
        List<String> playerList = new ArrayList<>(normalizedGroup);
        for (int i = 0; i < playerList.size(); i++) {
            for (int j = i + 1; j < playerList.size(); j++) {
                String player1 = playerList.get(i);
                String player2 = playerList.get(j);
                
                // 순서 정규화
                String first = player1.compareTo(player2) < 0 ? player1 : player2;
                String second = player1.compareTo(player2) < 0 ? player2 : player1;
                ConstraintDto.Pair<String, String> pair = new ConstraintDto.Pair<>(first, second);
                
                if (enemyGroups.contains(pair)) {
                    throw new IllegalArgumentException(
                            String.format("Players %s and %s are already set as enemies. Cannot add them to the same team.", 
                                    player1, player2)
                    );
                }
            }
        }
        
        allyGroups.add(normalizedGroup);
        logger.info("Ally group added: {}", normalizedGroup);
    }

    public void addEnemyGroup(String player1Id, String player2Id) {
        if (player1Id == null || player2Id == null || player1Id.equals(player2Id)) {
            throw new IllegalArgumentException("Enemy group must contain two different players");
        }
        
        // 순서를 정규화 (알파벳 순서)
        String first = player1Id.compareTo(player2Id) < 0 ? player1Id : player2Id;
        String second = player1Id.compareTo(player2Id) < 0 ? player2Id : player1Id;
        ConstraintDto.Pair<String, String> pair = new ConstraintDto.Pair<>(first, second);
        
        // 이미 존재하는지 확인
        if (enemyGroups.contains(pair)) {
            logger.warn("Enemy group already exists: {} - {}", first, second);
            return;
        }
        
        // allyGroups에 이미 같은팀으로 설정되어 있는지 확인
        for (Set<String> allyGroup : allyGroups) {
            if (allyGroup.contains(first) && allyGroup.contains(second)) {
                throw new IllegalArgumentException(
                        String.format("Players %s and %s are already in the same ally group. Cannot set them as enemies.", 
                                first, second)
                );
            }
        }
        
        enemyGroups.add(pair);
        logger.info("Enemy group added: {} - {}", first, second);
    }

    public void removeAllyGroup(Set<String> playerIds) {
        Set<String> normalizedGroup = new HashSet<>(playerIds);
        allyGroups.removeIf(group -> group.equals(normalizedGroup));
        logger.info("Ally group removed: {}", normalizedGroup);
    }

    public void removeEnemyGroup(String player1Id, String player2Id) {
        String first = player1Id.compareTo(player2Id) < 0 ? player1Id : player2Id;
        String second = player1Id.compareTo(player2Id) < 0 ? player2Id : player1Id;
        ConstraintDto.Pair<String, String> pair = new ConstraintDto.Pair<>(first, second);
        enemyGroups.remove(pair);
        logger.info("Enemy group removed: {} - {}", first, second);
    }

    public void clearAllConstraints() {
        allyGroups.clear();
        enemyGroups.clear();
        logger.info("All constraints cleared");
    }
}

