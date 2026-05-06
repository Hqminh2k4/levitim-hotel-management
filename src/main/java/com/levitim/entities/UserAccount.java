package com.levitim.entities;

public class UserAccount {
    private String accountId;
    private String staffId;
    private String roleName;
    private String username;
    private String passwordHash;
    private Boolean isActive;

    public UserAccount() {
    }

    public UserAccount(String accountId, String staffId, String roleName, String username, String passwordHash, Boolean isActive) {
        this.accountId = accountId;
        this.staffId = staffId;
        this.roleName = roleName;
        this.username = username;
        this.passwordHash = passwordHash;
        this.isActive = isActive;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
