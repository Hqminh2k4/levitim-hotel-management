package com.levitim.dto.admin;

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
