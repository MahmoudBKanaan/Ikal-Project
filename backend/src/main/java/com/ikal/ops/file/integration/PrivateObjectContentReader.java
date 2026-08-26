package com.ikal.ops.file.integration;

/** Reads a bounded private object for server-side validation or a controlled public projection. */
public interface PrivateObjectContentReader {
    byte[] readPrivate(String storageKey, long maximumBytes);
}
