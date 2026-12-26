package com.bia.dev_bank.controllerTest;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.bia.dev_bank.controller.*;
import com.bia.dev_bank.dto.payments.*;
import com.bia.dev_bank.entity.*;
import com.bia.dev_bank.entity.enums.*;
import com.bia.dev_bank.repository.*;
import com.bia.dev_bank.security.*;
import com.bia.dev_bank.service.*;
import com.fasterxml.jackson.databind.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.autoconfigure.web.servlet.*;
import org.springframework.security.test.context.support.*;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.*;
import org.springframework.test.web.servlet.*;

@WebMvcTest(PaymentController.class)
@ActiveProfiles("test")
class PaymentControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private JwtUtil jwtUtil;

  @MockitoBean private CustomDetailService customDetailService;

  @MockitoBean private LoanPaymentsService loanPaymentsService;

  @MockitoBean private CardPaymentsService cardPaymentsService;

  @Autowired private ObjectMapper objectMapper;

  @Test
  @WithMockUser
  void shouldGetCardPaymentById() throws Exception {
    var cardPaymentId = 1L;
    CardPaymentsResponse response =
        new CardPaymentsResponse(
            1L,
            "123456",
            "geladeira",
            1,
            2,
            BigDecimal.valueOf(250),
            BigDecimal.ZERO,
            LocalDate.now(),
            PayedStatus.TO_PAY);

    when(cardPaymentsService.getInstallment(cardPaymentId)).thenReturn(response);

    mockMvc
        .perform(get("/bia/payments/card/" + cardPaymentId).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.productName").value("geladeira"))
        .andExpect(jsonPath("$.cardNumber").value("123456"));
  }

  @Test
  @WithMockUser
  void shouldGetCardPaymentsInstallments() throws Exception {
    var cardId = 1L;
    var response =
        java.util.List.of(
            new CardPaymentsResponse(
                1L,
                "123456",
                "geladeira",
                1,
                2,
                BigDecimal.valueOf(250),
                BigDecimal.ZERO,
                LocalDate.now(),
                PayedStatus.TO_PAY),
            new CardPaymentsResponse(
                2L,
                "123456",
                "geladeira",
                2,
                2,
                BigDecimal.valueOf(250),
                BigDecimal.ZERO,
                LocalDate.now(),
                PayedStatus.TO_PAY));

    when(cardPaymentsService.getInstallmentsByCard(cardId)).thenReturn(response);

    mockMvc
        .perform(get("/bia/payments/card-payments").param("cardId", "1").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
  }

  @Test
  @WithMockUser
  void shouldAddTransactionToLoanPayments() throws Exception {
    var response =
        new com.bia.dev_bank.dto.loan.LoanPaymentsResponse(
            5L,
            1L,
            1,
            LocalDate.now(),
            PayedStatus.PAYED,
            BigDecimal.valueOf(90),
            BigDecimal.valueOf(80),
            BigDecimal.TEN,
            BigDecimal.valueOf(90),
            LocalDate.now());
    when(loanPaymentsService.payInstallment(eq(5L), any())).thenReturn(response);

    mockMvc
        .perform(
            post("/bia/payments/loan/5")
                .with(csrf())
                .contentType("application/json")
                .content("{\"accountNumber\": \"456\", \"amount\": 90.0}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("PAYED"));
  }
}
