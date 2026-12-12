package com.pecacm.backend.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.pecacm.backend.exception.AcmException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/* Cloudinary-backed ImageStorage; storage keys are Cloudinary public ids */
@Service
public class CloudinaryService implements ImageStorage {

    private static final Logger logger = LoggerFactory.getLogger(CloudinaryService.class);

    /* null when CLOUDINARY_URL is not set, so the rest of the app still starts without it */
    private final Cloudinary cloudinary;

    public CloudinaryService(@Value("${cloudinary.url:}") String cloudinaryUrl) {
        this.cloudinary = cloudinaryUrl.isBlank() ? null : new Cloudinary(cloudinaryUrl);
    }

    @Override
    public StoredImage upload(MultipartFile file, String folder) {
        if (cloudinary == null) {
            throw new AcmException("Image uploads are not configured", HttpStatus.SERVICE_UNAVAILABLE);
        }
        try {
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap("folder", folder));
            return new StoredImage((String) result.get("secure_url"), (String) result.get("public_id"));
        } catch (Exception ex) {
            logger.error("Cloudinary upload failed", ex);
            throw new AcmException("Image upload failed", HttpStatus.BAD_GATEWAY);
        }
    }

    @Override
    public void deleteQuietly(String publicId) {
        if (cloudinary == null) return;
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (Exception ex) {
            logger.warn("Could not delete Cloudinary asset {}", publicId, ex);
        }
    }
}
