package com.tutorhub.service;

import com.tutorhub.dto.CompleteSessionRequest;
import com.tutorhub.dto.CompleteSessionResponse;
import com.tutorhub.dto.CreateSessionRequest;
import com.tutorhub.dto.ExtendSessionRequest;
import com.tutorhub.dto.ExtendSessionResponse;
import com.tutorhub.dto.ReportSummaryResponse;
import com.tutorhub.dto.SessionExtensionResponse;
import com.tutorhub.exception.ApiException;
import com.tutorhub.model.SessionExtension;
import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.Student;
import com.tutorhub.model.Tutor;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.repository.SessionExtensionRepository;
import com.tutorhub.repository.StudentRepository;
import com.tutorhub.repository.TutorRepository;
import com.tutorhub.repository.TutoringSessionRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionService {
  public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
  public static final LocalTime CLOSING_TIME = LocalTime.of(21, 0);
  public static final int MAX_BOOKED_HOURS = 3;
  public static final int MAX_EXTENSION_COUNT = 2;
  public static final int MAX_EXTRA_HOURS = 2;
  public static final int EVENING_START_HOUR = 18;
  public static final long EVENING_RATE_PERCENT = 150L;
  public static final long POINT_VALUE_VND = 1_000L;
  public static final long MAX_POINT_DISCOUNT_PERCENT = 30L;
  public static final long POINT_EARN_UNIT_VND = 10_000L;

  private final TutoringSessionRepository sessionRepository;
  private final TutorRepository tutorRepository;
  private final StudentRepository studentRepository;
  private final SessionExtensionRepository extensionRepository;
  private final String configuredToday;

  public SessionService(
      TutoringSessionRepository sessionRepository,
      TutorRepository tutorRepository,
      StudentRepository studentRepository,
      SessionExtensionRepository extensionRepository,
      @Value("${tutorhub.today:2026-12-23}") String configuredToday) {
    this.sessionRepository = sessionRepository;
    this.tutorRepository = tutorRepository;
    this.studentRepository = studentRepository;
    this.extensionRepository = extensionRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Tutor> listTutors() {
    return tutorRepository.findAllByOrderByIdAsc();
  }

  public List<Student> listStudents() {
    return studentRepository.findAllByOrderByIdAsc();
  }

  private Long parsePositiveId(String rawValue, String fieldName) {
    if (!rawValue.matches("^[1-9]\\d*$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a positive integer");
    }
    try {
      return Long.parseLong(rawValue);
    } catch (NumberFormatException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a positive integer");
    }
  }

  private void validatePositiveId(Long id, String fieldName) {
    if (id == null || id <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a positive integer");
    }
  }

  public List<TutoringSession> listSessions(String statusFilter, String rawStudentId) {
    SessionStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = SessionStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    Long studentId = null;
    if (rawStudentId != null && !rawStudentId.isEmpty()) {
      studentId = parsePositiveId(rawStudentId, "studentId");
    }

    if (studentId != null && !studentRepository.existsById(studentId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Student not found");
    }

    List<TutoringSession> sessions = sessionRepository.findAllByOrderBySessionDateDescStartTimeAscIdAsc();
    if (status != null) {
      final SessionStatus targetStatus = status;
      sessions = sessions.stream().filter(s -> s.getStatus() == targetStatus).toList();
    }
    if (studentId != null) {
      final Long targetStudentId = studentId;
      sessions = sessions.stream()
          .filter(s -> s.getStudent() != null && targetStudentId.equals(s.getStudent().getId()))
          .toList();
    }
    return sessions;
  }

  public TutoringSession confirmSession(Long sessionId) {
    validatePositiveId(sessionId, "id");
    TutoringSession session = sessionRepository.findById(sessionId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Session not found"));
    if (session.getStatus() != SessionStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING sessions can be confirmed");
    }
    if (session.getSessionDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot confirm a past session");
    }
    session.setStatus(SessionStatus.CONFIRMED);
    return sessionRepository.save(session);
  }

  public static long calculateExtraHoursFee(int hourlyRate, int oldEndHour, int extraHours) {
    long fee = 0L;
    long rate = hourlyRate;
    for (int i = 0; i < extraHours; i++) {
      int hourStart = oldEndHour + i;
      if (hourStart < EVENING_START_HOUR) {
        fee += rate;
      } else {
        fee += (rate * EVENING_RATE_PERCENT) / 100L;
      }
    }
    return fee;
  }

  @Transactional
  public ExtendSessionResponse extendSession(Long sessionId, ExtendSessionRequest request) {
    validatePositiveId(sessionId, "id");
    Integer extraHours = request == null ? null : request.getExtraHours();
    if (extraHours == null || extraHours < 1 || extraHours > MAX_EXTRA_HOURS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraHours must be 1 or 2");
    }

    TutoringSession session = sessionRepository.findById(sessionId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Session not found"));
    if (session.getStatus() != SessionStatus.PENDING && session.getStatus() != SessionStatus.CONFIRMED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING or CONFIRMED sessions can be extended");
    }
    LocalDate today = getToday();
    if (session.getSessionDate().isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot extend a past session");
    }
    if (session.getExtensionCount() >= MAX_EXTENSION_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "Session has reached the maximum of 2 extensions");
    }

    int startHour = session.getStartTime().getHour();
    int oldEndHour = startHour + session.getHours();
    int newHours = session.getHours() + extraHours;
    int newEndHour = startHour + newHours;
    if (newEndHour > CLOSING_TIME.getHour()) {
      throw new ApiException(HttpStatus.CONFLICT, "Extended session cannot end after 21:00");
    }

    Student student = session.getStudent();
    int otherHoursInWeek = bookedHoursInWeek(student.getId(), session.getSessionDate(), session.getId());
    if (otherHoursInWeek + newHours > student.getWeeklyHourLimit()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student weekly hour limit exceeded");
    }

    long fee = calculateExtraHoursFee(session.getTutor().getHourlyRate(), oldEndHour, extraHours);
    long updatedExtensionFee = (long) session.getExtensionFee() + fee;
    session.setHours(newHours);
    session.setExtensionCount(session.getExtensionCount() + 1);
    session.setExtensionFee((int) updatedExtensionFee);
    TutoringSession saved = sessionRepository.save(session);

    SessionExtension extension = new SessionExtension();
    extension.setSession(saved);
    extension.setOldEndTime(LocalTime.of(oldEndHour, 0));
    extension.setNewEndTime(LocalTime.of(newEndHour, 0));
    extension.setExtraHours(extraHours);
    extension.setFee(fee);
    extension.setCreatedDate(today);
    extensionRepository.save(extension);

    List<SessionExtensionResponse> history = extensionRepository
        .findBySessionIdOrderByIdAsc(saved.getId())
        .stream()
        .map(SessionExtensionResponse::from)
        .toList();
    return new ExtendSessionResponse(saved, fee, history);
  }

  @Transactional(readOnly = true)
  public List<SessionExtensionResponse> listSessionExtensions(Long sessionId) {
    validatePositiveId(sessionId, "id");
    if (!sessionRepository.existsById(sessionId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Session not found");
    }
    return extensionRepository.findBySessionIdOrderByIdAsc(sessionId)
        .stream()
        .map(SessionExtensionResponse::from)
        .toList();
  }

  @Transactional
  public CompleteSessionResponse completeSession(Long sessionId, CompleteSessionRequest request) {
    validatePositiveId(sessionId, "id");
    int pointsToUse = (request != null && request.getPointsToUse() != null) ? request.getPointsToUse() : 0;
    if (pointsToUse < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "pointsToUse must be a non-negative integer");
    }
    Integer requestedActualHours = (request != null) ? request.getActualHours() : null;
    if (requestedActualHours != null && requestedActualHours < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "actualHours must be between 1 and session hours");
    }

    TutoringSession session = sessionRepository.findById(sessionId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Session not found"));
    if (requestedActualHours != null && requestedActualHours > session.getHours()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "actualHours must be between 1 and session hours");
    }
    if (session.getStatus() != SessionStatus.CONFIRMED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only CONFIRMED sessions can be completed");
    }
    LocalDate today = getToday();
    if (session.getSessionDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot complete a future session");
    }

    int effectiveActualHours = (requestedActualHours != null) ? requestedActualHours : session.getHours();
    int missingHours = session.getHours() - effectiveActualHours;
    long shortenedDiscount = (long) missingHours * (long) session.getTutor().getHourlyRate();
    long totalAmount = (long) session.getPrice() + (long) session.getExtensionFee() - shortenedDiscount;
    long maxPoints = (totalAmount * MAX_POINT_DISCOUNT_PERCENT) / (100L * POINT_VALUE_VND);

    if ((long) pointsToUse > maxPoints) {
      throw new ApiException(HttpStatus.CONFLICT, "pointsToUse exceeds the 30% limit");
    }
    Student student = session.getStudent();
    if (pointsToUse > student.getPoints()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student does not have enough points");
    }

    long paidAmount = totalAmount - (long) pointsToUse * POINT_VALUE_VND;
    long pointsEarned = paidAmount / POINT_EARN_UNIT_VND;
    int newStudentPoints = student.getPoints() - pointsToUse + (int) pointsEarned;

    session.setStatus(SessionStatus.COMPLETED);
    session.setActualHours(effectiveActualHours);
    session.setPointsUsed(pointsToUse);
    session.setPaidAmount((int) paidAmount);
    session.setPointsEarned((int) pointsEarned);
    session.setCompletedDate(today);
    TutoringSession savedSession = sessionRepository.save(session);

    student.setPoints(newStudentPoints);
    studentRepository.save(student);

    return new CompleteSessionResponse(savedSession, newStudentPoints, totalAmount, maxPoints);
  }

  public ReportSummaryResponse getReportSummary(String rawFrom, String rawTo) {
    LocalDate fromDate = parseStrictDate(rawFrom, "from");
    LocalDate toDate = parseStrictDate(rawTo, "to");
    if (fromDate.isAfter(toDate)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "from must be on or before to");
    }

    List<TutoringSession> sessions = sessionRepository.findBySessionDateBetween(fromDate, toDate);
    long completedCount = 0L;
    long cancelledCount = 0L;
    long totalRevenue = 0L;
    for (TutoringSession session : sessions) {
      if (session.getStatus() == SessionStatus.COMPLETED) {
        completedCount++;
        totalRevenue += session.getPaidAmount();
      } else if (session.getStatus() == SessionStatus.CANCELLED) {
        cancelledCount++;
      }
    }

    long totalClosed = completedCount + cancelledCount;
    int cancelRate = totalClosed == 0L
        ? 0
        : (int) ((cancelledCount * 200L + totalClosed) / (2L * totalClosed));

    return new ReportSummaryResponse(
        fromDate.toString(),
        toDate.toString(),
        completedCount,
        cancelledCount,
        totalRevenue,
        cancelRate);
  }

  /** Hours of the student's sessions (not CANCELLED) in the Monday-Sunday week of the given date. */
  private int bookedHoursInWeek(Long studentId, LocalDate date, Long ignoredSessionId) {
    LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    LocalDate weekEnd = weekStart.plusDays(6);
    return sessionRepository
        .findByStudentIdAndSessionDateBetweenAndStatusNot(studentId, weekStart, weekEnd, SessionStatus.CANCELLED)
        .stream()
        .filter(s -> !s.getId().equals(ignoredSessionId))
        .mapToInt(TutoringSession::getHours)
        .sum();
  }

  public TutoringSession createSession(CreateSessionRequest request) {
    if (request == null || request.getTutorId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "tutorId is required");
    }
    if (request.getStudentId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "studentId is required");
    }
    Tutor tutor = tutorRepository.findById(request.getTutorId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Tutor not found"));
    Student student = studentRepository.findById(request.getStudentId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    LocalDate sessionDate = parseStrictDate(request.getSessionDate(), "sessionDate");
    if (sessionDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "sessionDate cannot be in the past");
    }
    String rawStart = request.getStartTime();
    if (rawStart == null || !rawStart.matches("^\\d{2}:00$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startTime must be a whole hour HH:00");
    }
    LocalTime startTime;
    try {
      startTime = LocalTime.parse(rawStart);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startTime is not a valid time");
    }
    Integer hours = request.getHours();
    if (hours == null || hours < 1 || hours > MAX_BOOKED_HOURS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "hours must be 1, 2 or 3");
    }
    if (startTime.isBefore(OPENING_TIME) || startTime.getHour() + hours > CLOSING_TIME.getHour()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A session must be between 08:00 and 21:00");
    }
    if (!sessionRepository.findByTutorIdAndSessionDateAndStatusNot(
        tutor.getId(), sessionDate, SessionStatus.CANCELLED).isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Tutor already has a session on this date");
    }
    if (!sessionRepository.findByStudentIdAndSessionDateAndStatusNot(
        student.getId(), sessionDate, SessionStatus.CANCELLED).isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student already has a session on this date");
    }
    if (bookedHoursInWeek(student.getId(), sessionDate, -1L) + hours > student.getWeeklyHourLimit()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student weekly hour limit exceeded");
    }

    TutoringSession session = new TutoringSession();
    session.setTutor(tutor);
    session.setStudent(student);
    session.setSessionDate(sessionDate);
    session.setStartTime(startTime);
    session.setHours(hours);
    session.setPrice(hours * tutor.getHourlyRate());
    session.setStatus(SessionStatus.PENDING);
    return sessionRepository.save(session);
  }
}
