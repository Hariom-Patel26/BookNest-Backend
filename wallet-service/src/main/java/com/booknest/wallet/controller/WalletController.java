package com.booknest.wallet.controller;

import com.booknest.wallet.dto.request.AddMoneyRequest;
import com.booknest.wallet.dto.request.PayMoneyRequest;
import com.booknest.wallet.dto.response.StatementResponse;
import com.booknest.wallet.dto.response.WalletResponse;
import com.booknest.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @PostMapping("/create/{userId}")
    public ResponseEntity<WalletResponse> createWallet(@PathVariable int userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(WalletResponse.fromWithoutStatements(walletService.addWallet(userId)));
    }

    @GetMapping
    public ResponseEntity<List<WalletResponse>> getAllWallets() {
        return ResponseEntity.ok(walletService.getWallets().stream()
            .map(WalletResponse::fromWithoutStatements).toList());
    }

    @GetMapping("/{walletId}")
    public ResponseEntity<Map<String,Double>> getBalance(@PathVariable int walletId) {
        return ResponseEntity.ok(Map.of("balance", walletService.getBalance(walletId)));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<WalletResponse> getByUserId(@PathVariable int userId) {
        return ResponseEntity.ok(
            WalletResponse.fromWithoutStatements(walletService.getByUserId(userId)));
    }

    @PostMapping("/{walletId}/add-money")
    public ResponseEntity<WalletResponse> addMoney(
            @PathVariable int walletId,
            @Valid @RequestBody AddMoneyRequest request) {
        return ResponseEntity.ok(WalletResponse.fromWithoutStatements(
            walletService.addMoney(walletId, request.getAmount(), request.getRemarks())));
    }

    @PostMapping("/{walletId}/pay")
    public ResponseEntity<WalletResponse> payMoney(
            @PathVariable int walletId,
            @Valid @RequestBody PayMoneyRequest request) {
        return ResponseEntity.ok(WalletResponse.fromWithoutStatements(
            walletService.payMoney(walletId, request.getAmount(),
                request.getOrderId(), request.getRemarks())));
    }

    @GetMapping("/{walletId}/statements")
    public ResponseEntity<List<StatementResponse>> getStatements(@PathVariable int walletId) {
        return ResponseEntity.ok(walletService.getStatementsById(walletId)
            .stream().map(StatementResponse::from).toList());
    }

    @GetMapping("/statements")
    public ResponseEntity<List<StatementResponse>> getAllStatements() {
        return ResponseEntity.ok(walletService.getStatements()
            .stream().map(StatementResponse::from).toList());
    }

    @DeleteMapping("/{walletId}")
    public ResponseEntity<Map<String,String>> deleteWallet(@PathVariable int walletId) {
        walletService.deleteById(walletId);
        return ResponseEntity.ok(Map.of("message", "Wallet deleted"));
    }
}
