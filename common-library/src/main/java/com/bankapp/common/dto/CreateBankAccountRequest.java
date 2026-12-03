package com.bankapp.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Request to create a bank account")
public record CreateBankAccountRequest(

        @Schema(description = "User ID", example = "101")
        Long userId,

        @Schema(description = "Account holder name", example = "Adnan")
        String accountHolderName,

        @Schema(description = "Account holder email", example = "adnan@yourmail.com")
        String accountHolderEmail,

        @Schema(description = "Account type ID", example = "1")
        Long accountTypeId,

        @Schema(description = "Branch code", example = "BR001")
        String branchCode
) {
}
