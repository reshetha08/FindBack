package com.findback.common.config;

import com.findback.common.storage.CloudinaryPhotoStorage;
import com.findback.common.storage.DevPhotoStorage;
import com.findback.common.storage.PhotoStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

	private static final Logger log = LoggerFactory.getLogger(StorageConfig.class);

	@Bean
	public PhotoStorage photoStorage(
			@Value("${app.cloudinary.cloud-name:}") String cloudName,
			@Value("${app.cloudinary.api-key:}") String apiKey,
			@Value("${app.cloudinary.api-secret:}") String apiSecret) {
		if (isBlank(cloudName) || isBlank(apiKey) || isBlank(apiSecret)) {
			log.info("Cloudinary credentials not set; using DevPhotoStorage");
			return new DevPhotoStorage();
		}
		log.info("Cloudinary credentials detected; using CloudinaryPhotoStorage");
		return new CloudinaryPhotoStorage(cloudName.trim(), apiKey.trim(), apiSecret.trim());
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
