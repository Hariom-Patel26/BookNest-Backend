package com.booknest.wallet.controller;

import com.booknest.wallet.dto.request.AddMoneyRequest;
import com.booknest.wallet.dto.request.PayMoneyRequest;
import com.booknest.wallet.entity.Statement;
import com.booknest.wallet.entity.Wallet;
import com.booknest.wallet.service.WalletService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WalletController.class)
class WalletControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WalletService walletService;

    @Autowired
    private ObjectMapper objectMapper;

    private Wallet mockWallet;

    @BeforeEach
    void setUp() {
        mockWallet = Wallet.builder()
                .walletId(1).userId(10).currentBalance(500.0)
                .statements(new ArrayList<>()).build();
    }

    @Test
    void createWallet_success() throws Exception {
        when(walletService.addWallet(10)).thenReturn(mockWallet);
        mockMvc.perform(post("/api/v1/wallet/create/10"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(10));
    }

    @Test
    void getAllWallets_success() throws Exception {
        when(walletService.getWallets()).thenReturn(List.of(mockWallet));
        mockMvc.perform(get("/api/v1/wallet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10));
    }

    @Test
    void getBalance_success() throws Exception {
        when(walletService.getBalance(1)).thenReturn(500.0);
        mockMvc.perform(get("/api/v1/wallet/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(500.0));
    }

    @Test
    void getByUserId_success() throws Exception {
        when(walletService.getByUserId(10)).thenReturn(mockWallet);
        mockMvc.perform(get("/api/v1/wallet/user/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(10))
                .andExpect(jsonPath("$.currentBalance").value(500.0));
    }

    @Test
    void addMoney_success() throws Exception {
        AddMoneyRequest req = new AddMoneyRequest(100.0, "Top up");
        when(walletService.addMoney(anyInt(), anyDouble(), anyString())).thenReturn(mockWallet);

        mockMvc.perform(post("/api/v1/wallet/1/add-money")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void payMoney_success() throws Exception {
        PayMoneyRequest req = new PayMoneyRequest(50.0, 1, "Payment");
        when(walletService.payMoney(anyInt(), anyDouble(), anyInt(), anyString())).thenReturn(mockWallet);

        mockMvc.perform(post("/api/v1/wallet/1/pay")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void getStatements_success() throws Exception {
        Statement stmt = Statement.builder()
                .statementId(1)
                .transactionType(Statement.TransactionType.DEPOSIT)
                .amount(200.0)
                .dateTime(LocalDateTime.of(2026, 5, 15, 10, 0))
                .orderId(0)
                .transactionRemarks("Top up")
                .build();
        when(walletService.getStatementsById(1)).thenReturn(List.of(stmt));

        mockMvc.perform(get("/api/v1/wallet/1/statements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(200.0))
                .andExpect(jsonPath("$[0].transactionType").value("DEPOSIT"));
    }

    @Test
    void getStatements_emptyList() throws Exception {
        when(walletService.getStatementsById(99)).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/wallet/99/statements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getAllStatements_success() throws Exception {
        Statement stmt = Statement.builder()
                .statementId(1)
                .transactionType(Statement.TransactionType.WITHDRAW)
                .amount(50.0)
                .dateTime(LocalDateTime.of(2026, 5, 15, 12, 0))
                .orderId(42)
                .transactionRemarks("Order payment")
                .build();
        when(walletService.getStatements()).thenReturn(List.of(stmt));

        mockMvc.perform(get("/api/v1/wallet/statements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].transactionType").value("WITHDRAW"))
                .andExpect(jsonPath("$[0].orderId").value(42));
    }

    @Test
    void deleteWallet_success() throws Exception {
        mockMvc.perform(delete("/api/v1/wallet/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Wallet deleted"));
    }
}

