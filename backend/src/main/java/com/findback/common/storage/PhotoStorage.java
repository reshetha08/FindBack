package com.findback.common.storage;

public interface PhotoStorage {
	String upload(byte[] content, String contentType, String folder);
}
