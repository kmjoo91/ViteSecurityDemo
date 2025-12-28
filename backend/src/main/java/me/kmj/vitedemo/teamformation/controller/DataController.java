package me.kmj.vitedemo.teamformation.controller;

import me.kmj.vitedemo.teamformation.config.PlayerDataLoader;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/data")
public class DataController {
    private final PlayerDataLoader playerDataLoader;

    public DataController(PlayerDataLoader playerDataLoader) {
        this.playerDataLoader = playerDataLoader;
    }

    @PostMapping("/save")
    public ResponseEntity<String> savePlayersToFile() {
        try {
            playerDataLoader.savePlayersToFile();
            return ResponseEntity.ok("Players saved to file successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to save players: " + e.getMessage());
        }
    }
}

