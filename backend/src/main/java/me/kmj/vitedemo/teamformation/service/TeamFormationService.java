package me.kmj.vitedemo.teamformation.service;

import me.kmj.vitedemo.teamformation.dto.*;
import me.kmj.vitedemo.teamformation.enums.Position;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class TeamFormationService {
    private static final Logger logger = LoggerFactory.getLogger(TeamFormationService.class);
    private static final int MAX_RESULTS = 5;
    
    private final PlayerService playerService;

    public TeamFormationService(PlayerService playerService) {
        this.playerService = playerService;
    }

    public TeamFormationResponse formTeams(TeamFormationRequest request) {
        try {
            // 선수 정보 조회
            List<PlayerDto> allPlayers = playerService.getAllPlayers();
            Map<String, PlayerDto> playerMap = new HashMap<>();
            for (PlayerDto player : allPlayers) {
                playerMap.put(player.id(), player);
            }

            // 요청된 선수들 필터링
            List<PlayerDto> selectedPlayers = new ArrayList<>();
            for (String playerId : request.playerIds()) {
                PlayerDto player = playerMap.get(playerId);
                if (player == null) {
                    return TeamFormationResponse.failure("Player not found: " + playerId);
                }
                selectedPlayers.add(player);
            }

            if (selectedPlayers.size() != 10) {
                return TeamFormationResponse.failure("Exactly 10 players are required. Found: " + selectedPlayers.size());
            }

            // 각 포지션별로 가능한 선수들 필터링
            Map<Position, List<PlayerDto>> playersByPosition = new HashMap<>();
            for (Position position : Position.values()) {
                playersByPosition.put(position, new ArrayList<>());
            }

            for (PlayerDto player : selectedPlayers) {
                // 주포지션과 서브포지션 모두 가능한 포지션
                Set<Position> availablePositions = new HashSet<>();
                availablePositions.add(player.mainPosition());
                availablePositions.addAll(player.subPositions());
                
                for (Position position : availablePositions) {
                    playersByPosition.get(position).add(player);
                }
            }

            // 각 포지션에 최소 1명 이상 가능한 선수가 있는지 확인
            for (Position position : Position.values()) {
                if (playersByPosition.get(position).isEmpty()) {
                    return TeamFormationResponse.failure("No player available for position: " + position);
                }
            }

            // 포지션 고정 검증
            Map<Position, List<String>> positionLocks = request.positionLocks() != null ? request.positionLocks() : Map.of();
            for (Map.Entry<Position, List<String>> entry : positionLocks.entrySet()) {
                Position position = entry.getKey();
                List<String> lockedPlayerIds = entry.getValue();
                
                // 최대 2명까지만 고정 가능
                if (lockedPlayerIds.size() > 2) {
                    return TeamFormationResponse.failure("Cannot lock more than 2 players for position: " + position);
                }
                
                for (String lockedPlayerId : lockedPlayerIds) {
                    // 고정된 선수가 선택된 선수 목록에 있는지 확인
                    PlayerDto lockedPlayer = playerMap.get(lockedPlayerId);
                    if (lockedPlayer == null) {
                        return TeamFormationResponse.failure("Locked player not found: " + lockedPlayerId);
                    }
                    
                    // 고정된 선수가 해당 포지션을 할 수 있는지 확인
                    if (!lockedPlayer.mainPosition().equals(position) && !lockedPlayer.subPositions().contains(position)) {
                        return TeamFormationResponse.failure("Player " + lockedPlayer.name() + " cannot play position " + position);
                    }
                }
            }

            // 완전탐색 + 가지치기로 팀 편성
            List<TeamFormationResponse.TeamFormationResult> results = findBestTeams(
                    playersByPosition,
                    request.constraints(),
                    selectedPlayers,
                    positionLocks
            );

            if (results.isEmpty()) {
                return TeamFormationResponse.failure("No valid team formation found that satisfies all constraints.");
            }

            return TeamFormationResponse.success(results);
        } catch (Exception e) {
            logger.error("Error forming teams", e);
            return TeamFormationResponse.failure("Error: " + e.getMessage());
        }
    }

    private List<TeamFormationResponse.TeamFormationResult> findBestTeams(
            Map<Position, List<PlayerDto>> playersByPosition,
            ConstraintDto constraints,
            List<PlayerDto> allSelectedPlayers,
            Map<Position, List<String>> positionLocks
    ) {
        // 우선순위 큐: 공정성 점수가 낮을수록 우선 (MMR 차이가 작을수록 좋음)
        // 공정성 점수가 같으면 총 MMR이 높은 것을 우선
        // 역순 정렬을 위해 Comparator를 반대로 설정 (큰 값이 먼저 나오도록)
        PriorityQueue<TeamFormationResponse.TeamFormationResult> resultQueue = new PriorityQueue<>(
                (a, b) -> {
                    // 공정성 점수 비교
                    int fairnessCompare = Integer.compare(b.fairnessScore(), a.fairnessScore());
                    if (fairnessCompare != 0) {
                        return fairnessCompare;
                    }
                    // 공정성 점수가 같으면 총 MMR 비교 (높은 것이 우선)
                    int totalMmrA = a.teamA().totalMmr() + a.teamB().totalMmr();
                    int totalMmrB = b.teamA().totalMmr() + b.teamB().totalMmr();
                    return Integer.compare(totalMmrA, totalMmrB); // 낮은 것이 먼저 나오도록 (역순이므로)
                }
        );

        // 중복 제거를 위한 Set (정규화된 팀 조합 키 저장)
        Set<String> seenFormations = new HashSet<>();

        // 백트래킹으로 모든 가능한 조합 탐색
        Map<Position, PlayerDto> teamA = new HashMap<>();
        Map<Position, PlayerDto> teamB = new HashMap<>();
        Set<String> usedPlayers = new HashSet<>();
        
        int[] resultCount = new int[1]; // 결과 개수 추적

        backtrack(
                Position.values(),
                0,
                teamA,
                teamB,
                usedPlayers,
                playersByPosition,
                constraints,
                allSelectedPlayers,
                resultQueue,
                resultCount,
                seenFormations,
                positionLocks
        );

        logger.info("Total valid formations found: {}", resultCount[0]);
        logger.info("Queue size before extraction: {}", resultQueue.size());

        // 상위 5개 결과 반환 (공정성 점수가 낮은 순서대로)
        // 큐에서 꺼내서 리스트에 추가 (큰 값부터 나오므로 역순으로 정렬됨)
        List<TeamFormationResponse.TeamFormationResult> results = new ArrayList<>();
        while (!resultQueue.isEmpty() && results.size() < MAX_RESULTS) {
            results.add(resultQueue.poll());
        }
        
        // 공정성 점수가 낮은 순서대로 정렬, 같으면 총 MMR이 높은 순서대로
        results.sort((a, b) -> {
            int fairnessCompare = Integer.compare(a.fairnessScore(), b.fairnessScore());
            if (fairnessCompare != 0) {
                return fairnessCompare;
            }
            // 공정성 점수가 같으면 총 MMR 비교 (높은 것이 우선)
            int totalMmrA = a.teamA().totalMmr() + a.teamB().totalMmr();
            int totalMmrB = b.teamA().totalMmr() + b.teamB().totalMmr();
            return Integer.compare(totalMmrB, totalMmrA); // 높은 것이 먼저
        });
        
        logger.info("Returning {} team formations", results.size());

        return results;
    }

    private void backtrack(
            Position[] positions,
            int positionIndex,
            Map<Position, PlayerDto> teamA,
            Map<Position, PlayerDto> teamB,
            Set<String> usedPlayers,
            Map<Position, List<PlayerDto>> playersByPosition,
            ConstraintDto constraints,
            List<PlayerDto> allSelectedPlayers,
            PriorityQueue<TeamFormationResponse.TeamFormationResult> resultQueue,
            int[] resultCount,
            Set<String> seenFormations,
            Map<Position, List<String>> positionLocks
    ) {
        // 가지치기: 각 팀이 5명을 초과하면 불가능
        if (teamA.size() > 5 || teamB.size() > 5) {
            return;
        }
        
        // 모든 포지션 배치 완료
        if (positionIndex == positions.length) {
            // 각 팀이 정확히 5명인지 확인
            if (teamA.size() != 5 || teamB.size() != 5) {
                return;
            }
            
            // 제약조건 확인
            if (validateConstraints(teamA, teamB, constraints)) {
                // 전체 팀 구성을 고려한 정규화
                // Team A와 Team B를 완전히 바꾼 경우만 같은 것으로 인식
                String normalizedKey = normalizeTeamFormationWithFullTeam(teamA, teamB);
                
                // 이미 본 조합이면 스킵
                if (seenFormations.contains(normalizedKey)) {
                    return;
                }
                
                seenFormations.add(normalizedKey);
                
                // 팀 구성
                TeamDto teamADto = buildTeam("Team A", teamA);
                TeamDto teamBDto = buildTeam("Team B", teamB);
                
                // 공정성 점수 계산 (MMR 차이)
                int fairnessScore = Math.abs(teamADto.totalMmr() - teamBDto.totalMmr());
                
                resultCount[0]++;
                
                resultQueue.offer(new TeamFormationResponse.TeamFormationResult(teamADto, teamBDto, fairnessScore));
                
                // 최대 결과 수를 초과하면 가장 나쁜 결과 제거 (공정성 점수가 높은 것)
                while (resultQueue.size() > MAX_RESULTS) {
                    resultQueue.poll();
                }
            }
            return;
        }

        Position currentPosition = positions[positionIndex];
        
        // 포지션 고정 확인
        List<String> lockedPlayerIds = positionLocks.get(currentPosition);
        if (lockedPlayerIds != null && !lockedPlayerIds.isEmpty()) {
            // 고정된 선수들 찾기
            List<PlayerDto> lockedPlayers = new ArrayList<>();
            for (String lockedPlayerId : lockedPlayerIds) {
                for (PlayerDto player : playersByPosition.get(currentPosition)) {
                    if (player.id().equals(lockedPlayerId) && !usedPlayers.contains(player.id())) {
                        lockedPlayers.add(player);
                        break;
                    }
                }
            }
            
            // 고정된 선수 중 사용 가능한 선수가 없으면 가지치기
            if (lockedPlayers.size() != lockedPlayerIds.size()) {
                return;
            }
            
            if (lockedPlayers.size() == 2) {
                // 고정된 선수가 2명이면 서로 다른 팀에 배치 (팀은 고정하지 않음)
                PlayerDto player1 = lockedPlayers.get(0);
                PlayerDto player2 = lockedPlayers.get(1);
                
                // 경우 1: player1 -> Team A, player2 -> Team B
                if (teamA.size() < 5 && teamB.size() < 5) {
                    teamA.put(currentPosition, player1);
                    teamB.put(currentPosition, player2);
                    usedPlayers.add(player1.id());
                    usedPlayers.add(player2.id());
                    
                    // 다음 포지션으로 재귀
                    backtrack(positions, positionIndex + 1, teamA, teamB, usedPlayers,
                            playersByPosition, constraints, allSelectedPlayers, resultQueue, resultCount, seenFormations, positionLocks);
                    
                    // 백트래킹
                    usedPlayers.remove(player1.id());
                    usedPlayers.remove(player2.id());
                    teamA.remove(currentPosition);
                    teamB.remove(currentPosition);
                }
                
                // 경우 2: player1 -> Team B, player2 -> Team A
                if (teamA.size() < 5 && teamB.size() < 5) {
                    teamA.put(currentPosition, player2);
                    teamB.put(currentPosition, player1);
                    usedPlayers.add(player1.id());
                    usedPlayers.add(player2.id());
                    
                    // 다음 포지션으로 재귀
                    backtrack(positions, positionIndex + 1, teamA, teamB, usedPlayers,
                            playersByPosition, constraints, allSelectedPlayers, resultQueue, resultCount, seenFormations, positionLocks);
                    
                    // 백트래킹
                    usedPlayers.remove(player1.id());
                    usedPlayers.remove(player2.id());
                    teamA.remove(currentPosition);
                    teamB.remove(currentPosition);
                }
                return;
            } else if (lockedPlayers.size() == 1) {
                // 고정된 선수가 1명이면 Team A 또는 Team B에 배치 가능
                PlayerDto lockedPlayer = lockedPlayers.get(0);
                
                // Team A에 배치 시도
                if (teamA.size() < 5) {
                    teamA.put(currentPosition, lockedPlayer);
                    usedPlayers.add(lockedPlayer.id());
                    
                    // Team B용 선수 선택 (고정된 선수와 다른 선수)
                    List<PlayerDto> availableForB = new ArrayList<>();
                    for (PlayerDto player : playersByPosition.get(currentPosition)) {
                        if (!player.id().equals(lockedPlayer.id()) && !usedPlayers.contains(player.id())) {
                            availableForB.add(player);
                        }
                    }
                    
                    for (PlayerDto playerB : availableForB) {
                        if (teamB.size() < 5) {
                            teamB.put(currentPosition, playerB);
                            usedPlayers.add(playerB.id());
                            
                            // 다음 포지션으로 재귀
                            backtrack(positions, positionIndex + 1, teamA, teamB, usedPlayers,
                                    playersByPosition, constraints, allSelectedPlayers, resultQueue, resultCount, seenFormations, positionLocks);
                            
                            // 백트래킹: Team B에서 제거
                            usedPlayers.remove(playerB.id());
                            teamB.remove(currentPosition);
                        }
                    }
                    
                    // 백트래킹: Team A에서 제거
                    usedPlayers.remove(lockedPlayer.id());
                    teamA.remove(currentPosition);
                }
                
                // Team B에 배치 시도
                if (teamB.size() < 5) {
                    teamB.put(currentPosition, lockedPlayer);
                    usedPlayers.add(lockedPlayer.id());
                    
                    // Team A용 선수 선택 (고정된 선수와 다른 선수)
                    List<PlayerDto> availableForA = new ArrayList<>();
                    for (PlayerDto player : playersByPosition.get(currentPosition)) {
                        if (!player.id().equals(lockedPlayer.id()) && !usedPlayers.contains(player.id())) {
                            availableForA.add(player);
                        }
                    }
                    
                    for (PlayerDto playerA : availableForA) {
                        if (teamA.size() < 5) {
                            teamA.put(currentPosition, playerA);
                            usedPlayers.add(playerA.id());
                            
                            // 다음 포지션으로 재귀
                            backtrack(positions, positionIndex + 1, teamA, teamB, usedPlayers,
                                    playersByPosition, constraints, allSelectedPlayers, resultQueue, resultCount, seenFormations, positionLocks);
                            
                            // 백트래킹: Team A에서 제거
                            usedPlayers.remove(playerA.id());
                            teamA.remove(currentPosition);
                        }
                    }
                    
                    // 백트래킹: Team B에서 제거
                    usedPlayers.remove(lockedPlayer.id());
                    teamB.remove(currentPosition);
                }
                return;
            }
        }
        
        // 포지션 고정이 없으면 기존 로직 사용
        List<PlayerDto> availablePlayers = playersByPosition.get(currentPosition);
        
        if (availablePlayers == null || availablePlayers.isEmpty()) {
            return; // 이 포지션에 가능한 선수가 없으면 가지치기
        }

        // 각 포지션마다 Team A와 Team B에 각각 1명씩 배치해야 함
        // 사용 가능한 선수들 중에서 Team A용과 Team B용을 선택
        List<PlayerDto> unusedPlayers = new ArrayList<>();
        for (PlayerDto player : availablePlayers) {
            if (!usedPlayers.contains(player.id())) {
                unusedPlayers.add(player);
            }
        }

        // Team A와 Team B에 각각 1명씩 배치
        // Team A용 선수 선택
        for (int i = 0; i < unusedPlayers.size(); i++) {
            PlayerDto playerA = unusedPlayers.get(i);
            
            // Team A에 배치 (5명 미만일 때만)
            if (teamA.size() >= 5) {
                continue;
            }
            
            teamA.put(currentPosition, playerA);
            usedPlayers.add(playerA.id());
            
            // Team B용 선수 선택 (playerA와 다른 선수)
            for (int j = 0; j < unusedPlayers.size(); j++) {
                if (i == j) continue; // 같은 선수는 선택 불가
                
                PlayerDto playerB = unusedPlayers.get(j);
                
                // Team B에 배치 (5명 미만일 때만)
                if (teamB.size() >= 5) {
                    continue;
                }
                
                teamB.put(currentPosition, playerB);
                usedPlayers.add(playerB.id());
                
                            // 다음 포지션으로 재귀
                            backtrack(positions, positionIndex + 1, teamA, teamB, usedPlayers,
                                    playersByPosition, constraints, allSelectedPlayers, resultQueue, resultCount, seenFormations, positionLocks);
                
                // 백트래킹: Team B에서 제거
                usedPlayers.remove(playerB.id());
                teamB.remove(currentPosition);
            }
            
            // 백트래킹: Team A에서 제거
            usedPlayers.remove(playerA.id());
            teamA.remove(currentPosition);
        }
    }

    private boolean validateConstraints(
            Map<Position, PlayerDto> teamA,
            Map<Position, PlayerDto> teamB,
            ConstraintDto constraints
    ) {
        if (constraints == null) {
            return true;
        }

        Set<String> teamAPlayerIds = new HashSet<>();
        Set<String> teamBPlayerIds = new HashSet<>();
        
        for (PlayerDto player : teamA.values()) {
            teamAPlayerIds.add(player.id());
        }
        for (PlayerDto player : teamB.values()) {
            teamBPlayerIds.add(player.id());
        }

        // Ally Group 확인: 같은 그룹의 선수들은 같은 팀에 있어야 함
        if (constraints.allyGroups() != null) {
            for (Set<String> allyGroup : constraints.allyGroups()) {
                boolean inTeamA = teamAPlayerIds.containsAll(allyGroup);
                boolean inTeamB = teamBPlayerIds.containsAll(allyGroup);
                
                if (!inTeamA && !inTeamB) {
                    // 그룹의 일부만 같은 팀에 있으면 안됨
                    long countInTeamA = allyGroup.stream().filter(teamAPlayerIds::contains).count();
                    long countInTeamB = allyGroup.stream().filter(teamBPlayerIds::contains).count();
                    
                    if (countInTeamA > 0 && countInTeamB > 0) {
                        return false; // 그룹이 분리되어 있음
                    }
                }
            }
        }

        // Enemy Group 확인: 다른 그룹의 선수들은 다른 팀에 있어야 함
        if (constraints.enemyGroups() != null) {
            for (ConstraintDto.Pair<String, String> enemyPair : constraints.enemyGroups()) {
                String player1 = enemyPair.first();
                String player2 = enemyPair.second();
                
                boolean player1InTeamA = teamAPlayerIds.contains(player1);
                boolean player1InTeamB = teamBPlayerIds.contains(player1);
                boolean player2InTeamA = teamAPlayerIds.contains(player2);
                boolean player2InTeamB = teamBPlayerIds.contains(player2);
                
                // 같은 팀에 있으면 안됨
                if ((player1InTeamA && player2InTeamA) || (player1InTeamB && player2InTeamB)) {
                    return false;
                }
            }
        }

        return true;
    }

    private TeamDto buildTeam(String teamName, Map<Position, PlayerDto> team) {
        List<PlayerAssignmentDto> assignments = new ArrayList<>();
        int totalMmr = 0;

        for (Map.Entry<Position, PlayerDto> entry : team.entrySet()) {
            Position position = entry.getKey();
            PlayerDto player = entry.getValue();
            int mmr = player.mmrByPosition().get(position);
            
            assignments.add(new PlayerAssignmentDto(
                    player.id(),
                    player.name(),
                    position,
                    mmr
            ));
            totalMmr += mmr;
        }

        // 포지션 순서대로 정렬
        assignments.sort(Comparator.comparing(PlayerAssignmentDto::position));

        return new TeamDto(teamName, assignments, totalMmr);
    }

    /**
     * 팀 조합을 정규화된 키로 변환
     * Team A와 Team B를 완전히 바꾼 경우만 같은 조합으로 인식
     * 두 가지 키를 생성하여 더 작은 것을 사용 (정규화)
     */
    private String normalizeTeamFormationWithFullTeam(Map<Position, PlayerDto> teamA, Map<Position, PlayerDto> teamB) {
        // 원본 키 생성
        String key1 = generateTeamKey(teamA, teamB);
        
        // Team A와 Team B를 바꾼 키 생성
        String key2 = generateTeamKey(teamB, teamA);
        
        // 더 작은 키를 반환 (정규화)
        return key1.compareTo(key2) < 0 ? key1 : key2;
    }
    
    /**
     * 팀 조합을 키로 변환 (정규화하지 않음)
     */
    private String generateTeamKey(Map<Position, PlayerDto> teamA, Map<Position, PlayerDto> teamB) {
        List<String> positionKeys = new ArrayList<>();
        
        for (Position position : Position.values()) {
            PlayerDto playerA = teamA.get(position);
            PlayerDto playerB = teamB.get(position);
            
            if (playerA != null && playerB != null) {
                // Team A와 Team B를 구분하여 키 생성
                positionKeys.add(position.name() + ":A:" + playerA.id() + ",B:" + playerB.id());
            }
        }
        
        // 포지션 순서대로 정렬해서 키 생성
        positionKeys.sort(String::compareTo);
        return String.join("|", positionKeys);
    }
}

