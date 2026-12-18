package com.tutorhub.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tutorhub.exception.ApiException;
import com.tutorhub.exception.GlobalExceptionHandler;
import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.service.SessionService;
import java.util.List;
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
}
