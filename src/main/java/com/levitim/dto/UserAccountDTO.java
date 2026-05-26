package com.levitim.dto;

public final class UserAccountDTO {
    /**
     * Dòng hiển thị tài khoản (không chứa password/hash).
     */
    public record UserAccountTableRow(
            String accountId,
            String username,
            String roleName,
            boolean active,
            String staffId,
            String staffFullName
    ) {
    }
}
