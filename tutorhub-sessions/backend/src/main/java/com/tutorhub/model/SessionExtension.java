package com.tutorhub.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "session_extensions")
public class SessionExtension {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(
      name = "session_id",
      nullable = false,
      foreignKey = @ForeignKey(name = "fk_session_extensions_session"))
  private TutoringSession session;

  @Column(name = "old_end_time", nullable = false)
  private LocalTime oldEndTime;

  @Column(name = "new_end_time", nullable = false)
  private LocalTime newEndTime;

  @Column(name = "extra_hours", nullable = false)
  private int extraHours;

  @Column(nullable = false)
  private long fee;

  @Column(name = "created_date", nullable = false)
  private LocalDate createdDate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public TutoringSession getSession() { return session; }
  public void setSession(TutoringSession session) { this.session = session; }

  public LocalTime getOldEndTime() { return oldEndTime; }
  public void setOldEndTime(LocalTime oldEndTime) { this.oldEndTime = oldEndTime; }

  public LocalTime getNewEndTime() { return newEndTime; }
  public void setNewEndTime(LocalTime newEndTime) { this.newEndTime = newEndTime; }

  public int getExtraHours() { return extraHours; }
  public void setExtraHours(int extraHours) { this.extraHours = extraHours; }

  public long getFee() { return fee; }
  public void setFee(long fee) { this.fee = fee; }

  public LocalDate getCreatedDate() { return createdDate; }
  public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }
}
