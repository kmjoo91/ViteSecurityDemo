package me.kmj.vitedemo.teamformation.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import me.kmj.vitedemo.teamformation.dto.PlayerCreateRequest;
import me.kmj.vitedemo.teamformation.dto.PlayerDto;
import me.kmj.vitedemo.teamformation.enums.Position;
import me.kmj.vitedemo.teamformation.service.PlayerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Order(1)
public class PlayerDataLoader implements ApplicationRunner, ApplicationListener<ContextClosedEvent> {
    private static final Logger logger = LoggerFactory.getLogger(PlayerDataLoader.class);
    private static final String DATA_FILE = "players.txt";
    private final PlayerService playerService;
    private final ObjectMapper objectMapper;
    private volatile boolean isSaving = false;
    private volatile boolean hasSaved = false;

    public PlayerDataLoader(PlayerService playerService, ObjectMapper objectMapper) {
        this.playerService = playerService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        loadPlayersFromFile();
    }

    private Path getDataFilePath() {
        // 항상 src/main/resources 경로를 사용 (build 디렉토리가 아닌 소스 디렉토리)
        // 현재 작업 디렉토리에서 backend 폴더를 찾아서 src/main/resources 경로 구성
        Path currentPath = Paths.get("").toAbsolutePath().normalize();
        
        // 현재 경로에서 "backend" 폴더를 찾기
        Path searchPath = currentPath;
        while (searchPath != null && searchPath.getFileName() != null) {
            if (searchPath.getFileName().toString().equals("backend")) {
                Path srcPath = searchPath.resolve("src").resolve("main").resolve("resources").resolve(DATA_FILE);
                // src 폴더가 존재하는지 확인
                if (Files.exists(srcPath.getParent())) {
                    return srcPath;
                }
            }
            searchPath = searchPath.getParent();
        }
        
        // backend 폴더를 찾지 못한 경우, 현재 경로 기준으로 시도
        // backend 폴더에서 실행 중인 경우
        if (currentPath.getFileName() != null && currentPath.getFileName().toString().equals("backend")) {
            return currentPath.resolve("src").resolve("main").resolve("resources").resolve(DATA_FILE);
        }
        
        // 프로젝트 루트에서 실행 중인 경우
        Path backendPath = currentPath.resolve("backend");
        if (Files.exists(backendPath)) {
            return backendPath.resolve("src").resolve("main").resolve("resources").resolve(DATA_FILE);
        }
        
        // 마지막 시도: 현재 경로의 상위 디렉토리들에서 backend 찾기
        searchPath = currentPath;
        for (int i = 0; i < 5 && searchPath != null; i++) {
            Path backend = searchPath.resolve("backend");
            if (Files.exists(backend)) {
                return backend.resolve("src").resolve("main").resolve("resources").resolve(DATA_FILE);
            }
            searchPath = searchPath.getParent();
        }
        
        // 모든 시도 실패 시 현재 경로 기준으로 반환
        logger.warn("Could not find backend directory, using current path: {}", currentPath);
        return currentPath.resolve("src").resolve("main").resolve("resources").resolve(DATA_FILE);
    }

    private void loadPlayersFromFile() {
        try {
            Path filePath = getDataFilePath();
            
            // jar 내부에 있는 경우 InputStream으로 읽기
            if (filePath.toString().contains(".jar!")) {
                loadFromResourceStream();
                return;
            }

            // resources 폴더에 파일이 없으면 생성
            if (!Files.exists(filePath)) {
                logger.info("Player data file not found. Creating empty file: {}", filePath);
                Files.createDirectories(filePath.getParent());
                Files.createFile(filePath);
                return;
            }

            // 파일 읽기
            String content = Files.readString(filePath);
            if (content == null || content.trim().isEmpty()) {
                logger.info("Player data file is empty. Starting with empty database.");
                return;
            }

            // JSON 배열로 파싱
            List<PlayerData> players = objectMapper.readValue(content, new TypeReference<List<PlayerData>>() {});

            // Player 생성
            int loadedCount = 0;
            for (PlayerData playerData : players) {
                try {
                    PlayerCreateRequest request = new PlayerCreateRequest(
                            playerData.name,
                            Position.valueOf(playerData.mainPosition),
                            convertToPositionSet(playerData.subPositions),
                            convertToMmrMap(playerData.mmrByPosition)
                    );
                    playerService.createPlayer(request);
                    loadedCount++;
                } catch (Exception e) {
                    logger.warn("Failed to load player {}: {}", playerData.id, e.getMessage());
                }
            }

            logger.info("Loaded {} players from file: {}", loadedCount, filePath);
        } catch (IOException e) {
            logger.error("Failed to load players from file", e);
        }
    }

    private void loadFromResourceStream() {
        try (var inputStream = getClass().getClassLoader().getResourceAsStream(DATA_FILE)) {
            if (inputStream == null) {
                logger.info("Player data file not found in resources. Starting with empty database.");
                return;
            }

            String content = new String(inputStream.readAllBytes());
            if (content == null || content.trim().isEmpty()) {
                logger.info("Player data file is empty. Starting with empty database.");
                return;
            }

            List<PlayerData> players = objectMapper.readValue(content, new TypeReference<List<PlayerData>>() {});

            int loadedCount = 0;
            for (PlayerData playerData : players) {
                try {
                    PlayerCreateRequest request = new PlayerCreateRequest(
                            playerData.name,
                            Position.valueOf(playerData.mainPosition),
                            convertToPositionSet(playerData.subPositions),
                            convertToMmrMap(playerData.mmrByPosition)
                    );
                    playerService.createPlayer(request);
                    loadedCount++;
                } catch (Exception e) {
                    logger.warn("Failed to load player {}: {}", playerData.id, e.getMessage());
                }
            }

            logger.info("Loaded {} players from resource stream", loadedCount);
        } catch (IOException e) {
            logger.error("Failed to load players from resource stream", e);
        }
    }

    @Transactional(readOnly = true)
    public void savePlayersToFile() {
        // 중복 저장 방지 (동시 실행 방지)
        synchronized (this) {
            if (isSaving) {
                System.out.println("=== Save already in progress, waiting... ===");
                logger.warn("Save already in progress, waiting...");
                // 이미 저장 중이면 잠시 대기 후 다시 시도
                try {
                    wait(1000); // 1초 대기
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (isSaving) {
                    System.out.println("=== Save still in progress, skipping ===");
                    return;
                }
            }
            isSaving = true;
        }
        
        try {
            System.out.println("=== Saving players to file ===");
            System.out.flush();
            logger.info("=== Saving players to file ===");
            
            // 읽기와 동일한 경로 사용
            Path filePath = getDataFilePath();
            
            System.out.println("Saving to file path: " + filePath);
            System.out.flush();
            logger.info("Saving to file path: {}", filePath);

            // 모든 Player 조회 (트랜잭션 내에서)
            List<PlayerDto> players = playerService.getAllPlayers();
            System.out.println("Retrieved " + players.size() + " players from database");
            System.out.flush();
            logger.info("Retrieved {} players from database", players.size());

            // PlayerData 리스트로 변환
            List<PlayerData> playerDataList = new ArrayList<>();
            for (PlayerDto player : players) {
                PlayerData data = new PlayerData();
                data.id = player.id();
                data.name = player.name();
                data.mainPosition = player.mainPosition().name();
                data.subPositions = player.subPositions().stream()
                        .map(Position::name)
                        .toList();
                data.mmrByPosition = player.mmrByPosition().entrySet().stream()
                        .collect(java.util.stream.Collectors.toMap(
                                e -> e.getKey().name(),
                                Map.Entry::getValue
                        ));
                playerDataList.add(data);
                logger.debug("Added player to save list: {} ({})", data.name, data.id);
            }

            // JSON으로 직렬화
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(playerDataList);

            // 파일에 쓰기 (동기적으로)
            Files.createDirectories(filePath.getParent());
            Files.writeString(filePath, json);
            
            // 파일이 실제로 쓰여졌는지 확인
            if (Files.exists(filePath)) {
                long fileSize = Files.size(filePath);
                System.out.println("Successfully saved " + playerDataList.size() + " players to file: " + filePath + " (size: " + fileSize + " bytes)");
                System.out.flush();
                logger.info("Successfully saved {} players to file: {} (size: {} bytes)", playerDataList.size(), filePath, fileSize);
                hasSaved = true; // 저장 완료 플래그 설정
            } else {
                System.err.println("ERROR: File was not created: " + filePath);
                System.err.flush();
                logger.error("File was not created: {}", filePath);
            }
        } catch (IOException e) {
            System.err.println("Failed to save players to file: " + e.getMessage());
            System.err.flush();
            e.printStackTrace();
            logger.error("Failed to save players to file", e);
        } catch (Exception e) {
            System.err.println("Unexpected error while saving players to file: " + e.getMessage());
            System.err.flush();
            e.printStackTrace();
            logger.error("Unexpected error while saving players to file", e);
        } finally {
            isSaving = false;
        }
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        System.out.println("=== ContextClosedEvent triggered, saving players to file ===");
        System.out.flush();
        logger.info("=== ContextClosedEvent triggered, saving players to file ===");
        // ContextClosedEvent는 Spring 컨텍스트가 닫히기 전에 발생하므로 저장 가능
        // 하지만 컨텍스트가 이미 닫히기 시작했을 수 있으므로 안전하게 처리
        try {
            if (!hasSaved) {
                savePlayersToFile();
            }
        } catch (Exception e) {
            System.err.println("Error saving in ContextClosedEvent: " + e.getMessage());
            System.err.flush();
            logger.error("Error saving in ContextClosedEvent", e);
        }
    }

    @PreDestroy
    public void onDestroy() {
        System.out.println("=== @PreDestroy called, saving players to file ===");
        System.out.flush();
        logger.info("=== @PreDestroy called, saving players to file ===");
        // @PreDestroy는 Bean이 소멸되기 전에 호출되므로 저장 가능
        try {
            if (!hasSaved) {
                savePlayersToFile();
            }
        } catch (Exception e) {
            System.err.println("Error saving in @PreDestroy: " + e.getMessage());
            System.err.flush();
            logger.error("Error saving in @PreDestroy", e);
        }
    }

    private Set<Position> convertToPositionSet(List<String> positionStrings) {
        if (positionStrings == null) {
            return Set.of();
        }
        return positionStrings.stream()
                .map(Position::valueOf)
                .collect(java.util.stream.Collectors.toSet());
    }

    private Map<Position, Integer> convertToMmrMap(Map<String, Integer> mmrMap) {
        if (mmrMap == null) {
            return Map.of();
        }
        return mmrMap.entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(
                        e -> Position.valueOf(e.getKey()),
                        Map.Entry::getValue
                ));
    }

    // JSON 직렬화를 위한 내부 클래스
    private static class PlayerData {
        public String id;
        public String name;
        public String mainPosition;
        public List<String> subPositions;
        public Map<String, Integer> mmrByPosition;
    }
}

