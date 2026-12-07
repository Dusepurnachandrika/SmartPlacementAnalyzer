package com.smartplacement.student;

public class StudentNotFoundException extends RuntimeException {

    public StudentNotFoundException() {
        super("Student profile not found");
    }
}
