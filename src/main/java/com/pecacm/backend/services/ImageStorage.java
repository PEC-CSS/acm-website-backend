package com.pecacm.backend.services;

import org.springframework.web.multipart.MultipartFile;

/*
 * Provider-agnostic image storage. Callers only keep the public URL and an opaque storage key,
 * so the backing host (Cloudinary today) can be swapped by adding another implementation.
 */
public interface ImageStorage {

    /* url: publicly served address; key: provider-specific id needed to delete the file later */
    record StoredImage(String url, String key) {
    }

    StoredImage upload(MultipartFile file, String folder);

    /* Best effort: a leftover file must not fail the request that removed the database row */
    void deleteQuietly(String key);
}
