package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

class StudentExceptionHandlerTest {

    @Test
    void duplicateProfileEmailReturnsSafeConflictResponse() {
        ResponseEntity<ProblemDetail> response =
                new StudentExceptionHandler().handleStudentEmailConflict(new StudentEmailConflictException());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Student profile email is already in use", response.getBody().getDetail());
        assertFalse(response.getBody().getDetail().contains("constraint"));
    }
}
