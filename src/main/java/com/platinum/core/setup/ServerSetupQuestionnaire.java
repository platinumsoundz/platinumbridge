package com.platinum.core.setup;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Canonical, non-mutating first-run questionnaire.
 *
 * Answers describe an owner-reviewed proposal only. They do not grant roles,
 * enable modules, change worlds, alter player data, or approve configuration.
 */
public final class ServerSetupQuestionnaire {
    public enum Question {
        AUDIENCE("audience", "Who is this server for?", Map.of(
                "friends-only", "You and invited friends",
                "small-community", "A small community",
                "public-community", "A public community")),
        GAMEPLAY_STYLE("gameplay-style", "What style of play should lead?", Map.of(
                "survival", "Survival / SMP",
                "rpg", "RPG adventure",
                "towns-kingdoms", "Towns and kingdoms",
                "factions", "Factions",
                "hardcore", "Hardcore / seasonal",
                "creative", "Creative building",
                "minigames", "Minigames",
                "mixed", "A mixture")),
        FEATURE_PACK("feature-pack", "Which feature direction should be planned first?", Map.of(
                "survival-core", "Survival foundations",
                "rpg-adventure", "RPG and adventure",
                "community-economy", "Community and economy",
                "minigames", "Minigames",
                "custom", "Custom combination")),
        ECONOMY("economy", "How should the economy begin?", Map.of(
                "disabled", "Disabled initially",
                "basic", "Basic currency and player trading",
                "full", "Full economy roadmap (built in safe stages)")),
        WORLD_LAYOUT("world-layout", "How should worlds be organised?", Map.of(
                "single-world", "One main world initially",
                "multiple-worlds", "Multiple managed worlds",
                "undecided", "Decide after reviewing the plan")),
        KINGDOM_HUB("kingdom-hub", "Should the Kingdom Hub be the planned starting area?", Map.of(
                "enabled", "Yes, plan the Kingdom Hub",
                "later", "Plan it for a later stage",
                "disabled", "Do not include it")),
        TEST_MODE("test-mode", "Should first-run setup begin in isolated Test Mode?", Map.of(
                "enabled", "Yes — Test Mode enabled (recommended)",
                "disabled", "No — begin in Normal Mode")),
        STAFF_MODEL("staff-model", "Who should hold authority at launch?", Map.of(
                "solo-owner", "One owner only",
                "future-roles", "Record future staff roles, but do not appoint anyone")),
        CLIENT_PRIORITY("client-priority", "Which Minecraft experience takes priority?", Map.of(
                "bedrock-first", "Bedrock first (mobile and controller)",
                "balanced", "Bedrock and Java equally",
                "java-first", "Java first")),
        COLLABORATION("collaboration", "How should future founding collaboration be handled?", Map.of(
                "disabled", "Disabled initially (solo-owner setup)",
                "future-advisory", "Consider advisory votes later",
                "future-mixed", "Consider mixed binding/advisory votes later")),
        ACCESSIBILITY("accessibility", "Which interaction approach should be preferred?", Map.of(
                "touch-first", "Simple touch/controller interactions",
                "menus-chat", "Menus with chat/command alternatives",
                "chat-first", "Chat and commands first"));

        private final String id;
        private final String prompt;
        private final Map<String, String> options;

        Question(String id, String prompt, Map<String, String> options) {
            this.id = id;
            this.prompt = prompt;
            this.options = Map.copyOf(options);
        }

        public String id() { return id; }
        public String prompt() { return prompt; }
        public Map<String, String> options() { return options; }

        public String normaliseOption(String value) {
            if (value == null) return null;
            String candidate = value.trim().toLowerCase(Locale.ROOT).replace('_', '-');
            return options.containsKey(candidate) ? candidate : null;
        }

        public static Question fromId(String id) {
            if (id == null) return null;
            String candidate = id.trim().toLowerCase(Locale.ROOT).replace('_', '-');
            for (Question question : values()) {
                if (question.id.equals(candidate)) return question;
            }
            return null;
        }
    }

    private static final List<Question> ORDER = List.of(Question.values());

    private ServerSetupQuestionnaire() {}

    public static List<Question> questions() {
        return ORDER;
    }

    public static Map<String, String> validateAnswers(Map<String, String> answers) {
        Objects.requireNonNull(answers, "answers");
        if (answers.size() > ORDER.size()) {
            throw new IllegalArgumentException("Questionnaire contains too many answers");
        }
        Map<String, String> validated = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : answers.entrySet()) {
            Question question = Question.fromId(entry.getKey());
            if (question == null) {
                throw new IllegalArgumentException("Unknown setup question: " + entry.getKey());
            }
            String option = question.normaliseOption(entry.getValue());
            if (option == null) {
                throw new IllegalArgumentException("Invalid answer for setup question: " + question.id());
            }
            if (validated.put(question.id(), option) != null) {
                throw new IllegalArgumentException("Duplicate setup question: " + question.id());
            }
        }
        return validated;
    }

    public static boolean isComplete(Map<String, String> answers) {
        Map<String, String> validated = validateAnswers(answers);
        return validated.size() == ORDER.size();
    }

    public static Question nextUnanswered(Map<String, String> answers) {
        Map<String, String> validated = validateAnswers(answers);
        for (Question question : ORDER) {
            if (!validated.containsKey(question.id())) return question;
        }
        return null;
    }

    public static Map<String, String> withAnswer(
            Map<String, String> answers, String questionId, String optionValue) {
        Map<String, String> updated = new LinkedHashMap<>(validateAnswers(answers));
        Question question = Question.fromId(questionId);
        if (question == null) {
            throw new IllegalArgumentException("Unknown setup question: " + questionId);
        }
        String option = question.normaliseOption(optionValue);
        if (option == null) {
            throw new IllegalArgumentException("Invalid answer for " + question.id()
                    + "; choose one of: " + String.join(", ", question.options().keySet()));
        }
        updated.put(question.id(), option);
        return validateAnswers(updated);
    }
}
