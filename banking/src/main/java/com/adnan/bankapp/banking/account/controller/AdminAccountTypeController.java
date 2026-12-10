package com.adnan.bankapp.banking.account.controller;


import com.adnan.bankapp.banking.account.dto.AccountTypeDetails;
import com.adnan.bankapp.banking.account.dto.CreateAccountTypeRequest;
import com.adnan.bankapp.banking.account.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Account Type Management ",
        description = "APIs exclusively for administrators to create and manage bank account types and transaction limits"
)
public class AdminAccountTypeController {

    private final AccountService accountService;

    @PostMapping("/type")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Create account type",
            description = "Creates a new account type with transaction limits. Accessible by super admins only.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Account type created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid account type details"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
    public ResponseEntity<AccountTypeDetails> createNewAccountType(
            @Valid @RequestBody CreateAccountTypeRequest request) {
        return ResponseEntity.ok(accountService.createNewAccountType(request));
    }

}
