package com.bia.dev_bank.controllerTest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.bia.dev_bank.controller.TransactionController;
import com.bia.dev_bank.dto.transaction.TransactionRequest;
import com.bia.dev_bank.dto.transaction.TransactionResponse;
import com.bia.dev_bank.entity.enums.TransactionType;
import com.bia.dev_bank.security.CustomDetailService;
import com.bia.dev_bank.security.JwtUtil;
import com.bia.dev_bank.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TransactionController.class)
@ActiveProfiles("test")
class TransactionControllerTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @MockitoBean private JwtUtil jwtUtil;
  @MockitoBean private CustomDetailService customDetailService;
  @MockitoBean private TransactionService transactionService;

  private static TransactionResponse transaction(String amount) {
    return new TransactionResponse(
        1L,
        TransactionType.TRANSFER,
        new BigDecimal(amount),
        "Transferência",
        "123",
        "João",
        "456",
        "Maria",
        LocalDate.now());
  }

  @Test
  @WithMockUser
  void shouldCreateTransactionSuccessfully() throws Exception {
    when(transactionService.transfer(any(TransactionRequest.class), eq("123")))
        .thenReturn(transaction("100.0"));

    mockMvc
        .perform(
            post("/bia/transactions/123")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        new TransactionRequest(new BigDecimal("100.0"), "456"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.receiverName").value("Maria"));
  }

  @Test
  @WithMockUser
  void shouldGetTransactionById() throws Exception {
    when(transactionService.getTransaction(1L)).thenReturn(transaction("200.0"));

    mockMvc
        .perform(get("/bia/transactions/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.amount").value(200.0))
        .andExpect(jsonPath("$.receiverName").value("Maria"));
  }

  @Test
  @WithMockUser
  void shouldGetTransactionsByAccountNumber() throws Exception {
    when(transactionService.getStatement("123"))
        .thenReturn(List.of(transaction("50.0"), transaction("150.0")));

    mockMvc
        .perform(get("/bia/transactions/account/123"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].amount").value(50.0))
        .andExpect(jsonPath("$[1].amount").value(150.0));
  }

  @Test
  @WithMockUser
  void shouldGetTransactionsByAccountPageable() throws Exception {
    when(transactionService.getStatement(eq("12345"), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(transaction("100"))));

    mockMvc
        .perform(get("/bia/transactions/page").param("accountNumber", "12345"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].amount").value(100))
        .andExpect(jsonPath("$.page.totalElements").value(1));
  }
}
