package com.tutorhub.dto;

public class ReportSummaryResponse {
  private final String from;
  private final String to;
  private final long completedCount;
  private final long cancelledCount;
  private final long totalRevenue;
  private final int cancelRate;

  public ReportSummaryResponse(
      String from,
      String to,
      long completedCount,
      long cancelledCount,
      long totalRevenue,
      int cancelRate) {
    this.from = from;
    this.to = to;
    this.completedCount = completedCount;
    this.cancelledCount = cancelledCount;
    this.totalRevenue = totalRevenue;
    this.cancelRate = cancelRate;
  }

  public String getFrom() { return from; }
  public String getTo() { return to; }
  public long getCompletedCount() { return completedCount; }
  public long getCancelledCount() { return cancelledCount; }
  public long getTotalRevenue() { return totalRevenue; }
  public int getCancelRate() { return cancelRate; }
}
