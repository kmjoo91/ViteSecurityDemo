package me.kmj.vitedemo.teamformation.controller;

import me.kmj.vitedemo.teamformation.dto.ConstraintDto;
import me.kmj.vitedemo.teamformation.service.ConstraintService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/constraints")
public class ConstraintController {
    private final ConstraintService constraintService;

    public ConstraintController(ConstraintService constraintService) {
        this.constraintService = constraintService;
    }

    @GetMapping
    public ResponseEntity<ConstraintDto> getConstraints() {
        ConstraintDto constraints = constraintService.getConstraints();
        return ResponseEntity.ok(constraints);
    }

    @PostMapping("/ally")
    public ResponseEntity<Void> addAllyGroup(@RequestBody Set<String> playerIds) {
        try {
            constraintService.addAllyGroup(playerIds);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/enemy")
    public ResponseEntity<Void> addEnemyGroup(@RequestBody EnemyGroupRequest request) {
        try {
            constraintService.addEnemyGroup(request.player1Id(), request.player2Id());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/ally")
    public ResponseEntity<Void> removeAllyGroup(@RequestBody Set<String> playerIds) {
        try {
            constraintService.removeAllyGroup(playerIds);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/enemy")
    public ResponseEntity<Void> removeEnemyGroup(@RequestBody EnemyGroupRequest request) {
        try {
            constraintService.removeEnemyGroup(request.player1Id(), request.player2Id());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping
    public ResponseEntity<Void> clearAllConstraints() {
        constraintService.clearAllConstraints();
        return ResponseEntity.ok().build();
    }

    public record EnemyGroupRequest(String player1Id, String player2Id) {}
}

