package com.aiinterviewprep.app.service;

import com.aiinterviewprep.app.dto.AnswerEvaluationRequest;
import com.aiinterviewprep.app.dto.DashboardSummaryResponse;
import com.aiinterviewprep.app.entity.InterviewSession;
import com.aiinterviewprep.app.entity.Question;
import com.aiinterviewprep.app.repository.InterviewSessionRepository;
import com.aiinterviewprep.app.repository.QuestionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class InterviewEvaluationService {

    private final InterviewSessionRepository sessionRepository;
    private final QuestionRepository questionRepository;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${app.openai.api-key:}")
    private String openAiApiKey;

    @Value("${app.openai.model:gpt-4o-mini}")
    private String openAiModel;

    public InterviewEvaluationService(InterviewSessionRepository sessionRepository,
                                      QuestionRepository questionRepository) {
        this.sessionRepository = sessionRepository;
        this.questionRepository = questionRepository;
    }

    public InterviewSession evaluateAndSave(AnswerEvaluationRequest request) {
        String topic = (request.getTopic() == null || request.getTopic().isBlank())
                ? "Core Java" : request.getTopic().trim();
        String prompt = (request.getQuestionPrompt() == null || request.getQuestionPrompt().isBlank())
                ? "Explain core concept." : request.getQuestionPrompt().trim();
        String answer = (request.getUserAnswer() == null) ? "" : request.getUserAnswer().trim();

        EvaluationPayload payload = null;
        if (openAiApiKey != null && !openAiApiKey.isBlank()) {
            payload = evaluateWithOpenAi(topic, prompt, answer);
        }
        if (payload == null) {
            payload = evaluateStrictlyLocally(topic, prompt, answer);
        }

        InterviewSession session = new InterviewSession();
        session.setTopic(topic);
        session.setQuestionPrompt(prompt);
        session.setUserAnswer(answer.isBlank() ? "(No answer provided)" : answer);
        session.setTechnicalScore(payload.technicalScore);
        session.setCommunicationScore(payload.communicationScore);
        session.setProblemSolvingScore(payload.problemSolvingScore);
        session.setConfidenceScore(payload.confidenceScore);
        session.setOverallScore(payload.overallScore);
        session.setKeyFeedback(payload.keyFeedback);
        session.setImprovementTips(payload.improvementTips);

        return sessionRepository.save(session);
    }

    private EvaluationPayload evaluateWithOpenAi(String topic, String questionPrompt, String userAnswer) {
        try {
            String systemPrompt = "You are a strict senior Java & Spring Boot technical interviewer. "
                    + "Evaluate the candidate's answer honestly and strictly. Wrong technical statements must lower scores heavily. "
                    + "Respond ONLY in valid JSON with keys: "
                    + "technicalScore (0-100 int), communicationScore (0-100 int), problemSolvingScore (0-100 int), "
                    + "confidenceScore (0-100 int), overallScore (0-100 int), "
                    + "keyFeedback (pipe-separated short points), improvementTips (pipe-separated actionable tips).";

            String userContent = "Topic: " + topic + "\nQuestion: " + questionPrompt + "\nCandidate Answer: " + userAnswer;

            String requestBody = "{"
                    + "\"model\":\"" + escapeJson(openAiModel) + "\","
                    + "\"temperature\":0.2,"
                    + "\"messages\":["
                    + "{\"role\":\"system\",\"content\":\"" + escapeJson(systemPrompt) + "\"},"
                    + "{\"role\":\"user\",\"content\":\"" + escapeJson(userContent) + "\"}"
                    + "]}";

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + openAiApiKey.trim())
                    .timeout(Duration.ofSeconds(20))
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null) {
                return null;
            }

            String content = extractString(response.body(), "content", "");
            String cleaned = content.replaceAll("^```json\\s*", "")
                    .replaceAll("^```\\s*", "")
                    .replaceAll("\\s*```$", "")
                    .trim();

            int tech = extractInt(cleaned, "technicalScore", 35);
            int comm = extractInt(cleaned, "communicationScore", 35);
            int prob = extractInt(cleaned, "problemSolvingScore", 35);
            int conf = extractInt(cleaned, "confidenceScore", 35);
            int overall = extractInt(cleaned, "overallScore", Math.round((tech + comm + prob + conf) / 4.0f));
            String feedback = extractString(cleaned, "keyFeedback", "Evaluated by AI interviewer.");
            String tips = extractString(cleaned, "improvementTips", "Review official documentation and practice explaining internals.");

            EvaluationPayload p = new EvaluationPayload();
            p.technicalScore = clamp(tech);
            p.communicationScore = clamp(comm);
            p.problemSolvingScore = clamp(prob);
            p.confidenceScore = clamp(conf);
            p.overallScore = clamp(overall);
            p.keyFeedback = feedback;
            p.improvementTips = tips;
            return p;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private int extractInt(String json, String key, int fallback) {
        try {
            int idx = json.indexOf("\"" + key + "\"");
            if (idx == -1) return fallback;
            int colon = json.indexOf(":", idx);
            int start = colon + 1;
            while (start < json.length() && !Character.isDigit(json.charAt(start))) start++;
            int end = start;
            while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
            if (start < end) return Integer.parseInt(json.substring(start, end));
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private String extractString(String json, String key, String fallback) {
        try {
            String marker = "\"" + key + "\"";
            int idx = json.indexOf(marker);
            if (idx == -1) return fallback;
            int colon = json.indexOf(":", idx);
            int firstQuote = json.indexOf("\"", colon + 1);
            if (firstQuote == -1) return fallback;
            int secondQuote = firstQuote + 1;
            while (secondQuote < json.length()) {
                if (json.charAt(secondQuote) == '"' && json.charAt(secondQuote - 1) != '\\') break;
                secondQuote++;
            }
            return json.substring(firstQuote + 1, secondQuote)
                    .replace("\\\"", "\"")
                    .replace("\\n", " ");
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private EvaluationPayload evaluateStrictlyLocally(String topic, String prompt, String answer) {
        String lower = answer.toLowerCase(Locale.ROOT);
        String[] words = answer.isBlank() ? new String[0] : answer.trim().split("\\s+");
        int wordCount = words.length;

        Optional<Question> matchedQuestion = questionRepository.findAll().stream()
                .filter(q -> q.getPrompt().equalsIgnoreCase(prompt))
                .findFirst();

        List<String> expectedList = new ArrayList<>();
        List<String> matchedKeywords = new ArrayList<>();
        List<String> missingKeywords = new ArrayList<>();

        if (matchedQuestion.isPresent() && matchedQuestion.get().getExpectedKeywords() != null) {
            for (String rawKw : matchedQuestion.get().getExpectedKeywords().split(",")) {
                String kw = rawKw.trim();
                if (kw.isEmpty()) continue;
                expectedList.add(kw);
                if (containsConcept(lower, kw.toLowerCase(Locale.ROOT))) {
                    matchedKeywords.add(kw);
                } else {
                    missingKeywords.add(kw);
                }
            }
        }

        List<String> misconceptions = new ArrayList<>();
        if ((lower.contains("hashmap") || lower.contains("hashmat"))
                && (lower.contains("maintains insertion order") || lower.contains("keeps insertion order") || lower.contains("preserves insertion order"))) {
            misconceptions.add("HashMap does not guarantee insertion order (LinkedHashMap does).");
        }
        if ((lower.contains("hashmap") || lower.contains("hashmat"))
                && lower.contains("collection")
                && !lower.contains("map interface")) {
            misconceptions.add("HashMap belongs to the Map hierarchy, not Collection.");
        }
        if (lower.contains("==") && (lower.contains("compares value") || lower.contains("compares content") || lower.contains("equals method"))) {
            misconceptions.add("== checks reference/address equality, not object content equality.");
        }
        if (lower.contains("string") && lower.contains("mutable") && !lower.contains("immutable")) {
            misconceptions.add("Strings in Java are immutable; StringBuilder/StringBuffer are mutable.");
        }
        if ((lower.contains("dependency injection") || lower.contains("ioc")) && lower.contains("new keyword") && lower.contains("always")) {
            misconceptions.add("IoC/DI delegates object creation to the container rather than manually instantiating everywhere.");
        }

        double coverageRatio = expectedList.isEmpty()
                ? (wordCount >= 15 ? 0.45 : 0.15)
                : ((double) matchedKeywords.size() / expectedList.size());

        int techScore = (int) Math.round(12 + (coverageRatio * 68));
        if (wordCount < 8) {
            techScore = Math.min(techScore, 22);
        }

        int commScore = wordCount == 0
                ? 10
                : Math.min(85, 22 + (int) Math.round(coverageRatio * 35) + Math.min(25, wordCount));
        int probScore = (int) Math.round(15 + (coverageRatio * 62));
        int confScore = wordCount == 0
                ? 10
                : Math.min(85, 20 + (int) Math.round(coverageRatio * 45) + Math.min(20, wordCount));

        if (coverageRatio < 0.5) {
            commScore = Math.min(commScore, 52);
            confScore = Math.min(confScore, 50);
        }

        if (!misconceptions.isEmpty()) {
            int penalty = misconceptions.size() * 22;
            techScore -= penalty;
            probScore -= penalty;
            confScore -= (penalty / 2);
        }

        EvaluationPayload payload = new EvaluationPayload();
        payload.technicalScore = clamp(techScore);
        payload.communicationScore = clamp(commScore);
        payload.problemSolvingScore = clamp(probScore);
        payload.confidenceScore = clamp(confScore);
        payload.overallScore = clamp(Math.round(
                (payload.technicalScore + payload.communicationScore + payload.problemSolvingScore + payload.confidenceScore) / 4.0f
        ));

        List<String> feedback = new ArrayList<>();
        if (wordCount == 0) {
            feedback.add("No answer submitted.");
        } else if (!matchedKeywords.isEmpty()) {
            feedback.add("Accurate points mentioned: " + String.join(", ", matchedKeywords) + ".");
        } else {
            feedback.add("Missing core technical concepts expected for this " + topic + " question.");
        }
        for (String m : misconceptions) {
            feedback.add("Incorrect statement: " + m);
        }

        List<String> tips = new ArrayList<>();
        if (!missingKeywords.isEmpty()) {
            tips.add("Cover missing concepts: " + String.join(", ", missingKeywords) + ".");
        }
        if (wordCount < 15) {
            tips.add("Give a complete answer with exact mechanism, example, and key difference.");
        }
        tips.add("Verify every claim before speaking—avoid guessing terminology.");

        payload.keyFeedback = String.join(" | ", feedback);
        payload.improvementTips = String.join(" | ", tips);
        return payload;
    }

    private boolean containsConcept(String lowerAnswer, String keyword) {
        return lowerAnswer.contains(keyword);
    }

    public List<InterviewSession> getRecentSessions() {
        return sessionRepository.findTop10ByOrderByCreatedAtDesc();
    }

    public DashboardSummaryResponse getDashboardSummary() {
        List<InterviewSession> sessions = sessionRepository.findAllByOrderByCreatedAtAsc();
        DashboardSummaryResponse response = new DashboardSummaryResponse();

        response.setTotalMockInterviews(sessions.size());

        if (sessions.isEmpty()) {
            response.setAverageScore(0);
            response.setTopSkill("Java");
            response.setProgressLabels(List.of("Start"));
            response.setProgressScores(List.of(0));
            return response;
        }

        double avg = sessions.stream().mapToInt(InterviewSession::getOverallScore).average().orElse(0);
        response.setAverageScore((int) Math.round(avg));

        Map<String, List<Integer>> scoresByTopic = new HashMap<>();
        for (InterviewSession s : sessions) {
            scoresByTopic.computeIfAbsent(s.getTopic(), k -> new ArrayList<>()).add(s.getOverallScore());
        }

        String bestTopic = "Java";
        double bestAvg = -1;
        for (Map.Entry<String, List<Integer>> entry : scoresByTopic.entrySet()) {
            double topicAvg = entry.getValue().stream().mapToInt(Integer::intValue).average().orElse(0);
            if (topicAvg > bestAvg) {
                bestAvg = topicAvg;
                bestTopic = entry.getKey();
            }
        }
        response.setTopSkill(bestTopic);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");
        List<String> labels = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();
        int startIndex = Math.max(0, sessions.size() - 7);
        for (int i = startIndex; i < sessions.size(); i++) {
            InterviewSession s = sessions.get(i);
            labels.add(s.getCreatedAt().format(fmt) + " #" + s.getId());
            scores.add(s.getOverallScore());
        }
        response.setProgressLabels(labels);
        response.setProgressScores(scores);

        return response;
    }

    private int clamp(int val) {
        return Math.max(5, Math.min(98, val));
    }

    private static class EvaluationPayload {
        int technicalScore;
        int communicationScore;
        int problemSolvingScore;
        int confidenceScore;
        int overallScore;
        String keyFeedback;
        String improvementTips;
    }
}