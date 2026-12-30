package com.findback.common.storage;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DevPhotoStorage implements PhotoStorage {

	private static final Logger log = LoggerFactory.getLogger(DevPhotoStorage.class);

	@Override
	public String upload(byte[] content, String contentType, String folder) {
		String url = "https://example.invalid/photo/" + UUID.randomUUID();
		log.info("[DEV PHOTO STORAGE] Skipping upload ({} bytes, {}, folder={}) -> {}", content.length, contentType, folder, url);
		return url;
	}

	@Override
	public void delete(String url) {
		log.info("[DEV PHOTO STORAGE] Skipping delete -> {}", url);
	}
}
