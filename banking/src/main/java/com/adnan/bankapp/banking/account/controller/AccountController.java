package com.adnan.bankapp.banking.account.controller;

import com.adnan.bankapp.banking.account.dto.*;
import com.adnan.bankapp.banking.account.service.AccountService;
import com.bankapp.common.dto.CreateBankAccountRequest;
import com.bankapp.common.dto.MyDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
@Validated
@Tag(name = "Account Management", description = "APIs for managing bank accounts, account types and PINs")
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Create a bank account",
            description = "Creates a new bank account for a registered user. Accessible by admins only.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Bank account created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid account details"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
    public ResponseEntity<Void> create(@Valid @RequestBody CreateBankAccountRequest request) {
        accountService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Get all bank accounts",
            description = "Returns a paginated list of all bank accounts. Accessible by admins only.")
    @ApiResponse(responseCode = "200", description = "Accounts retrieved successfully")
    public ResponseEntity<Page<AccountDetailsResponse>> getAllAccount(
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(accountService.getAllAccounts(pageable));
    }

    @GetMapping("/{accountNumber}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Get account details",
            description = "Retrieves account details using the account number. Accessible by admins only.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Account details retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid account number"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<AccountDetailsResponse> getAccountDetailsByAccountNumber(
            @Parameter(description = "10-digit bank account number", example = "1234567890")
            @PathVariable
            @Pattern(regexp = "^\\d{10}$",
                    message = "Account number must be exactly 10 digits")
            String accountNumber) {
        return ResponseEntity.ok(accountService.getAccountDetailsByAccountNumber(accountNumber));
    }

    @GetMapping("/{accountNumber}/balance")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Check account balance",
            description = "Retrieves the balance of the authenticated user's bank account.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Balance retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<BalanceResponse> getBalance(
            @Parameter(description = "10-digit bank account number", example = "1234567890")
            @PathVariable
            @Pattern(regexp = "^\\d{10}$",
                    message = "Account number must be exactly 10 digits")
            String accountNumber,
            @AuthenticationPrincipal MyDetails myDetails) {
        return ResponseEntity.ok(accountService.getBalance(accountNumber, myDetails.id()));
    }

    @PostMapping("/pin/setup")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Set account PIN",
            description = "Generates and sets a PIN for the authenticated user's account.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "PIN set successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid PIN details"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
    public ResponseEntity<Void> setPin(
            @RequestBody @Valid PinGenerationRequest request,
            @AuthenticationPrincipal MyDetails myDetails) {
        accountService.setPin(request, myDetails.id());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/pin/change")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Change account PIN",
            description = "Changes the PIN of the authenticated user's bank account.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "PIN changed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid PIN details"),
            @ApiResponse(responseCode = "403", description = "Access denied")
    })
    public ResponseEntity<Void> changePin(
            @RequestBody @Valid ChangePinRequest request,
            @AuthenticationPrincipal MyDetails myDetails) {
        accountService.changePin(request, myDetails.id());
        return ResponseEntity.noContent().build();
    }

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

    @GetMapping("/{accountNumber}/verify")
    @Operation(summary = "Verify account holder",
            description = "Verifies an account number and returns the account holder's name.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Account holder verified successfully"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<VerifyAccountHolderResponse> verifyAccountHolder(
            @Parameter(description = "Bank account number", example = "1234567890")
            @PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.verifyAccountHolder(accountNumber));
    }

    @GetMapping("/my-accounts")
    public ResponseEntity<List<AccountSummaryResponse>> getMyAccounts(@AuthenticationPrincipal MyDetails myDetails){
        return ResponseEntity.ok(accountService.getMyAccounts(myDetails.id()));
    }

}