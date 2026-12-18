
package org.ghizlane.creditservice.dto;

public class CreditDashboardDTO {

    private long pendingCount;
    private long acceptedCount;
    private long rejectedCount;
    private double averageDecisionDelay;

    public CreditDashboardDTO() {
    }

    public CreditDashboardDTO(
            long pendingCount,
            long acceptedCount,
            long rejectedCount,
            double averageDecisionDelay) {

        this.pendingCount = pendingCount;
        this.acceptedCount = acceptedCount;
        this.rejectedCount = rejectedCount;
        this.averageDecisionDelay = averageDecisionDelay;
    }

    public long getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(long pendingCount) {
        this.pendingCount = pendingCount;
    }

    public long getAcceptedCount() {
        return acceptedCount;
    }

    public void setAcceptedCount(long acceptedCount) {
        this.acceptedCount = acceptedCount;
    }

    public long getRejectedCount() {
        return rejectedCount;
    }

    public void setRejectedCount(long rejectedCount) {
        this.rejectedCount = rejectedCount;
    }

    public double getAverageDecisionDelay() {
        return averageDecisionDelay;
    }

    public void setAverageDecisionDelay(double averageDecisionDelay) {
        this.averageDecisionDelay = averageDecisionDelay;
    }
}
