package com.tutorhub.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.tutorhub.model.Subject;
import com.tutorhub.model.Tutor;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.repository.SessionExtensionRepository;
import com.tutorhub.repository.StudentRepository;
import com.tutorhub.repository.TutorRepository;
import com.tutorhub.repository.TutoringSessionRepository;
import static org.mockito.Mockito.never;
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
  @Mock private SessionExtensionRepository extensionRepository;

  private SessionService sessionService;

  @BeforeEach
  void setUp() {
    sessionService =
        new SessionService(sessionRepository, tutorRepository, studentRepository, extensionRepository, TEST_TODAY_RAW);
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

  private ExtendSessionRequest extendReq(Integer extraHours) {
    ExtendSessionRequest req = new ExtendSessionRequest();
    req.setExtraHours(extraHours);
    return req;
  }

  @Test
  void extendSession_before1800Charges100PercentAndSavesHistory() {
    Tutor tutor = buildTutor(101L, 160000);
    Student student = buildStudent(201L, 10, 0);
    TutoringSession session =
        buildSession(601L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(14, 0), 2, SessionStatus.PENDING);

    when(sessionRepository.findById(601L)).thenReturn(Optional.of(session));
    when(sessionRepository.findByStudentIdAndSessionDateBetweenAndStatusNot(
            eq(201L), any(LocalDate.class), any(LocalDate.class), eq(SessionStatus.CANCELLED)))
        .thenReturn(List.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(extensionRepository.save(any(SessionExtension.class))).thenAnswer(inv -> {
      SessionExtension ext = inv.getArgument(0);
      ext.setId(901L);
      return ext;
    });
    when(extensionRepository.findBySessionIdOrderByIdAsc(601L)).thenAnswer(inv -> {
      SessionExtension ext = new SessionExtension();
      ext.setId(901L);
      ext.setSession(session);
      ext.setOldEndTime(LocalTime.of(16, 0));
      ext.setNewEndTime(LocalTime.of(17, 0));
      ext.setExtraHours(1);
      ext.setFee(160000L);
      ext.setCreatedDate(TEST_TODAY);
      return List.of(ext);
    });

    ExtendSessionResponse response = sessionService.extendSession(601L, extendReq(1));

    assertThat(response.getFee()).isEqualTo(160000L);
    assertThat(response.getSession().getPrice()).isEqualTo(320000);
    assertThat(response.getSession().getExtensionFee()).isEqualTo(160000);
    assertThat(response.getSession().getHours()).isEqualTo(3);
    assertThat(response.getSession().getExtensionCount()).isEqualTo(1);
    assertThat(response.getHistory()).hasSize(1);
    assertThat(response.getHistory().get(0).getOldEndTime()).isEqualTo(LocalTime.of(16, 0));
    assertThat(response.getHistory().get(0).getNewEndTime()).isEqualTo(LocalTime.of(17, 0));
  }

  @Test
  void extendSession_spanning1800Charges100Then150AndAllowsMoreThan3Hours() {
    Tutor tutor = buildTutor(102L, 180000);
    Student student = buildStudent(202L, 10, 0);
    TutoringSession session =
        buildSession(602L, tutor, student, TEST_TODAY.plusDays(2), LocalTime.of(15, 0), 2, SessionStatus.CONFIRMED);

    when(sessionRepository.findById(602L)).thenReturn(Optional.of(session));
    when(sessionRepository.findByStudentIdAndSessionDateBetweenAndStatusNot(
            eq(202L), any(LocalDate.class), any(LocalDate.class), eq(SessionStatus.CANCELLED)))
        .thenReturn(List.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(extensionRepository.save(any(SessionExtension.class))).thenAnswer(inv -> inv.getArgument(0));
    when(extensionRepository.findBySessionIdOrderByIdAsc(602L)).thenReturn(List.of());

    ExtendSessionResponse response = sessionService.extendSession(602L, extendReq(2));

    // 17:00-18:00 = 180000 (100%), 18:00-19:00 = 270000 (150%) => 450000
    assertThat(response.getFee()).isEqualTo(450000L);
    assertThat(response.getSession().getHours()).isEqualTo(4);
    assertThat(response.getSession().getEndTime()).isEqualTo(LocalTime.of(19, 0));
    assertThat(response.getSession().getPrice()).isEqualTo(360000);
    assertThat(response.getSession().getExtensionFee()).isEqualTo(450000);
    assertThat(response.getSession().getExtensionCount()).isEqualTo(1);
  }

  @Test
  void extendSession_endingExactlyAt2100AndExactlyAtWeeklyLimitIsAllowed() {
    Tutor tutor = buildTutor(103L, 220000);
    Student student = buildStudent(203L, 8, 0);
    TutoringSession other1 =
        buildSession(610L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 3, SessionStatus.COMPLETED);
    TutoringSession other2 =
        buildSession(611L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(10, 0), 3, SessionStatus.CONFIRMED);
    TutoringSession target =
        buildSession(603L, tutor, student, TEST_TODAY.plusDays(2), LocalTime.of(19, 0), 1, SessionStatus.CONFIRMED);

    when(sessionRepository.findById(603L)).thenReturn(Optional.of(target));
    when(sessionRepository.findByStudentIdAndSessionDateBetweenAndStatusNot(
            eq(203L), any(LocalDate.class), any(LocalDate.class), eq(SessionStatus.CANCELLED)))
        .thenReturn(List.of(other1, other2, target));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(extensionRepository.save(any(SessionExtension.class))).thenAnswer(inv -> inv.getArgument(0));
    when(extensionRepository.findBySessionIdOrderByIdAsc(603L)).thenReturn(List.of());

    ExtendSessionResponse response = sessionService.extendSession(603L, extendReq(1));

    // 20:00-21:00 = 150% of 220000 = 330000; week total = 3 + 3 + (1 + 1) = 8 == limit
    assertThat(response.getFee()).isEqualTo(330000L);
    assertThat(response.getSession().getEndTime()).isEqualTo(LocalTime.of(21, 0));
    assertThat(response.getSession().getHours()).isEqualTo(2);
  }

  @Test
  void extendSession_allowsTodaySession() {
    Tutor tutor = buildTutor(101L, 250000);
    Student student = buildStudent(201L, 6, 0);
    TutoringSession todaySession =
        buildSession(604L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 1, SessionStatus.PENDING);

    when(sessionRepository.findById(604L)).thenReturn(Optional.of(todaySession));
    when(sessionRepository.findByStudentIdAndSessionDateBetweenAndStatusNot(
            eq(201L), any(LocalDate.class), any(LocalDate.class), eq(SessionStatus.CANCELLED)))
        .thenReturn(List.of(todaySession));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(extensionRepository.save(any(SessionExtension.class))).thenAnswer(inv -> inv.getArgument(0));
    when(extensionRepository.findBySessionIdOrderByIdAsc(604L)).thenReturn(List.of());

    ExtendSessionResponse response = sessionService.extendSession(604L, extendReq(1));

    assertThat(response.getFee()).isEqualTo(250000L);
    assertThat(response.getSession().getHours()).isEqualTo(2);
  }

  @Test
  void extendSession_rejectsEndingAfter2100With409AndDoesNotPersist() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 10, 0);
    TutoringSession lateSession =
        buildSession(605L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(20, 0), 1, SessionStatus.PENDING);

    when(sessionRepository.findById(605L)).thenReturn(Optional.of(lateSession));

    assertThatThrownBy(() -> sessionService.extendSession(605L, extendReq(1)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);

    verify(sessionRepository, never()).save(any());
    verify(extensionRepository, never()).save(any());
  }

  @Test
  void extendSession_rejectsWeeklyLimitExceededWith409AndDoesNotPersist() {
    Tutor tutor = buildTutor(101L, 150000);
    Student student = buildStudent(201L, 6, 0);
    TutoringSession s1 = buildSession(620L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    TutoringSession s2 = buildSession(621L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(10, 0), 2, SessionStatus.PENDING);
    TutoringSession s3 = buildSession(622L, tutor, student, TEST_TODAY.plusDays(2), LocalTime.of(14, 0), 2, SessionStatus.CONFIRMED);

    when(sessionRepository.findById(622L)).thenReturn(Optional.of(s3));
    when(sessionRepository.findByStudentIdAndSessionDateBetweenAndStatusNot(
            eq(201L), any(LocalDate.class), any(LocalDate.class), eq(SessionStatus.CANCELLED)))
        .thenReturn(List.of(s1, s2, s3));

    assertThatThrownBy(() -> sessionService.extendSession(622L, extendReq(1)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);

    verify(sessionRepository, never()).save(any());
    verify(extensionRepository, never()).save(any());
  }

  @Test
  void extendSession_rejectsThirdExtensionWith409() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 10, 0);
    TutoringSession session =
        buildSession(606L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(10, 0), 3, SessionStatus.PENDING);
    session.setExtensionCount(2);

    when(sessionRepository.findById(606L)).thenReturn(Optional.of(session));

    assertThatThrownBy(() -> sessionService.extendSession(606L, extendReq(1)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);
  }

  @Test
  void extendSession_rejectsPastCompletedOrCancelledWith409() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 10, 0);

    TutoringSession past = buildSession(607L, tutor, student, TEST_TODAY.minusDays(1), LocalTime.of(10, 0), 2, SessionStatus.PENDING);
    when(sessionRepository.findById(607L)).thenReturn(Optional.of(past));
    assertThatThrownBy(() -> sessionService.extendSession(607L, extendReq(1)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);

    for (SessionStatus status : List.of(SessionStatus.COMPLETED, SessionStatus.CANCELLED)) {
      TutoringSession nonActive = buildSession(608L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(10, 0), 2, status);
      when(sessionRepository.findById(608L)).thenReturn(Optional.of(nonActive));
      assertThatThrownBy(() -> sessionService.extendSession(608L, extendReq(1)))
          .isInstanceOf(ApiException.class)
          .extracting(ex -> ((ApiException) ex).getStatus())
          .isEqualTo(HttpStatus.CONFLICT);
    }
  }

  @Test
  void extendSession_rejectsInvalidExtraHoursWith400Before404() {
    for (Integer bad : new Integer[] {null, 0, -1, 3}) {
      assertThatThrownBy(() -> sessionService.extendSession(999L, extendReq(bad)))
          .isInstanceOf(ApiException.class)
          .extracting(ex -> ((ApiException) ex).getStatus())
          .isEqualTo(HttpStatus.BAD_REQUEST);
    }
    assertThatThrownBy(() -> sessionService.extendSession(999L, null))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void extendSession_throws404WhenSessionMissing() {
    when(sessionRepository.findById(999L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> sessionService.extendSession(999L, extendReq(1)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void listSessionExtensions_returnsHistoryOr404() {
    when(sessionRepository.existsById(999L)).thenReturn(false);
    assertThatThrownBy(() -> sessionService.listSessionExtensions(999L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.NOT_FOUND);

    Tutor tutor = buildTutor(101L, 180000);
    Student student = buildStudent(201L, 10, 0);
    TutoringSession session = buildSession(602L, tutor, student, TEST_TODAY, LocalTime.of(15, 0), 4, SessionStatus.CONFIRMED);
    SessionExtension ext = new SessionExtension();
    ext.setId(1L);
    ext.setSession(session);
    ext.setOldEndTime(LocalTime.of(17, 0));
    ext.setNewEndTime(LocalTime.of(19, 0));
    ext.setExtraHours(2);
    ext.setFee(450000L);
    ext.setCreatedDate(TEST_TODAY);

    when(sessionRepository.existsById(602L)).thenReturn(true);
    when(extensionRepository.findBySessionIdOrderByIdAsc(602L)).thenReturn(List.of(ext));

    List<SessionExtensionResponse> list = sessionService.listSessionExtensions(602L);
    assertThat(list).hasSize(1);
    assertThat(list.get(0).getFee()).isEqualTo(450000L);
    assertThat(list.get(0).getSessionId()).isEqualTo(602L);
  }

  private CompleteSessionRequest completeReq(Integer pointsToUse, Integer actualHours) {
    CompleteSessionRequest req = new CompleteSessionRequest();
    req.setPointsToUse(pointsToUse);
    req.setActualHours(actualHours);
    return req;
  }

  @Test
  void completeSession_withPointsWithoutActualHoursCalculatesPaidEarnedAndUpdatesStudentPoints() {
    Tutor tutor = buildTutor(105L, 250000);
    Student student = buildStudent(202L, 8, 40);
    TutoringSession session =
        buildSession(701L, tutor, student, TEST_TODAY.minusDays(1), LocalTime.of(18, 0), 2, SessionStatus.CONFIRMED);

    when(sessionRepository.findById(701L)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

    CompleteSessionResponse response = sessionService.completeSession(701L, completeReq(40, null));

    assertThat(response.getTotalAmount()).isEqualTo(500000L);
    assertThat(response.getMaxPoints()).isEqualTo(150L);
    assertThat(response.getSession().getStatus()).isEqualTo(SessionStatus.COMPLETED);
    assertThat(response.getSession().getPointsUsed()).isEqualTo(40);
    assertThat(response.getSession().getPaidAmount()).isEqualTo(460000);
    assertThat(response.getSession().getPointsEarned()).isEqualTo(46);
    assertThat(response.getSession().getCompletedDate()).isEqualTo(TEST_TODAY);
    assertThat(response.getSession().getActualHours()).isEqualTo(2);
    assertThat(response.getStudentPoints()).isEqualTo(46);
    assertThat(student.getPoints()).isEqualTo(46);
  }

  @Test
  void completeSession_withNullRequestDefaultsToZeroPointsAndFullHours() {
    Tutor tutor = buildTutor(101L, 180000);
    Student student = buildStudent(201L, 6, 10);
    TutoringSession session =
        buildSession(702L, tutor, student, TEST_TODAY, LocalTime.of(15, 0), 2, SessionStatus.CONFIRMED);
    session.setExtensionFee(450000);

    when(sessionRepository.findById(702L)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

    CompleteSessionResponse response = sessionService.completeSession(702L, null);

    // price 360000 + extensionFee 450000 = 810000
    assertThat(response.getTotalAmount()).isEqualTo(810000L);
    assertThat(response.getMaxPoints()).isEqualTo(243L);
    assertThat(response.getSession().getPaidAmount()).isEqualTo(810000);
    assertThat(response.getSession().getPointsEarned()).isEqualTo(81);
    assertThat(response.getStudentPoints()).isEqualTo(91);
  }

  @Test
  void completeSession_withShortenedActualHoursReducesTotalAndRecalculatesCapAndPoints() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 6, 120);
    TutoringSession session =
        buildSession(703L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);

    when(sessionRepository.findById(703L)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

    CompleteSessionResponse response = sessionService.completeSession(703L, completeReq(0, 1));

    assertThat(response.getTotalAmount()).isEqualTo(200000L);
    assertThat(response.getMaxPoints()).isEqualTo(60L);
    assertThat(response.getSession().getPaidAmount()).isEqualTo(200000);
    assertThat(response.getSession().getPointsEarned()).isEqualTo(20);
    assertThat(response.getSession().getActualHours()).isEqualTo(1);
    assertThat(response.getStudentPoints()).isEqualTo(140);
  }

  @Test
  void completeSession_withShortenedActualHoursAndEveningExtensionRemainsNonNegativeAndUsesBaseRate() {
    Tutor tutor = buildTutor(103L, 180000);
    Student student = buildStudent(204L, 10, 300);
    TutoringSession session =
        buildSession(704L, tutor, student, TEST_TODAY, LocalTime.of(15, 0), 4, SessionStatus.CONFIRMED);
    session.setPrice(360000);
    session.setExtensionCount(1);
    session.setExtensionFee(450000); // 17:00-18:00 (180k) + 18:00-19:00 (270k)

    when(sessionRepository.findById(704L)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

    // actualHours=3 => missingHours=1 => discount=180000 => total=810000-180000=630000 => maxPoints=189
    CompleteSessionResponse response = sessionService.completeSession(704L, completeReq(189, 3));

    assertThat(response.getTotalAmount()).isEqualTo(630000L);
    assertThat(response.getMaxPoints()).isEqualTo(189L);
    assertThat(response.getSession().getPaidAmount()).isEqualTo(441000);
    assertThat(response.getSession().getPointsEarned()).isEqualTo(44);
    assertThat(response.getStudentPoints()).isEqualTo(300 - 189 + 44);
  }

  @Test
  void completeSession_allowsExactMaxPointsCap() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 6, 120);
    TutoringSession session =
        buildSession(705L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);

    when(sessionRepository.findById(705L)).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(TutoringSession.class))).thenAnswer(inv -> inv.getArgument(0));
    when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

    CompleteSessionResponse response = sessionService.completeSession(705L, completeReq(120, null));

    assertThat(response.getSession().getPaidAmount()).isEqualTo(280000);
    assertThat(response.getSession().getPointsEarned()).isEqualTo(28);
    assertThat(response.getStudentPoints()).isEqualTo(28);
  }

  @Test
  void completeSession_rejectsPointsOver30PercentOrOverBalanceWith409AndDoesNotUpdateStudent() {
    Tutor tutor = buildTutor(101L, 200000);
    Student richStudent = buildStudent(201L, 6, 500);
    TutoringSession s1 = buildSession(706L, tutor, richStudent, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    when(sessionRepository.findById(706L)).thenReturn(Optional.of(s1));

    // total 400000 -> maxPoints 120; trying 121 -> 409
    assertThatThrownBy(() -> sessionService.completeSession(706L, completeReq(121, null)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);

    Student poorStudent = buildStudent(202L, 6, 30);
    TutoringSession s2 = buildSession(707L, tutor, poorStudent, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    when(sessionRepository.findById(707L)).thenReturn(Optional.of(s2));

    // maxPoints 120, balance 30; trying 31 -> 409
    assertThatThrownBy(() -> sessionService.completeSession(707L, completeReq(31, null)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);

    verify(studentRepository, never()).save(any());
  }

  @Test
  void completeSession_rejectsFutureSessionOrNonConfirmedStatusWith409() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 6, 100);

    TutoringSession future = buildSession(708L, tutor, student, TEST_TODAY.plusDays(1), LocalTime.of(9, 0), 2, SessionStatus.CONFIRMED);
    when(sessionRepository.findById(708L)).thenReturn(Optional.of(future));
    assertThatThrownBy(() -> sessionService.completeSession(708L, completeReq(0, null)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.CONFLICT);

    for (SessionStatus status : List.of(SessionStatus.PENDING, SessionStatus.COMPLETED, SessionStatus.CANCELLED)) {
      TutoringSession nonConfirmed = buildSession(709L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 2, status);
      when(sessionRepository.findById(709L)).thenReturn(Optional.of(nonConfirmed));
      assertThatThrownBy(() -> sessionService.completeSession(709L, completeReq(0, null)))
          .isInstanceOf(ApiException.class)
          .extracting(ex -> ((ApiException) ex).getStatus())
          .isEqualTo(HttpStatus.CONFLICT);
    }

    verify(studentRepository, never()).save(any());
  }

  @Test
  void completeSession_rejectsInvalidPointsOrActualHoursWith400AndMissingSessionWith404() {
    assertThatThrownBy(() -> sessionService.completeSession(710L, completeReq(-1, null)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);

    assertThatThrownBy(() -> sessionService.completeSession(710L, completeReq(0, 0)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);

    when(sessionRepository.findById(999L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> sessionService.completeSession(999L, completeReq(0, null)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.NOT_FOUND);

    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 6, 100);
    TutoringSession pending = buildSession(711L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.PENDING);
    when(sessionRepository.findById(711L)).thenReturn(Optional.of(pending));
    // actualHours > hours must return 400 before 409 status check
    assertThatThrownBy(() -> sessionService.completeSession(711L, completeReq(0, 3)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void getReportSummary_roundsHalfUp1Cancelled7CompletedTo13AndSumsCompletedRevenue() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 8, 0);
    LocalDate from = TEST_TODAY.minusDays(10);
    LocalDate to = TEST_TODAY;

    java.util.List<TutoringSession> list = new java.util.ArrayList<>();
    for (int i = 1; i <= 7; i++) {
      TutoringSession comp = buildSession(800L + i, tutor, student, from.plusDays(i), LocalTime.of(9, 0), 2, SessionStatus.COMPLETED);
      comp.setPaidAmount(100000 * i);
      list.add(comp);
    }
    TutoringSession canc = buildSession(890L, tutor, student, from, LocalTime.of(10, 0), 2, SessionStatus.CANCELLED);
    canc.setPaidAmount(999999); // ignored for revenue
    list.add(canc);
    TutoringSession pending = buildSession(891L, tutor, student, to, LocalTime.of(14, 0), 2, SessionStatus.PENDING);
    TutoringSession confirmed = buildSession(892L, tutor, student, to, LocalTime.of(16, 0), 2, SessionStatus.CONFIRMED);
    list.add(pending);
    list.add(confirmed);

    when(sessionRepository.findBySessionDateBetween(from, to)).thenReturn(list);

    ReportSummaryResponse report = sessionService.getReportSummary(from.toString(), to.toString());

    assertThat(report.getCompletedCount()).isEqualTo(7L);
    assertThat(report.getCancelledCount()).isEqualTo(1L);
    assertThat(report.getTotalRevenue()).isEqualTo(2800000L);
    assertThat(report.getCancelRate()).isEqualTo(13);
  }

  @Test
  void getReportSummary_returnsZerosWhenNoCompletedOrCancelledSessions() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 8, 0);
    LocalDate from = TEST_TODAY;
    LocalDate to = TEST_TODAY.plusDays(5);
    TutoringSession pending = buildSession(895L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 1, SessionStatus.PENDING);

    when(sessionRepository.findBySessionDateBetween(from, to)).thenReturn(List.of(pending));

    ReportSummaryResponse report = sessionService.getReportSummary(from.toString(), to.toString());

    assertThat(report.getCompletedCount()).isEqualTo(0L);
    assertThat(report.getCancelledCount()).isEqualTo(0L);
    assertThat(report.getTotalRevenue()).isEqualTo(0L);
    assertThat(report.getCancelRate()).isEqualTo(0);
  }

  @Test
  void getReportSummary_rejectsInvalidOrInvertedDateRangeWith400() {
    assertThatThrownBy(() -> sessionService.getReportSummary("2026-06-20", "2026-06-10"))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);

    assertThatThrownBy(() -> sessionService.getReportSummary("2026-02-30", "2026-06-10"))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);

    assertThatThrownBy(() -> sessionService.getReportSummary(null, "2026-06-10"))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getStatus())
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  void getReportSummary_includesSingleDayBoundaryWhenFromEqualsTo() {
    Tutor tutor = buildTutor(101L, 200000);
    Student student = buildStudent(201L, 8, 0);
    TutoringSession completed = buildSession(898L, tutor, student, TEST_TODAY, LocalTime.of(9, 0), 2, SessionStatus.COMPLETED);
    completed.setPaidAmount(300000);
    TutoringSession cancelled = buildSession(899L, tutor, student, TEST_TODAY, LocalTime.of(14, 0), 2, SessionStatus.CANCELLED);

    when(sessionRepository.findBySessionDateBetween(TEST_TODAY, TEST_TODAY))
        .thenReturn(List.of(completed, cancelled));

    ReportSummaryResponse report = sessionService.getReportSummary(TEST_TODAY_RAW, TEST_TODAY_RAW);

    assertThat(report.getCompletedCount()).isEqualTo(1L);
    assertThat(report.getCancelledCount()).isEqualTo(1L);
    assertThat(report.getTotalRevenue()).isEqualTo(300000L);
    assertThat(report.getCancelRate()).isEqualTo(50);
  }
}
