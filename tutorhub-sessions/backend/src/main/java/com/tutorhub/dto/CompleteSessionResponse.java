package com.tutorhub.dto;

import com.tutorhub.model.TutoringSession;

public class CompleteSessionResponse {
  private final TutoringSession session;
  private final int studentPoints;
  private final long totalAmount;
  private final long maxPoints;

  public CompleteSessionResponse(
      TutoringSession session, int studentPoints, long totalAmount, long maxPoints) {
    this.session = session;
    this.studentPoints = studentPoints;
    this.totalAmount = totalAmount;
    this.maxPoints = maxPoints;
  }

  public TutoringSession getSession() { return session; }
  public int getStudentPoints() { return studentPoints; }
  public long getTotalAmount() { return totalAmount; }
  public long getMaxPoints() { return maxPoints; }
}
