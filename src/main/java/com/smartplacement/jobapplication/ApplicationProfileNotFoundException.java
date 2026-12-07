package com.smartplacement.jobapplication;

public class ApplicationProfileNotFoundException extends RuntimeException {

    public ApplicationProfileNotFoundException() {
        super("Student profile not found");
    }
}
