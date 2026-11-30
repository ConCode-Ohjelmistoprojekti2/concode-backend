package concode.backend.project.dto;

import java.util.Set;

public record SurvivalRequest(Integer decade, String genre, Set<String> playedVideoIds) {
}
