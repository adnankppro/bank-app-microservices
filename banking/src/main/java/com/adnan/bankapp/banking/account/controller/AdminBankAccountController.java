package com.adnan.bankapp.banking.account.controller;


import com.adnan.bankapp.banking.account.dto.AccountDetailsResponse;
import com.adnan.bankapp.banking.account.service.AccountService;
import com.bankapp.common.dto.CreateBankAccountRequest;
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
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Bank Account Management - Admin",
        description = "Administrative APIs for creating bank accounts, retrieving account details and managing customer accounts"
)
public class AdminBankAccountController {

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
}
