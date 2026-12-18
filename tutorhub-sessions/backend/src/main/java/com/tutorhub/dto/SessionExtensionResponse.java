package com.tutorhub.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tutorhub.model.SessionExtension;
import java.time.LocalDate;
import java.time.LocalTime;

public class SessionExtensionResponse {
  private final Long id;
  private final Long sessionId;

  @JsonFormat(pattern = "HH:mm")
  private final LocalTime oldEndTime;

  @JsonFormat(pattern = "HH:mm")
  private final LocalTime newEndTime;

  private final int extraHours;
  private final long fee;
  private final LocalDate createdDate;

  public SessionExtensionResponse(
      Long id,
      Long sessionId,
      LocalTime oldEndTime,
      LocalTime newEndTime,
      int extraHours,
      long fee,
      LocalDate createdDate) {
    this.id = id;
    this.sessionId = sessionId;
    this.oldEndTime = oldEndTime;
    this.newEndTime = newEndTime;
    this.extraHours = extraHours;
    this.fee = fee;
    this.createdDate = createdDate;
  }

  public static SessionExtensionResponse from(SessionExtension entity) {
    return new SessionExtensionResponse(
        entity.getId(),
        entity.getSession().getId(),
        entity.getOldEndTime(),
        entity.getNewEndTime(),
        entity.getExtraHours(),
        entity.getFee(),
        entity.getCreatedDate());
  }

  public Long getId() { return id; }
  public Long getSessionId() { return sessionId; }
  public LocalTime getOldEndTime() { return oldEndTime; }
  public LocalTime getNewEndTime() { return newEndTime; }
  public int getExtraHours() { return extraHours; }
  public long getFee() { return fee; }
  public LocalDate getCreatedDate() { return createdDate; }
}
