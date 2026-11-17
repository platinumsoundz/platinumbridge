package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerSetupQuestionnaireTest {
    @Test
    void requiresEveryCanonicalQuestionBeforePreview() {
        assertFalse(ServerSetupQuestionnaire.isComplete(Map.of()));
        Map<String, String> answers = new java.util.LinkedHashMap<>();
        for (ServerSetupQuestionnaire.Question question : ServerSetupQuestionnaire.questions()) {
            answers.put(question.id(), question.options().keySet().iterator().next());
        }
        assertTrue(ServerSetupQuestionnaire.isComplete(answers));
    }

    @Test
    void rejectsUnknownQuestionsAndOptions() {
        assertThrows(IllegalArgumentException.class,
                () -> ServerSetupQuestionnaire.withAnswer(Map.of(), "not-a-question", "enabled"));
        assertThrows(IllegalArgumentException.class,
                () -> ServerSetupQuestionnaire.withAnswer(Map.of(), "test-mode", "grant-admin"));
    }

    @Test
    void normalisesQuestionAndOptionInput() {
        Map<String, String> answers = ServerSetupQuestionnaire.withAnswer(
                Map.of(), "TEST_MODE", "ENABLED");
        assertEquals("enabled", answers.get("test-mode"));
    }

    @Test
    void identifiesFirstUnansweredQuestion() {
        assertEquals(ServerSetupQuestionnaire.Question.AUDIENCE,
                ServerSetupQuestionnaire.nextUnanswered(Map.of()));
    }
}
