package com.adnan.bankapp.banking.transaction.controller;

import com.adnan.bankapp.banking.transaction.dto.*;
import com.adnan.bankapp.banking.transaction.service.TransactionService;
import com.bankapp.common.dto.MyDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
@Tag(name = "Transaction Management", description = "APIs for money transfers, deposits and transaction history")
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Transfer money",
            description = "Transfers money from the sender's account to the receiver's account.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Money transferred successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid transaction details"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<TransactionResponse> sendMoney(
            @Valid @RequestBody TransactionRequest request,
            @AuthenticationPrincipal MyDetails myDetails) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.send(request, myDetails));
    }

    @PostMapping("/deposit")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Deposit money",
            description = "Deposits money into a customer's bank account. Accessible by admins only.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Money deposited successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid deposit details"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<DepositResponse> deposit(
            @Valid @RequestBody DepositRequest request,
            @AuthenticationPrincipal MyDetails adminDetails) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.deposit(request, adminDetails));
    }

    @GetMapping("/user/{accountNumber}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get user transaction history",
            description = "Retrieves paginated transaction history for the authenticated user. Supports filtering by amount and transaction type.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transaction history retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<Page<TransactionResponse>> getMyTransactions(
            @Parameter(description = "User's bank account number", example = "1234567890")
            @PathVariable String accountNumber,
            @AuthenticationPrincipal MyDetails myDetails,
            @ModelAttribute TransactionFilter filter,
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(
                transactionService.getTransactionHistoryForUser(
                        accountNumber, myDetails.id(), filter, pageable));
    }

    @GetMapping("/admin/{accountNumber}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Get transaction history for admin",
            description = "Retrieves paginated transaction history for a specific account. Accessible by admins only.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transaction history retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public ResponseEntity<Page<TransactionResponse>> getTransactionsHistoryForAdmin(
            @Parameter(description = "Bank account number", example = "1234567890")
            @PathVariable String accountNumber,
            @AuthenticationPrincipal MyDetails myDetails,
            @ModelAttribute TransactionFilter filter,
            @PageableDefault Pageable pageable) {
        return ResponseEntity.ok(
                transactionService.getTransactionHistoryForAdmin(
                        accountNumber, myDetails.id(), filter, pageable));
    }

}