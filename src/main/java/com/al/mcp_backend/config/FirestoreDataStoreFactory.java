package com.al.mcp_backend.config;

import com.google.api.client.util.store.AbstractDataStoreFactory;
import com.google.api.client.util.store.DataStore;

import java.io.IOException;
import java.io.Serializable;

public class FirestoreDataStoreFactory extends AbstractDataStoreFactory {

    @Override
    protected <V extends Serializable> DataStore<V> createDataStore(String id) throws IOException {
        return new FirestoreDataStore<>(this, id);
    }
}
