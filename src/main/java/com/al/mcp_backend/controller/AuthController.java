package com.al.mcp_backend.controller;

import com.al.mcp_backend.config.FirestoreDataStoreFactory;
import com.google.api.client.auth.oauth2.AuthorizationCodeRequestUrl;
import com.google.api.client.auth.oauth2.TokenResponse;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.GmailScopes;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final String CREDENTIALS_FILE_PATH = "/credentials.json";

    @org.springframework.beans.factory.annotation.Value("${app.frontend.url}")
    private String frontendUrl;

    @org.springframework.beans.factory.annotation.Value("${app.backend.url}")
    private String backendUrl;

    private GoogleAuthorizationCodeFlow getFlow() throws Exception {
        NetHttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
        InputStream in = AuthController.class.getResourceAsStream(CREDENTIALS_FILE_PATH);
        if (in == null) {
            throw new RuntimeException("Resource not found: " + CREDENTIALS_FILE_PATH);
        }
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        return new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT, JSON_FACTORY, clientSecrets, Collections.singletonList(GmailScopes.MAIL_GOOGLE_COM))
                .setDataStoreFactory(new FirestoreDataStoreFactory())
                .setAccessType("offline")
                .setApprovalPrompt("force")
                .build();
    }

    @GetMapping("/url")
    public ResponseEntity<Map<String, String>> getAuthUrl() throws Exception {
        String state = UUID.randomUUID().toString();
        AuthorizationCodeRequestUrl authUrl = getFlow().newAuthorizationUrl()
                .setRedirectUri(backendUrl + "/api/auth/callback")
                .setState(state);
        
        Map<String, String> response = new HashMap<>();
        response.put("url", authUrl.build());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/callback")
    public void oauthCallback(@RequestParam String code, @RequestParam String state, HttpServletResponse response) throws Exception {
        TokenResponse tokenResponse = getFlow().newTokenRequest(code)
                .setRedirectUri(backendUrl + "/api/auth/callback")
                .execute();
        
        String userId = UUID.randomUUID().toString();
        
        getFlow().createAndStoreCredential(tokenResponse, userId);

        response.sendRedirect(frontendUrl + "?userId=" + userId);
    }
}
