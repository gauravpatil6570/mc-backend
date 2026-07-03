package com.al.mcp_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AIService {
    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();

    public Map<String, Object> analyzeEmail(String emailContext) {
        String prompt = "You are an expert AI Customer Support Analyst. Read the following customer email and provide a detailed structured analysis, including a drafted reply.\n" +
                "IMPORTANT: When writing the drafted reply, always sign off exactly with:\n\nAbstract Layers Support Team\n9090909090\n\nDo not use placeholders like [Your Name] or [Company Name].\n\n" +
                "CRITICAL: Address the drafted reply to the name specified in the 'From:' field at the top of the email context. Do NOT address the reply to names found in quoted text (e.g., 'On ... wrote:').\n\n" +
                "CRITICAL PRIORITY RULES: Any email requesting a replacement, return, or reporting a defective/wrong item MUST be classified as 'High' priority.\n\n" +
                "Also, in the 'extractedDetails' array, use **markdown bold** to highlight the most important entities inside the sentences (e.g., **dates**, **Booking IDs**, **hotel names**, **amounts**, or **sentiment keywords**).\n\n" +
                "Customer Email:\n================\n" + emailContext + "\n================\n\n" +
                "Return ONLY a JSON object exactly matching this schema:\n{\n  \"sentiment\": \"Positive\"|\"Negative\"|\"Neutral\",\n  \"category\": \"String\",\n  \"priority\": \"High\"|\"Medium\"|\"Low\",\n  \"confidenceScore\": Number (0-100),\n  \"recommendedAction\": \"String\",\n  \"extractedDetails\": [\"String\", \"String\"],\n  \"draftedReply\": \"String (format with actual \\n\\n for paragraphs)\"\n}";
        
        String responseText = callGemini(prompt);
        try {
            // Strip markdown JSON block if present
            if (responseText.startsWith("```json")) {
                responseText = responseText.substring(7);
                if (responseText.endsWith("```")) {
                    responseText = responseText.substring(0, responseText.length() - 3);
                }
            }
            return mapper.readValue(responseText, Map.class);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to parse Gemini response: " + responseText);
        }
    }

    public String refineDraft(String emailContext, String currentDraft, String action, String customInstructions) {
        String prompt = "You are a professional email assistant. Review the following email context and the current draft reply. Modify the draft according to the requested action.\n\nContext:\n" + emailContext + "\n\nCurrent Draft:\n" + currentDraft + "\n\nAction to perform: " + action + "\n\nCustom Instructions: " + (customInstructions != null ? customInstructions : "None") + "\n\nReturn ONLY the modified draft text. Do not wrap it in quotes or markdown. Maintain professional formatting with line breaks.";
        return callGemini(prompt).trim();
    }

    private String callGemini(String prompt) {
        if (geminiApiKey == null || geminiApiKey.isEmpty() || geminiApiKey.equals("your_gemini_api_key_here")) {
            throw new RuntimeException("GEMINI_API_KEY is missing or invalid. Please set it in application.properties.");
        }
        
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + geminiApiKey;
        
        Map<String, Object> part = new HashMap<>();
        part.put("text", prompt);
        
        Map<String, Object> content = new HashMap<>();
        content.put("parts", Collections.singletonList(part));
        
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", Collections.singletonList(content));
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
        
        ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
        
        if (response.getBody() != null) {
            try {
                List<Map> candidates = (List<Map>) response.getBody().get("candidates");
                Map contentObj = (Map) candidates.get(0).get("content");
                List<Map> parts = (List<Map>) contentObj.get("parts");
                return (String) parts.get(0).get("text");
            } catch (Exception e) {
                throw new RuntimeException("Unexpected response format from Gemini: " + response.getBody());
            }
        }
        throw new RuntimeException("No response from Gemini API");
    }
}
