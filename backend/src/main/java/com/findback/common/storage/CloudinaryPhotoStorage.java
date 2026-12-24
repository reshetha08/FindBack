package com.findback.common.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.IOException;
import java.util.Map;

public class CloudinaryPhotoStorage implements PhotoStorage {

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
}
