package com.findback.common.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.IOException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CloudinaryPhotoStorage implements PhotoStorage {

	private static final Logger log = LoggerFactory.getLogger(CloudinaryPhotoStorage.class);

	private final Cloudinary cloudinary;

	public CloudinaryPhotoStorage(String cloudName, String apiKey, String apiSecret) {
		this.cloudinary = new Cloudinary(ObjectUtils.asMap(
				"cloud_name", cloudName,
				"api_key", apiKey,
				"api_secret", apiSecret,
				"secure", true));
	}

	@Override
	@SuppressWarnings("unchecked")
	public String upload(byte[] content, String contentType, String folder) {
		try {
			Map<String, Object> result = cloudinary.uploader().upload(
					content,
					ObjectUtils.asMap(
							"folder", folder,
							"resource_type", "image"));
			Object secureUrl = result.get("secure_url");
			if (secureUrl == null) {
				throw new IllegalStateException("Cloudinary upload did not return a secure_url");
			}
			return secureUrl.toString();
		} catch (IOException ex) {
			throw new IllegalStateException("Failed to upload photo to Cloudinary", ex);
		}
	}

	@Override
	public void delete(String url) {
		String publicId = extractPublicId(url);
		if (publicId == null) {
			return;
		}
		try {
			cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", "image"));
		} catch (Exception ex) {
			log.warn("Failed to delete Cloudinary photo (publicId={})", publicId, ex);
		}
	}

	private String extractPublicId(String url) {
		if (url == null || url.isBlank()) {
			return null;
		}
		int uploadIdx = url.indexOf("/upload/");
		if (uploadIdx < 0) {
			return null;
		}
		String path = url.substring(uploadIdx + "/upload/".length());
		int queryIdx = path.indexOf('?');
		if (queryIdx >= 0) {
			path = path.substring(0, queryIdx);
		}
		path = path.replaceFirst("^v\\d+/", "");
		int dotIdx = path.lastIndexOf('.');
		if (dotIdx > 0) {
			path = path.substring(0, dotIdx);
		}
		return path.isBlank() ? null : path;
	}
}
