package domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ClinicStaff {
    private final String staffId;
    private final String role;
    private final List<ActivityRecord> activityRecords = new ArrayList<>();

    public ClinicStaff(String staffId, String role) {
        this.staffId = staffId;
        this.role = role;
    }
    public boolean canAccess(String action) { return action != null && !action.isBlank(); }
    public ActivityRecord logActivity(String action, String targetId) {
        return logActivity(action, "UNKNOWN", targetId);
    }
    public ActivityRecord logActivity(String action, String targetType, String targetId) {
        if (!canAccess(action)) throw new IllegalArgumentException("Action is required");
        ActivityRecord record = new ActivityRecord("ACT-" + staffId + "-" + (activityRecords.size() + 1),
                LocalDateTime.now(), action, targetType, targetId, "SUCCESS");
        activityRecords.add(record);
        return record;
    }
    public void restoreActivity(ActivityRecord record) { activityRecords.add(record); }
    public String staffId() { return staffId; }
    public String role() { return role; }
    public List<ActivityRecord> activityRecords() { return List.copyOf(activityRecords); }
}
