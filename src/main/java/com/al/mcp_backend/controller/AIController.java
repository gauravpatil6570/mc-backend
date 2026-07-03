package com.al.mcp_backend.controller;

import com.al.mcp_backend.service.AIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.Collections;

@RestController
@RequestMapping("/api")
public class AIController {

    @Autowired
    private AIService aiService;

    @PostMapping("/analyze")
    public ResponseEntity<?> analyze(@RequestBody Map<String, String> request) {
        String emailContext = request.get("emailContext");
        if (emailContext == null) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("error", "emailContext is required"));
        }
        
        try {
            Map<String, Object> result = aiService.analyzeEmail(emailContext);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Collections.singletonMap("error", e.getMessage()));
        }
    }

    @PostMapping("/refine-draft")
    public ResponseEntity<?> refineDraft(@RequestBody Map<String, String> request) {
        String emailContext = request.get("emailContext");
        String currentDraft = request.get("currentDraft");
        String action = request.get("action");
        String customInstructions = request.get("customInstructions");
        
        try {
            String refined = aiService.refineDraft(emailContext, currentDraft, action, customInstructions);
            return ResponseEntity.ok(Collections.singletonMap("refinedDraft", refined));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Collections.singletonMap("error", e.getMessage()));
        }
    }
}
