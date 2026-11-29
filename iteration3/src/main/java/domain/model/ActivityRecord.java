package domain.model;

import java.time.LocalDateTime;

public final class ActivityRecord {
    private final String activityId;
    private final LocalDateTime timestamp;
    private final String action;
    private final String targetType;
    private final String targetId;
    private final String outcome;

    public ActivityRecord(String activityId, LocalDateTime timestamp, String action,
            String targetType, String targetId, String outcome) {
        this.activityId = activityId;
        this.timestamp = timestamp;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.outcome = outcome;
    }
    public String activityId() { return activityId; }
    public LocalDateTime timestamp() { return timestamp; }
    public String action() { return action; }
    public String targetType() { return targetType; }
    public String targetId() { return targetId; }
    public String outcome() { return outcome; }
}
