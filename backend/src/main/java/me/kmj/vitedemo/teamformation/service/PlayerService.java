package me.kmj.vitedemo.teamformation.service;

import me.kmj.vitedemo.teamformation.dto.PlayerCreateRequest;
import me.kmj.vitedemo.teamformation.dto.PlayerDto;
import me.kmj.vitedemo.teamformation.dto.PlayerUpdateRequest;
import me.kmj.vitedemo.teamformation.enums.Position;
import me.kmj.vitedemo.teamformation.model.Player;
import me.kmj.vitedemo.teamformation.repository.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PlayerService {
    private static final Logger logger = LoggerFactory.getLogger(PlayerService.class);
    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Transactional
    public PlayerDto createPlayer(PlayerCreateRequest request) {
        validatePlayerData(request.mainPosition(), request.subPositions(), request.mmrByPosition());

        // 자동 증가 ID 생성
        String newId = generateNextPlayerId();

        Player player = new Player(
                newId,
                request.name(),
                request.mainPosition(),
                request.subPositions(),
                request.mmrByPosition()
        );

        Player saved = playerRepository.save(player);
        logger.info("Player created with auto-generated ID: id={}, name={}", saved.getId(), saved.getName());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    private String generateNextPlayerId() {
        List<Player> allPlayers = playerRepository.findAll();
        
        if (allPlayers.isEmpty()) {
            return "1";
        }

        // 숫자 ID만 추출하여 최대값 찾기
        int maxId = 0;
        for (Player player : allPlayers) {
            try {
                int id = Integer.parseInt(player.getId());
                if (id > maxId) {
                    maxId = id;
                }
            } catch (NumberFormatException e) {
                // 숫자가 아닌 ID는 무시
            }
        }

        return String.valueOf(maxId + 1);
    }

    @Transactional(readOnly = true)
    public List<PlayerDto> getAllPlayers() {
        return playerRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PlayerDto getPlayerById(String id) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Player with id " + id + " not found"));
        return toDto(player);
    }

    @Transactional
    public PlayerDto updatePlayer(String id, PlayerUpdateRequest request) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Player with id " + id + " not found"));

        validatePlayerData(request.mainPosition(), request.subPositions(), request.mmrByPosition());

        player.setName(request.name());
        player.setMainPosition(request.mainPosition());
        player.setSubPositions(request.subPositions());
        player.setMmrByPosition(request.mmrByPosition());

        Player updated = playerRepository.save(player);
        logger.info("Player updated successfully: id={}, name={}, mainPosition={}", 
                updated.getId(), updated.getName(), updated.getMainPosition());
        return toDto(updated);
    }

    @Transactional
    public void deletePlayer(String id) {
        if (!playerRepository.existsById(id)) {
            throw new IllegalArgumentException("Player with id " + id + " not found");
        }
        playerRepository.deleteById(id);
    }

    private void validatePlayerData(Position mainPosition, java.util.Set<Position> subPositions, java.util.Map<Position, Integer> mmrByPosition) {
        // 주포지션은 반드시 1개
        if (mainPosition == null) {
            throw new IllegalArgumentException("Main position is required");
        }

        // 서브포지션은 최대 4개
        if (subPositions != null && subPositions.size() > 4) {
            throw new IllegalArgumentException("Sub positions cannot exceed 4");
        }

        // 주포지션이 서브포지션에 포함되면 안됨
        if (subPositions != null && subPositions.contains(mainPosition)) {
            throw new IllegalArgumentException("Main position cannot be in sub positions");
        }

        // 모든 포지션의 MMR이 있어야 함
        if (mmrByPosition == null || mmrByPosition.size() != Position.values().length) {
            throw new IllegalArgumentException("MMR must be provided for all positions (TOP, JG, MID, ADC, SUP)");
        }

        for (Position position : Position.values()) {
            if (!mmrByPosition.containsKey(position)) {
                throw new IllegalArgumentException("MMR for position " + position + " is required");
            }
        }
    }

    private PlayerDto toDto(Player player) {
        return new PlayerDto(
                player.getId(),
                player.getName(),
                player.getMainPosition(),
                new java.util.HashSet<>(player.getSubPositions()),
                new java.util.HashMap<>(player.getMmrByPosition())
        );
    }
}

