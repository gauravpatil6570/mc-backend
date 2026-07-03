package com.al.mcp_backend.controller;

import com.al.mcp_backend.service.GmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class EmailController {

    @Autowired
    private GmailService gmailService;

    @PostMapping("/fetch-emails")
    public ResponseEntity<?> fetchEmails(@RequestHeader(value="X-User-Id", required=false) String userId, @RequestBody Map<String, String> request) throws InterruptedException {
        if (userId == null || userId.isEmpty()) {
            return ResponseEntity.status(401).body(Collections.singletonMap("error", "Unauthorized: X-User-Id missing"));
        }
        String mode = request.get("mode");
        
        if ("live".equalsIgnoreCase(mode)) {
            try {
                List<Map<String, Object>> liveEmails = gmailService.fetchLatestEmails(userId);
                return ResponseEntity.ok(Collections.singletonMap("emails", liveEmails));
            } catch (Exception e) {
                e.printStackTrace();
                return ResponseEntity.status(500).body(Collections.singletonMap("error", "Failed to fetch live emails: " + e.getMessage()));
            }
        }
        
        // Return mocks for staging
        Thread.sleep(800);
        return ResponseEntity.ok(Collections.singletonMap("emails", getMockEmails()));
    }
    
    @PostMapping("/send-email")
    public ResponseEntity<?> sendEmail(@RequestHeader(value="X-User-Id", required=false) String userId, @RequestBody Map<String, String> request) throws InterruptedException {
        if (userId == null || userId.isEmpty()) {
            return ResponseEntity.status(401).body(Collections.singletonMap("error", "Unauthorized: X-User-Id missing"));
        }
        String to = request.get("to");
        String subject = request.get("subject");
        String body = request.get("body");
        
        try {
            gmailService.sendEmail(userId, to, subject, body);
            return ResponseEntity.ok(Collections.singletonMap("success", true));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Collections.singletonMap("error", "Failed to send email"));
        }
    }

    private List<Map<String, Object>> getMockEmails() {
        List<Map<String, Object>> mocks = new ArrayList<>();
        Map<String, Object> m1 = new HashMap<>();
        m1.put("id", "mock1");
        m1.put("sender", "sara.jenkins@innovatedigital.co");
        m1.put("name", "sara jenkins");
        m1.put("subject", "Phenomenal job on our mobile app launch!");
        m1.put("time", "08:45 PM");
        m1.put("content", "Hi Team,\n\nI just wanted to drop a quick note to say how incredibly pleased we are with the mobile app your agency launched for us last week. The design is sleek, the onboarding flows are buttery smooth, and we've already seen a 35% increase in user engagement! Your engineering team's attention to detail was top-notch.\n\nBest,\nSara");
        m1.put("isFollowUp", false);
        
        Map<String, Object> m2 = new HashMap<>();
        m2.put("id", "mock2");
        m2.put("sender", "david.miller@vertexsol.com");
        m2.put("name", "david miller");
        m2.put("subject", "Request for full refund on Sprint 2 deliverables");
        m2.put("time", "02:52 AM");
        m2.put("content", "To whom it may concern,\n\nI am writing to formally request a refund for the invoice payment of $4,500 made on June 15th for Sprint 2. Unfortunately, the milestone deliverables did not meet our initial scope requirements, and the dashboard is still throwing multiple critical errors. I would like a refund immediately.\n\nDavid");
        m2.put("isFollowUp", false);

        Map<String, Object> m3 = new HashMap<>();
        m3.put("id", "mock3");
        m3.put("sender", "marcus.vance@retailflow.io");
        m3.put("name", "marcus vance");
        m3.put("subject", "Re: Extremely frustrated with communication delays");
        m3.put("time", "Yesterday");
        m3.put("content", "Hi,\n\nI have to say, I am extremely frustrated. I sent an email on Tuesday asking for an update on our API integration deliverables, and I have yet to receive a response. Our launch is scheduled in two weeks, and we cannot afford to be left in the dark like this. This lack of communication is unacceptable.\n\nMarcus");
        m3.put("isFollowUp", true);

        mocks.add(m1);
        mocks.add(m2);
        mocks.add(m3);
        return mocks;
    }
}
