package com.al.mcp_backend.service;

import com.al.mcp_backend.model.Transaction;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class TATMonitorService {

    @Autowired
    private GmailService gmailService;

    // Run every 15 minutes (900000 ms)
    @Scheduled(fixedRate = 900000)
    public void checkTATBreaches() {
        System.out.println("Running TAT Breach Monitor...");
        try {
            // TODO: Multi-tenant Support
            // TATMonitorService needs to iterate over all users in the Firestore 'oauth_tokens_StoredCredential'
            // collection and run the TAT check for each user's emails and transactions.
            // Temporarily disabled while OAuth 2.0 multi-user architecture is stabilized.
            System.out.println("TAT check skipped: Pending multi-tenant implementation.");
        } catch (Exception e) {
            System.err.println("Error running TAT Monitor: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
