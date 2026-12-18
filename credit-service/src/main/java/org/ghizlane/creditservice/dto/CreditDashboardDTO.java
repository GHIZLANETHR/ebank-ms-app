package org.ghizlane.creditservice.dto;

public class CreditDashboardDTO {

    private long pendingCount;
    private long acceptedCount;
    private long rejectedCount;
    private long totalCount;
    // Délai moyen dépôt -> décision, en heures (précision à la minute)
    private double averageDecisionDelayHours;
    // Le même délai exprimé en minutes et en jours
    private double averageDecisionDelayMinutes;
    private double averageDecisionDelay;

    public CreditDashboardDTO() {
    }

    public CreditDashboardDTO(long pendingCount, long acceptedCount, long rejectedCount,
                              double averageDecisionDelayHours) {
        this.pendingCount = pendingCount;
        this.acceptedCount = acceptedCount;
        this.rejectedCount = rejectedCount;
        this.totalCount = pendingCount + acceptedCount + rejectedCount;
        this.averageDecisionDelayHours = Math.round(averageDecisionDelayHours * 100.0) / 100.0;
        this.averageDecisionDelayMinutes = Math.round(averageDecisionDelayHours * 60.0 * 100.0) / 100.0;
        this.averageDecisionDelay = Math.round(averageDecisionDelayHours / 24.0 * 100.0) / 100.0;
    }

    public long getPendingCount() { return pendingCount; }
    public void setPendingCount(long pendingCount) { this.pendingCount = pendingCount; }

    public long getAcceptedCount() { return acceptedCount; }
    public void setAcceptedCount(long acceptedCount) { this.acceptedCount = acceptedCount; }

    public long getRejectedCount() { return rejectedCount; }
    public void setRejectedCount(long rejectedCount) { this.rejectedCount = rejectedCount; }

    public long getTotalCount() { return totalCount; }
    public void setTotalCount(long totalCount) { this.totalCount = totalCount; }

    public double getAverageDecisionDelayHours() { return averageDecisionDelayHours; }
    public void setAverageDecisionDelayHours(double v) { this.averageDecisionDelayHours = v; }

    public double getAverageDecisionDelayMinutes() { return averageDecisionDelayMinutes; }
    public void setAverageDecisionDelayMinutes(double v) { this.averageDecisionDelayMinutes = v; }

    public double getAverageDecisionDelay() { return averageDecisionDelay; }
    public void setAverageDecisionDelay(double averageDecisionDelay) { this.averageDecisionDelay = averageDecisionDelay; }
}
