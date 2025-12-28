package me.kmj.vitedemo.teamformation.controller;

import me.kmj.vitedemo.teamformation.dto.TeamFormationRequest;
import me.kmj.vitedemo.teamformation.dto.TeamFormationResponse;
import me.kmj.vitedemo.teamformation.service.ConstraintService;
import me.kmj.vitedemo.teamformation.service.TeamFormationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/team-formation")
public class TeamFormationController {
    private final TeamFormationService teamFormationService;
    private final ConstraintService constraintService;

    public TeamFormationController(TeamFormationService teamFormationService, ConstraintService constraintService) {
        this.teamFormationService = teamFormationService;
        this.constraintService = constraintService;
    }

    @PostMapping
    public ResponseEntity<TeamFormationResponse> formTeams(@RequestBody TeamFormationRequest request) {
        try {
            // 제약조건 가져오기
            TeamFormationRequest finalRequest = request;
            if (request.constraints() == null) {
                // 제약조건이 없으면 현재 저장된 제약조건 사용
                finalRequest = new TeamFormationRequest(
                        request.playerIds(),
                        constraintService.getConstraints(),
                        request.positionLocks()
                );
            }
            
            TeamFormationResponse response = teamFormationService.formTeams(finalRequest);
            
            if (response.success()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(TeamFormationResponse.failure("Internal server error: " + e.getMessage()));
        }
    }
}

