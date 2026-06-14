package com.kiosk.controller;

import com.kiosk.dto.VerifyAccountRequest;
import com.kiosk.dto.VerifyAccountResponse;
import com.kiosk.dto.VerifyMpinRequest;
import com.kiosk.dto.VerifyMpinResponse;
import com.kiosk.entity.Customer;
import com.kiosk.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AccountService accountService;

    public AuthController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/verify-account")
    public ResponseEntity<VerifyAccountResponse> verifyAccount(@RequestBody VerifyAccountRequest request) {
        Customer customer = accountService.verifyAccount(request.getAccountNumber());

        if (customer == null) {
            return ResponseEntity.ok(new VerifyAccountResponse(
                    false, null, request.getAccountNumber(),
                    "Account not found. Please check your account number and try again."));
        }

        return ResponseEntity.ok(new VerifyAccountResponse(
                true, customer.getName(), request.getAccountNumber(),
                "Account verified successfully."));
    }

    @PostMapping("/verify-mpin")
    public ResponseEntity<VerifyMpinResponse> verifyMpin(@RequestBody VerifyMpinRequest request) {
        int result = accountService.verifyMpin(request.getAccountNumber(), request.getMpin());

        if (result == 0) {
            return ResponseEntity.ok(new VerifyMpinResponse(
                    true, "MPIN verified successfully.", false, 3));
        }

        if (result == -1) {
            return ResponseEntity.ok(new VerifyMpinResponse(
                    false, "Your account has been locked due to too many failed attempts. Please visit the branch.",
                    true, 0));
        }

        return ResponseEntity.ok(new VerifyMpinResponse(
                false, "Incorrect MPIN. You have " + result + " attempt(s) remaining.",
                false, result));
    }
}
