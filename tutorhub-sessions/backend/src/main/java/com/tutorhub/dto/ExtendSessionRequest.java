package com.tutorhub.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

public class ExtendSessionRequest {
  @JsonDeserialize(using = StrictIntegerDeserializer.class)
  private Integer extraHours;

  public Integer getExtraHours() { return extraHours; }
  public void setExtraHours(Integer extraHours) { this.extraHours = extraHours; }
}
