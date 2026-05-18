package com.booknest.order.client;

import com.booknest.order.dto.request.AddMoneyRequest;
import com.booknest.order.dto.response.WalletResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "wallet-service", path = "/api/v1/wallet")
public interface WalletClient {

    @GetMapping("/user/{userId}")
    WalletResponse getByUserId(@PathVariable("userId") int userId);

    @PostMapping("/{walletId}/add-money")
    WalletResponse addMoney(
            @PathVariable("walletId") int walletId,
            @RequestBody AddMoneyRequest request);

    @PostMapping("/{walletId}/pay")
    WalletResponse payMoney(
            @PathVariable("walletId") int walletId,
            @RequestBody com.booknest.order.dto.request.PayMoneyRequest request);
}
