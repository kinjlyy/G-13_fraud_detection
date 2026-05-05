package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Output of the Risk Scoring Engine.
 * Contains a 0-100 score, action decision, human-readable reasons,
 * and the metadata that was evaluated.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskResult {

    public enum Action {
        ALLOW,   // 0–30 → safe
        MFA,     // 31–70 → trigger OTP
        BLOCK    // 71–100 → lock account + alert
    }

    @Builder.Default
    private int score = 0;

    private Action action;

    @Builder.Default
    private List<String> reasons = new ArrayList<>();

    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();

    /**
     * Add points for a specific risk factor.
     * Score is capped at 100.
     */
    public void addRisk(int points, String reason) {
        this.score = Math.min(100, this.score + points);
        this.reasons.add(reason);
    }

    /**
     * Determine action based on final score.
     */
    public void resolveAction(int mfaThreshold, int blockThreshold) {
        if (this.score >= blockThreshold) {
            this.action = Action.BLOCK;
        } else if (this.score >= mfaThreshold) {
            this.action = Action.MFA;
        } else {
            this.action = Action.ALLOW;
        }
    }
}
