package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

import com.smartplacement.common.response.InvalidPageRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CodingCatalogServiceValidationTest {

    @Mock
    private CodingProblemRepository problemRepository;

    @Mock
    private CodingTopicRepository topicRepository;

    private CodingCatalogService service;

    @BeforeEach
    void setUp() {
        service = new CodingCatalogService(problemRepository, topicRepository);
    }

    @Test
    void rejectsInvalidPageAndPageSizeBeforeQueryingRepositories() {
        assertThrows(
                InvalidPageRequestException.class,
                () -> service.searchProblems(null, null, null, null, -1, 20)
        );
        assertThrows(
                InvalidPageRequestException.class,
                () -> service.searchProblems(null, null, null, null, 0, 101)
        );
        verifyNoInteractions(problemRepository, topicRepository);
    }

    @Test
    void rejectsInvalidEnumsTopicSlugsAndOverlongSearch() {
        assertThrows(
                InvalidCodingCatalogFilterException.class,
                () -> service.searchProblems(null, "TRIVIAL", null, null, 0, 20)
        );
        assertThrows(
                InvalidCodingCatalogFilterException.class,
                () -> service.searchProblems(null, null, "UNKNOWN", null, 0, 20)
        );
        assertThrows(
                InvalidCodingCatalogFilterException.class,
                () -> service.searchProblems(null, null, null, "Arrays and strings", 0, 20)
        );
        assertThrows(
                InvalidCodingCatalogFilterException.class,
                () -> service.searchProblems("x".repeat(101), null, null, null, 0, 20)
        );
        verifyNoInteractions(problemRepository, topicRepository);
    }
}
