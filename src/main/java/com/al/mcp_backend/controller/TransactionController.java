package com.al.mcp_backend.controller;

import com.al.mcp_backend.model.Transaction;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private String getCollectionName(String userId) {
        return (userId != null && !userId.isEmpty()) ? "transactions_" + userId : "transactions";
    }

    @GetMapping
    public List<Transaction> getAllTransactions(@RequestHeader(value="X-User-Id", required=false) String userId) throws ExecutionException, InterruptedException {
        Firestore db = FirestoreClient.getFirestore();
        ApiFuture<QuerySnapshot> future = db.collection(getCollectionName(userId)).get();
        List<QueryDocumentSnapshot> documents = future.get().getDocuments();
        
        List<Transaction> transactions = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            Transaction transaction = document.toObject(Transaction.class);
            if (transaction != null) {
                // The ID is sometimes not serialized inside the document, so explicitly set it if empty
                if (transaction.getId() == null) {
                    transaction.setId(document.getId());
                }
                transactions.add(transaction);
            }
        }
        return transactions;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransactionById(@RequestHeader(value="X-User-Id", required=false) String userId, @PathVariable String id) throws ExecutionException, InterruptedException {
        Firestore db = FirestoreClient.getFirestore();
        DocumentReference docRef = db.collection(getCollectionName(userId)).document(id);
        ApiFuture<DocumentSnapshot> future = docRef.get();
        DocumentSnapshot document = future.get();

        if (document.exists()) {
            Transaction transaction = document.toObject(Transaction.class);
            if (transaction != null && transaction.getId() == null) {
                transaction.setId(document.getId());
            }
            return ResponseEntity.ok(transaction);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<?> createTransaction(@RequestHeader(value="X-User-Id", required=false) String userId, @RequestBody Transaction transaction) {
        try {
            Firestore db = FirestoreClient.getFirestore();
            String id = transaction.getId();
            if (id == null || id.isEmpty()) {
                id = db.collection(getCollectionName(userId)).document().getId();
                transaction.setId(id);
            }
            
            ApiFuture<WriteResult> collectionsApiFuture = db.collection(getCollectionName(userId)).document(id).set(transaction);
            collectionsApiFuture.get(); 
            return ResponseEntity.ok(transaction);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(java.util.Collections.singletonMap("error", "Failed: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Transaction> updateTransaction(@RequestHeader(value="X-User-Id", required=false) String userId, @PathVariable String id, @RequestBody Transaction transactionDetails) throws ExecutionException, InterruptedException {
        Firestore db = FirestoreClient.getFirestore();
        DocumentReference docRef = db.collection(getCollectionName(userId)).document(id);
        ApiFuture<DocumentSnapshot> future = docRef.get();
        DocumentSnapshot document = future.get();

        if (document.exists()) {
            Transaction transaction = document.toObject(Transaction.class);
            if (transaction == null) {
                transaction = new Transaction();
            }
            transaction.setId(id); // Ensure ID is correct
            
            if (transactionDetails.getThreadId() != null) transaction.setThreadId(transactionDetails.getThreadId());
            if (transactionDetails.getSender() != null) transaction.setSender(transactionDetails.getSender());
            if (transactionDetails.getSubject() != null) transaction.setSubject(transactionDetails.getSubject());
            if (transactionDetails.getCategory() != null) transaction.setCategory(transactionDetails.getCategory());
            if (transactionDetails.getSentiment() != null) transaction.setSentiment(transactionDetails.getSentiment());
            if (transactionDetails.getPriority() != null) transaction.setPriority(transactionDetails.getPriority());
            if (transactionDetails.getReceivedTime() != null) transaction.setReceivedTime(transactionDetails.getReceivedTime());
            if (transactionDetails.getRepliedTime() != null) transaction.setRepliedTime(transactionDetails.getRepliedTime());
            if (transactionDetails.getTatSeconds() != null) transaction.setTatSeconds(transactionDetails.getTatSeconds());
            if (transactionDetails.getStatus() != null) transaction.setStatus(transactionDetails.getStatus());
            
            ApiFuture<WriteResult> writeResult = docRef.set(transaction);
            writeResult.get();
            return ResponseEntity.ok(transaction);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
