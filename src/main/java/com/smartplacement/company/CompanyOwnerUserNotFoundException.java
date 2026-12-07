package com.smartplacement.company;

public class CompanyOwnerUserNotFoundException extends RuntimeException {

    public CompanyOwnerUserNotFoundException(Long userId) {
        super("User not found with ID: " + userId);
    }
}
