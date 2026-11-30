package concode.backend.project.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import concode.backend.project.dto.ChallengeResponse;
import concode.backend.project.dto.GuessRequest;
import concode.backend.project.dto.GuessResponse;
import concode.backend.project.dto.SurvivalRequest;
import concode.backend.project.dto.SurvivalSongGroup;
import concode.backend.project.service.SongService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final SongService songService;

    public ChallengeController(SongService songService) {
        this.songService = songService;
    }

    @GetMapping("/daily")
    public ChallengeResponse getDailyChallenge() {
        return songService.getDailyChallenge();
    }

    @GetMapping("/random")
    public ChallengeResponse getRandomChallenge() {
        return songService.getRandomChallenge();
    }

    @PostMapping("/random")
    public ResponseEntity<ChallengeResponse> getNextSurvivalChallenge(@RequestBody SurvivalRequest request) {
        return songService.getNextSurvivalChallenge(request)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/random/options")
    public List<SurvivalSongGroup> getSurvivalOptions() {
        return songService.getSurvivalOptions();
    }

    @PostMapping("/random/guess")
    public GuessResponse checkSurvivalGuess(@Valid @RequestBody GuessRequest request) {
        return songService.checkSurvivalGuess(request);
    }

    @PostMapping("/guess")
    public GuessResponse checkGuess(@Valid @RequestBody GuessRequest guessRequest) {
        return songService.checkGuess(guessRequest);
    }
}
