package com.levitim.entities;

import java.time.LocalDateTime;

public class Staff {
    private String staffId;
    private String identityCard;
    private String fullName;
    private LocalDateTime dateOfBirth;
    private LocalDateTime hireDate;
    private LocalDateTime contractEndDate;
    private Boolean gender;
    private String phone;
    private String email;
    private String staffPosition;

    public Staff() {
    }

    public Staff(String staffId, String identityCard, String fullName, LocalDateTime dateOfBirth, LocalDateTime hireDate, LocalDateTime contractEndDate, Boolean gender, String phone, String email, String staffPosition) {
        this.staffId = staffId;
        this.identityCard = identityCard;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.hireDate = hireDate;
        this.contractEndDate = contractEndDate;
        this.gender = gender;
        this.phone = phone;
        this.email = email;
        this.staffPosition = staffPosition;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public String getIdentityCard() {
        return identityCard;
    }

    public void setIdentityCard(String identityCard) {
        this.identityCard = identityCard;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDateTime getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDateTime dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public LocalDateTime getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDateTime hireDate) {
        this.hireDate = hireDate;
    }

    public LocalDateTime getContractEndDate() {
        return contractEndDate;
    }

    public void setContractEndDate(LocalDateTime contractEndDate) {
        this.contractEndDate = contractEndDate;
    }

    public Boolean getGender() {
        return gender;
    }

    public void setGender(Boolean gender) {
        this.gender = gender;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStaffPosition() {
        return staffPosition;
    }

    public void setStaffPosition(String staffPosition) {
        this.staffPosition = staffPosition;
    }
}
