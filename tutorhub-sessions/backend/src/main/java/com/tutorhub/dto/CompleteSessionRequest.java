package com.tutorhub.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

public class CompleteSessionRequest {
  @JsonAlias("pointsUsed")
  @JsonDeserialize(using = StrictIntegerDeserializer.class)
  private Integer pointsToUse;

  @JsonDeserialize(using = StrictIntegerDeserializer.class)
  private Integer actualHours;

  public Integer getPointsToUse() { return pointsToUse; }
  public void setPointsToUse(Integer pointsToUse) { this.pointsToUse = pointsToUse; }

  public Integer getActualHours() { return actualHours; }
  public void setActualHours(Integer actualHours) { this.actualHours = actualHours; }
}
