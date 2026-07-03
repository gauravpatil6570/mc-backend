package com.al.mcp_backend.service;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;
import com.google.api.services.gmail.model.MessagePartHeader;
import org.springframework.stereotype.Service;

import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ByteArrayOutputStream;
import java.util.*;

@Service
public class GmailService {
    private static final String APPLICATION_NAME = "MCP Backend";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final String TOKENS_DIRECTORY_PATH = "tokens";
    private static final List<String> SCOPES = Collections.singletonList(GmailScopes.MAIL_GOOGLE_COM);
    private static final String CREDENTIALS_FILE_PATH = "/credentials.json";

    public Gmail getGmailService(String userId) throws Exception {
        final NetHttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
        InputStream in = GmailService.class.getResourceAsStream(CREDENTIALS_FILE_PATH);
        if (in == null) {
            throw new RuntimeException("Resource not found: " + CREDENTIALS_FILE_PATH);
        }
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT, JSON_FACTORY, clientSecrets, SCOPES)
                .setDataStoreFactory(new com.al.mcp_backend.config.FirestoreDataStoreFactory())
                .setAccessType("offline")
                .build();
                
        Credential credential = flow.loadCredential(userId);
        if (credential == null) {
            throw new RuntimeException("User not authenticated. Please log in with Google.");
        }
        
        return new Gmail.Builder(HTTP_TRANSPORT, JSON_FACTORY, credential)
                .setApplicationName(APPLICATION_NAME)
                .build();
    }
    
    public List<Map<String, Object>> fetchLatestEmails(String userId) {
        List<Map<String, Object>> formattedEmails = new ArrayList<>();
        try {
            Gmail service = getGmailService(userId);
            ListMessagesResponse response = service.users().messages().list("me")
                    .setQ("in:inbox category:primary")
                    .setMaxResults(10L)
                    .execute();
                    
            List<Message> messages = response.getMessages();
            if (messages == null || messages.isEmpty()) {
                return formattedEmails;
            }
            
            for (Message msg : messages) {
                Message fullMsg = service.users().messages().get("me", msg.getId()).setFormat("full").execute();
                
                String subject = "No Subject";
                String sender = "Unknown";
                String name = "Unknown";
                String time = "Just Now";
                boolean isFollowUp = false;
                
                List<MessagePartHeader> headers = fullMsg.getPayload().getHeaders();
                for (MessagePartHeader header : headers) {
                    if (header.getName().equalsIgnoreCase("Subject")) {
                        subject = header.getValue();
                        if (subject.toLowerCase().startsWith("re:")) {
                            isFollowUp = true;
                        }
                    } else if (header.getName().equalsIgnoreCase("In-Reply-To") || header.getName().equalsIgnoreCase("References")) {
                        isFollowUp = true;
                    } else if (header.getName().equalsIgnoreCase("From")) {
                        sender = header.getValue();
                        if (sender.contains("<")) {
                            name = sender.substring(0, sender.indexOf("<")).replace("\"", "").trim();
                            sender = sender.substring(sender.indexOf("<") + 1, sender.indexOf(">"));
                        } else {
                            name = sender;
                        }
                    } else if (header.getName().equalsIgnoreCase("Date")) {
                        String dateStr = header.getValue();
                        String[] parts = dateStr.split(" ");
                        if (parts.length > 4) {
                            time = parts[4]; 
                        } else {
                            time = dateStr;
                        }
                    }
                }
                
                String content = getMessageBody(fullMsg.getPayload());
                if (content == null || content.trim().isEmpty() || "No content".equals(content)) {
                    content = fullMsg.getSnippet() != null ? fullMsg.getSnippet() : "No content";
                }
                
                Map<String, Object> emailData = new HashMap<>();
                emailData.put("id", msg.getId());
                emailData.put("threadId", msg.getThreadId());
                emailData.put("subject", subject);
                emailData.put("sender", sender);
                emailData.put("name", name);
                emailData.put("time", time);
                emailData.put("receivedTimestamp", fullMsg.getInternalDate());
                emailData.put("isFollowUp", isFollowUp);
                emailData.put("content", content);
                formattedEmails.add(emailData);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Failed to fetch emails: " + e.getMessage());
        }
        return formattedEmails;
    }

    public void sendEmail(String userId, String to, String subject, String bodyText) throws Exception {
        Gmail service = getGmailService(userId);
        
        Properties props = new Properties();
        Session session = Session.getDefaultInstance(props, null);
        MimeMessage email = new MimeMessage(session);
        
        email.setFrom(new InternetAddress("me"));
        email.addRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(to));
        email.setSubject(subject);
        email.setText(bodyText);
        
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        email.writeTo(buffer);
        byte[] rawMessageBytes = buffer.toByteArray();
        String encodedEmail = Base64.getUrlEncoder().encodeToString(rawMessageBytes);
        
        Message message = new Message();
        message.setRaw(encodedEmail);
        
        service.users().messages().send("me", message).execute();
    }

    private String getMessageBody(MessagePart payload) {
        if (payload == null) return "No content";
        
        String mimeType = payload.getMimeType();
        if (mimeType != null && mimeType.startsWith("text/plain")) {
            if (payload.getBody() != null && payload.getBody().getData() != null) {
                return new String(Base64.getUrlDecoder().decode(payload.getBody().getData()));
            }
        }
        
        if (payload.getParts() != null) {
            String htmlFallback = null;
            for (MessagePart part : payload.getParts()) {
                String partMime = part.getMimeType();
                if (partMime != null && partMime.startsWith("text/plain")) {
                    String text = getMessageBody(part);
                    if (!"No content".equals(text)) return text;
                } else if (partMime != null && partMime.startsWith("multipart/")) {
                    String nested = getMessageBody(part);
                    if (!"No content".equals(nested)) return nested;
                } else if (partMime != null && partMime.startsWith("text/html")) {
                    htmlFallback = getMessageBody(part);
                }
            }
            if (htmlFallback != null && !"No content".equals(htmlFallback)) {
                return htmlFallback;
            }
        }
        
        if (mimeType != null && mimeType.startsWith("text/html")) {
            if (payload.getBody() != null && payload.getBody().getData() != null) {
                String html = new String(Base64.getUrlDecoder().decode(payload.getBody().getData()));
                return html.replaceAll("(?i)<br[^>]*>", "\n").replaceAll("<[^>]*>", "").replaceAll("&nbsp;", " ").trim();
            }
        }
        
        return "No content";
    }
}
