package com.smartplacement.company;

public class InvalidCompanyOwnerException extends RuntimeException {

    public InvalidCompanyOwnerException() {
        super("Company owner must have the COMPANY role");
    }
}
