package com.smartplacement.student;

public class StudentEmailConflictException extends RuntimeException {

    public StudentEmailConflictException() {
        super("Student profile email is already in use");
    }
}
