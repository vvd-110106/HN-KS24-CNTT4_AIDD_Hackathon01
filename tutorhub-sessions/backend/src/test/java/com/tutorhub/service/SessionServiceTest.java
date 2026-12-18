package com.tutorhub.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tutorhub.dto.CreateSessionRequest;
import com.tutorhub.exception.ApiException;
import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.Student;
import com.tutorhub.model.Subject;
import com.tutorhub.model.Tutor;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.repository.StudentRepository;
import com.tutorhub.repository.TutorRepository;
import com.tutorhub.repository.TutoringSessionRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {
  private static final String TEST_TODAY_RAW = "2026-06-15";
  private static final LocalDate TEST_TODAY = LocalDate.parse(TEST_TODAY_RAW);

  @Mock private TutoringSessionRepository sessionRepository;
  @Mock private TutorRepository tutorRepository;
  @Mock private StudentRepository studentRepository;

  private SessionService sessionService;

  @BeforeEach
  void setUp() {
    sessionService = new SessionService(sessionRepository, tutorRepository, studentRepository, TEST_TODAY_RAW);
  }

  private Tutor buildTutor(Long id, int hourlyRate) {
    Tutor tutor = new Tutor();
    tutor.setId(id);
    tutor.setName("Tutor " + id);
    tutor.setSubject(Subject.MATH);
    tutor.setHourlyRate(hourlyRate);
    return tutor;
  }

  private Student buildStudent(Long id, int weeklyHourLimit, int points) {
    Student student = new Student();
    student.setId(id);
    student.setName("Student " + id);
    student.setWeeklyHourLimit(weeklyHourLimit);
    student.setPoints(points);
    return student;
  }

  private TutoringSession buildSession(
      Long id, Tutor tutor, Student student, LocalDate date, LocalTime startTime, int hours, SessionStatus status) {
    TutoringSession session = new TutoringSession();
    session.setId(id);
    session.setTutor(tutor);
    session.setStudent(student);
    session.setSessionDate(date);
    session.setStartTime(startTime);
    session.setHours(hours);
    session.setPrice(hours * tutor.getHourlyRate());
    session.setStatus(status);
    return session;
  }

  @Test
  void listSessions_queriesInSessionDateDescStartTimeAscIdAscOrder() {
    Tutor tutor = buildTutor(101L, 180000);
    Student student = buildStudent(201L, 8, 50);
    TutoringSession earlyLowId = buildSession(301L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    TutoringSession earlyHighId = buildSession(303L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 1, SessionStatus.PENDING);
    TutoringSession late = buildSession(302L, tutor, student, TEST_TODAY, LocalTime.of(18, 0), 2, SessionStatus.PENDING);

    when(sessionRepository.findAllByOrderBySessionDateDescStartTimeAscIdAsc())
        .thenReturn(List.of(earlyLowId, earlyHighId, late));

    List<TutoringSession> result = sessionService.listSessions(null, null);

    assertThat(result).extracting(TutoringSession::getId).containsExactly(301L, 303L, 302L);
    verify(sessionRepository).findAllByOrderBySessionDateDescStartTimeAscIdAsc();
  }

  @Test
  void listSessions_filtersByStudentIdAndStatusWhilePreservingOrder() {
    Tutor tutor = buildTutor(101L, 200000);
    Student studentA = buildStudent(201L, 8, 0);
    Student studentB = buildStudent(202L, 6, 0);
    TutoringSession s1 = buildSession(310L, tutor, studentA, TEST_TODAY.plusDays(1), LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    TutoringSession s2 = buildSession(311L, tutor, studentB, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    TutoringSession s3 = buildSession(312L, tutor, studentA, TEST_TODAY, LocalTime.of(14, 0), 1, SessionStatus.PENDING);
    TutoringSession s4 = buildSession(313L, tutor, studentA, TEST_TODAY.minusDays(1), LocalTime.of(10, 0), 2, SessionStatus.CONFIRMED);

    when(studentRepository.existsById(201L)).thenReturn(true);
    when(sessionRepository.findAllByOrderBySessionDateDescStartTimeAscIdAsc())
        .thenReturn(List.of(s1, s2, s3, s4));

    List<TutoringSession> result = sessionService.listSessions("CONFIRMED", "201");

    assertThat(result).extracting(TutoringSession::getId).containsExactly(310L, 313L);
  }

  @Test
  void listSessions_filtersByStudentIdOnly() {
    Tutor tutor = buildTutor(101L, 200000);
    Student studentA = buildStudent(201L, 8, 0);
    Student studentB = buildStudent(202L, 6, 0);
    TutoringSession s1 = buildSession(310L, tutor, studentA, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    TutoringSession s2 = buildSession(311L, tutor, studentB, TEST_TODAY, LocalTime.of(10, 0), 1, SessionStatus.PENDING);
    TutoringSession s3 = buildSession(312L, tutor, studentA, TEST_TODAY, LocalTime.of(16, 0), 1, SessionStatus.PENDING);

    when(studentRepository.existsById(201L)).thenReturn(true);
    when(sessionRepository.findAllByOrderBySessionDateDescStartTimeAscIdAsc())
        .thenReturn(List.of(s1, s2, s3));

    List<TutoringSession> result = sessionService.listSessions("", "201");

    assertThat(result).extracting(TutoringSession::getId).containsExactly(310L, 312L);
  }

  @Test
  void listSessions_rejectsNonPositiveOrMalformedStudentIdWith400() {
    for (String badId : List.of("abc", "0", "-3", "1.5", " 2 ")) {
      assertThatThrownBy(() -> sessionService.listSessions(null, badId))
          .isInstanceOf(ApiException.class)
          .extracting(ex -> ((ApiException) ex).getStatus())
          .isEqualTo(HttpStatus.BAD_REQUEST);
    }
  }

  @Test
  void listSessions_throws404WhenStudentDoesNotExist() {
    when(studentRepository.existsById(999L)).thenReturn(false);

    assertThatThrownBy(() -> sessionService.listSessions(null, "999"))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void listSessions_checks400Before404WhenStatusInvalidAndStudentMissing() {
    assertThatThrownBy(() -> sessionService.listSessions("UNKNOWN", "999"))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void confirmSession_confirmsPendingSessionOnToday() {
    Tutor tutor = buildTutor(101L, 180000);
    Student student = buildStudent(201L, 6, 0);
    TutoringSession session = buildSession(401L, tutor, student, TEST_TODAY, LocalTime.of(15, 0), 2, SessionStatus.PENDING);

    when(sessionRepository.findById(401L)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));

    TutoringSession confirmed = sessionService.confirmSession(401L);

    assertThat(confirmed.getStatus()).isEqualTo(SessionStatus.CONFIRMED);
    verify(sessionRepository).save(session);
  }

  @Test
  void confirmSession_confirmsPendingSessionInFuture() {
    Tutor tutor = buildTutor(101L, 180000);
    Student student = buildStudent(201L, 6, 0);
    TutoringSession session = buildSession(402L, tutor, student, TEST_TODAY.plusDays(2), LocalTime.of(10, 0), 2, SessionStatus.PENDING);

    when(sessionRepository.findById(402L)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));

    TutoringSession confirmed = sessionService.confirmSession(402L);

    assertThat(confirmed.getStatus()).isEqualTo(SessionStatus.CONFIRMED);
  }

  @Test
  void confirmSession_rejectsNonPositiveIdWith400() {
    assertThatThrownBy(() -> sessionService.confirmSession(0L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);

    assertThatThrownBy(() -> sessionService.confirmSession(-4L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void confirmSession_throws404WhenSessionNotFound() {
    when(sessionRepository.findById(888L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> sessionService.confirmSession(888L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void confirmSession_rejectsNonPendingStatusesWith409() {
    Tutor tutor = buildTutor(101L, 180000);
    Student student = buildStudent(201L, 6, 0);

    for (SessionStatus status : List.of(SessionStatus.CONFIRMED, SessionStatus.COMPLETED, SessionStatus.CANCELLED)) {
      TutoringSession session = buildSession(410L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(10, 0), 2, status);
      when(sessionRepository.findById(410L)).thenReturn(Optional.of(session));

      assertThatThrownBy(() -> sessionService.confirmSession(410L))
          .isInstanceOf(ApiException.class)
          .extracting(ex -> ((ApiException) ex).getStatus())
          .isEqualTo(HttpStatus.CONFLICT);
    }
  }

  @Test
  void confirmSession_rejectsPastPendingSessionWith409() {
    Tutor tutor = buildTutor(101L, 180000);
    Student student = buildStudent(201L, 6, 0);
    TutoringSession pastSession =
        buildSession(420L, tutor, student, TEST_TODAY.minusDays(1), LocalTime.of(14, 0), 2, SessionStatus.PENDING);

    when(sessionRepository.findById(420L)).thenReturn(Optional.of(pastSession));

    assertThatThrownBy(() -> sessionService.confirmSession(420L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);
  }

  @Test
  void createSession_preservesBookingValidationAndPriceCalculation() {
    Tutor tutor = buildTutor(101L, 210000);
    Student student = buildStudent(201L, 6, 0);
    LocalDate targetDate = TEST_TODAY.plusDays(1);

    CreateSessionRequest req = new CreateSessionRequest();
    req.setTutorId(101L);
    req.setStudentId(201L);
    req.setSessionDate(targetDate.toString());
    req.setStartTime("10:00");
    req.setHours(2);

    when(tutorRepository.findById(101L)).thenReturn(Optional.of(tutor));
    when(studentRepository.findById(201L)).thenReturn(Optional.of(student));
    when(sessionRepository.findByTutorIdAndSessionDateAndStatusNot(101L, targetDate, SessionStatus.CANCELLED))
        .thenReturn(List.of());
    when(sessionRepository.findByStudentIdAndSessionDateAndStatusNot(201L, targetDate, SessionStatus.CANCELLED))
        .thenReturn(List.of());
    when(sessionRepository.findByStudentIdAndSessionDateBetweenAndStatusNot(
            eq(201L), any(LocalDate.class), any(LocalDate.class), eq(SessionStatus.CANCELLED)))
        .thenReturn(List.of());
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));

    TutoringSession created = sessionService.createSession(req);

    assertThat(created.getStatus()).isEqualTo(SessionStatus.PENDING);
    assertThat(created.getPrice()).isEqualTo(420000);
    assertThat(created.getEndTime()).isEqualTo(LocalTime.of(12, 0));
  }

  @Test
  void createSession_rejectsWeeklyHourLimitExceededWith409() {
    Tutor tutor = buildTutor(101L, 210000);
    Student student = buildStudent(201L, 4, 0);
    LocalDate targetDate = TEST_TODAY.plusDays(1);
    TutoringSession existing = buildSession(500L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 3, SessionStatus.CONFIRMED);

    CreateSessionRequest req = new CreateSessionRequest();
    req.setTutorId(101L);
    req.setStudentId(201L);
    req.setSessionDate(targetDate.toString());
    req.setStartTime("10:00");
    req.setHours(2);

    when(tutorRepository.findById(101L)).thenReturn(Optional.of(tutor));
    when(studentRepository.findById(201L)).thenReturn(Optional.of(student));
    when(sessionRepository.findByTutorIdAndSessionDateAndStatusNot(101L, targetDate, SessionStatus.CANCELLED))
        .thenReturn(List.of());
    when(sessionRepository.findByStudentIdAndSessionDateAndStatusNot(201L, targetDate, SessionStatus.CANCELLED))
        .thenReturn(List.of());
    when(sessionRepository.findByStudentIdAndSessionDateBetweenAndStatusNot(
            eq(201L), any(LocalDate.class), any(LocalDate.class), eq(SessionStatus.CANCELLED)))
        .thenReturn(List.of(existing));

    assertThatThrownBy(() -> sessionService.createSession(req))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);
  }
}
