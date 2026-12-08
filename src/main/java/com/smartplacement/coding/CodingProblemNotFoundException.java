package com.smartplacement.coding;

public class CodingProblemNotFoundException extends RuntimeException {

    public CodingProblemNotFoundException(String slug) {
        super("Coding problem was not found: " + slug);
    }
}
