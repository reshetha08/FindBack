package com.findback.common.storage;

public interface PhotoStorage {
	String upload(byte[] content, String contentType, String folder);

	void delete(String url);
}
