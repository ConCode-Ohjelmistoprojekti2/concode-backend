package concode.backend.project.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ScoreRequest {

    @NotNull
    @Min(0)
    @Digits(integer = 8, fraction = 2)
    private BigDecimal score;

    @NotBlank
    private String mode;
    private Integer scoringVersion;

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public Integer getScoringVersion() {
        return scoringVersion;
    }

    public void setScoringVersion(Integer scoringVersion) {
        this.scoringVersion = scoringVersion;
    }
}
