package com.al.mcp_backend.config;

import com.google.api.client.util.store.AbstractDataStore;
import com.google.api.client.util.store.DataStoreFactory;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.cloud.FirestoreClient;

import java.io.*;
import java.util.*;

public class FirestoreDataStore<V extends Serializable> extends AbstractDataStore<V> {

    private final String collectionName;
    private final Firestore db;

    public FirestoreDataStore(DataStoreFactory dataStoreFactory, String id) {
        super(dataStoreFactory, id);
        this.collectionName = "oauth_tokens_" + id;
        this.db = FirestoreClient.getFirestore();
    }

    @Override
    public Set<String> keySet() throws IOException {
        return new HashSet<>();
    }

    @Override
    public Collection<V> values() throws IOException {
        return new ArrayList<>();
    }

    @Override
    @SuppressWarnings("unchecked")
    public V get(String key) throws IOException {
        try {
            var doc = db.collection(collectionName).document(key).get().get();
            if (doc.exists() && doc.contains("data")) {
                String base64Data = doc.getString("data");
                if (base64Data != null) {
                    byte[] bytes = Base64.getDecoder().decode(base64Data);
                    try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
                        return (V) ois.readObject();
                    }
                }
            }
            return null;
        } catch (Exception e) {
            throw new IOException("Failed to get key: " + key, e);
        }
    }

    @Override
    public FirestoreDataStore<V> set(String key, V value) throws IOException {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
                oos.writeObject(value);
            }
            String base64Data = Base64.getEncoder().encodeToString(baos.toByteArray());
            
            Map<String, Object> data = new HashMap<>();
            data.put("data", base64Data);
            db.collection(collectionName).document(key).set(data).get();
            return this;
        } catch (Exception e) {
            throw new IOException("Failed to set key: " + key, e);
        }
    }

    @Override
    public FirestoreDataStore<V> clear() throws IOException {
        return this;
    }

    @Override
    public FirestoreDataStore<V> delete(String key) throws IOException {
        try {
            db.collection(collectionName).document(key).delete().get();
            return this;
        } catch (Exception e) {
            throw new IOException("Failed to delete key: " + key, e);
        }
    }
}
