package com.tutorhub.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tutorhub.dto.CompleteSessionResponse;
import com.tutorhub.dto.ExtendSessionResponse;
import com.tutorhub.dto.SessionExtensionResponse;
import com.tutorhub.exception.ApiException;
import com.tutorhub.exception.GlobalExceptionHandler;
import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.service.SessionService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SessionController.class)
@Import(GlobalExceptionHandler.class)
@TestPropertySource(properties = "tutorhub.today=2026-06-15")
class SessionControllerTest {
  @Autowired private MockMvc mockMvc;

  @MockBean private SessionService sessionService;

  @Test
  void listSessions_passesStatusAndStudentIdToService() throws Exception {
    when(sessionService.listSessions("CONFIRMED", "201")).thenReturn(List.of());

    mockMvc.perform(get("/api/sessions").param("status", "CONFIRMED").param("studentId", "201"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sessions").isArray());
  }

  @Test
  void confirmSession_returns400JsonErrorOnTypeMismatchPathVariable() throws Exception {
    mockMvc.perform(post("/api/sessions/abc/confirm"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isNotEmpty());
  }

  @Test
  void confirmSession_returns404JsonErrorWhenNotFound() throws Exception {
    when(sessionService.confirmSession(999L))
        .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Session not found"));

    mockMvc.perform(post("/api/sessions/999/confirm"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("Session not found"));
  }

  @Test
  void confirmSession_returns200WithConfirmedSession() throws Exception {
    TutoringSession confirmed = new TutoringSession();
    confirmed.setId(501L);
    confirmed.setStatus(SessionStatus.CONFIRMED);
    when(sessionService.confirmSession(501L)).thenReturn(confirmed);

    mockMvc.perform(post("/api/sessions/501/confirm"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.session.id").value(501))
        .andExpect(jsonPath("$.session.status").value("CONFIRMED"));
  }

  @Test
  void extendSession_returns200WithSessionFeeAndHistory() throws Exception {
    TutoringSession updated = new TutoringSession();
    updated.setId(602L);
    updated.setHours(4);
    updated.setExtensionCount(1);
    updated.setExtensionFee(450000);
    SessionExtensionResponse item =
        new SessionExtensionResponse(1L, 602L, LocalTime.of(17, 0), LocalTime.of(19, 0), 2, 450000L, LocalDate.of(2026, 6, 15));

    when(sessionService.extendSession(eq(602L), any()))
        .thenReturn(new ExtendSessionResponse(updated, 450000L, List.of(item)));

    mockMvc.perform(
            post("/api/sessions/602/extend")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"extraHours\":2}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fee").value(450000))
        .andExpect(jsonPath("$.session.hours").value(4))
        .andExpect(jsonPath("$.history[0].oldEndTime").value("17:00"))
        .andExpect(jsonPath("$.history[0].newEndTime").value("19:00"));
  }

  @Test
  void extendSession_returns400OnTypeMismatchPathVariable() throws Exception {
    mockMvc.perform(
            post("/api/sessions/abc/extend")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"extraHours\":1}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isNotEmpty());

    mockMvc.perform(
            post("/api/sessions/602/extend")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"extraHours\":1.5}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isNotEmpty());
  }

  @Test
  void listExtensions_returns200WithSessionIdAndExtensions() throws Exception {
    SessionExtensionResponse item =
        new SessionExtensionResponse(1L, 602L, LocalTime.of(17, 0), LocalTime.of(19, 0), 2, 450000L, LocalDate.of(2026, 6, 15));
    when(sessionService.listSessionExtensions(602L)).thenReturn(List.of(item));

    mockMvc.perform(get("/api/sessions/602/extensions"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sessionId").value(602))
        .andExpect(jsonPath("$.extensions[0].fee").value(450000));
  }

  @Test
  void completeSession_acceptsPointsToUseOrPointsUsedAliasAndReturnsUpdatedStudentPoints() throws Exception {
    TutoringSession completed = new TutoringSession();
    completed.setId(701L);
    completed.setStatus(SessionStatus.COMPLETED);
    completed.setPaidAmount(460000);
    completed.setPointsEarned(46);
    completed.setActualHours(2);

    when(sessionService.completeSession(eq(701L), any()))
        .thenReturn(new CompleteSessionResponse(completed, 46, 500000L, 150L));

    mockMvc.perform(
            post("/api/sessions/701/complete")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pointsUsed\":40}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.session.status").value("COMPLETED"))
        .andExpect(jsonPath("$.session.actualHours").value(2))
        .andExpect(jsonPath("$.studentPoints").value(46));
  }

  @Test
  void completeSession_rejectsDecimalOrNonIntegerPointsWith400() throws Exception {
    mockMvc.perform(
            post("/api/sessions/701/complete")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pointsToUse\":1.5}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isNotEmpty());

    mockMvc.perform(
            post("/api/sessions/701/complete")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pointsToUse\":\"abc\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isNotEmpty());
  }
}
