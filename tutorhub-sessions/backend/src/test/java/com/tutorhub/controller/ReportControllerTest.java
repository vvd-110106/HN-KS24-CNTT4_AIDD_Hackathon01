package com.tutorhub.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tutorhub.dto.ReportSummaryResponse;
import com.tutorhub.exception.GlobalExceptionHandler;
import com.tutorhub.service.SessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReportController.class)
@Import(GlobalExceptionHandler.class)
@TestPropertySource(properties = "tutorhub.today=2026-06-15")
class ReportControllerTest {
  @Autowired private MockMvc mockMvc;

  @MockBean private SessionService sessionService;

  @Test
  void summary_returnsReportJson() throws Exception {
    when(sessionService.getReportSummary("2026-06-01", "2026-06-15"))
        .thenReturn(new ReportSummaryResponse("2026-06-01", "2026-06-15", 7L, 1L, 2800000L, 13));

    mockMvc.perform(get("/api/reports/summary").param("from", "2026-06-01").param("to", "2026-06-15"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completedCount").value(7))
        .andExpect(jsonPath("$.cancelledCount").value(1))
        .andExpect(jsonPath("$.totalRevenue").value(2800000))
        .andExpect(jsonPath("$.cancelRate").value(13));
  }

  @Test
  void summary_returns400JsonErrorWhenMissingRequiredQueryParam() throws Exception {
    mockMvc.perform(get("/api/reports/summary").param("from", "2026-06-01"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").isNotEmpty());
  }
}
