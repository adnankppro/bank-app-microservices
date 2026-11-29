package com.adnan.bankapp.banking.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Contains the verified bank account holder's details") public record VerifyAccountHolderResponse(

        @Schema(description = "Name of the account holder", example = "Adnan")
        String name


) { }