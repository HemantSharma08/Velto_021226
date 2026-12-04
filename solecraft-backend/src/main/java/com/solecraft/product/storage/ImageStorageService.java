package com.solecraft.product.storage;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorageService {

    String store(MultipartFile file, String subDirectory);

    void delete(String imageUrl);
}
