package com.smile.joyhomeserver.service;

import com.smile.joyhomeserver.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;

/** 头像文件保存与读取。头像文件名使用随机 UUID，避免使用用户输入的文件名。 */
@Service
public class AvatarStorageService {

    private static final long DEFAULT_MAX_BYTES = 5 * 1024 * 1024L;

    private final Path root;

    private final long maxBytes;

    public AvatarStorageService(
            @Value("${app.avatar.storage-dir:uploads/avatars}") String storageDir,
            @Value("${app.avatar.max-bytes:5242880}") long maxBytes) {
        this.root = Paths.get(storageDir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes > 0 ? maxBytes : DEFAULT_MAX_BYTES;
    }

    @PostConstruct
    void createStorageDirectory() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建头像存储目录: " + root, e);
        }
    }

    /** 保存头像并返回随机文件名。 */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择头像图片");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessException(400, "头像图片不能超过5MB");
        }

        String extension = extensionFor(file.getContentType(), file.getOriginalFilename());
        if (extension == null) {
            throw new BusinessException(400, "头像只支持 JPG、PNG、WEBP 或 GIF 图片");
        }

        String filename = UUID.randomUUID() + extension;
        Path target = root.resolve(filename).normalize();
        if (!target.getParent().equals(root)) {
            throw new BusinessException(400, "头像文件名无效");
        }
        try {
            file.transferTo(target);
            return filename;
        } catch (IOException | IllegalStateException e) {
            throw new BusinessException(500, "头像保存失败");
        }
    }

    public Resource load(String filename) {
        if (filename == null || !filename.matches("[A-Za-z0-9-]+\\.(jpg|jpeg|png|webp|gif)")) {
            return null;
        }
        Path file = root.resolve(filename).normalize();
        if (!file.getParent().equals(root) || !Files.isRegularFile(file)) {
            return null;
        }
        try {
            Resource resource = new UrlResource(file.toUri());
            return resource.exists() && resource.isReadable() ? resource : null;
        } catch (MalformedURLException e) {
            return null;
        }
    }

    public String contentType(String filename) {
        String type = filename == null ? null : filename.toLowerCase(Locale.ROOT);
        if (type != null && type.endsWith(".png")) {
            return "image/png";
        }
        if (type != null && type.endsWith(".webp")) {
            return "image/webp";
        }
        if (type != null && type.endsWith(".gif")) {
            return "image/gif";
        }
        return "image/jpeg";
    }

    public void delete(String filename) {
        if (filename == null || !filename.matches("[A-Za-z0-9-]+\\.(jpg|jpeg|png|webp|gif)")) {
            return;
        }
        try {
            Files.deleteIfExists(root.resolve(filename).normalize());
        } catch (IOException ignored) {
            // 删除旧头像失败不影响新头像已经保存和生效。
        }
    }

    private String extensionFor(String contentType, String originalFilename) {
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (type.equals("image/jpeg") || type.equals("image/jpg")) {
            return ".jpg";
        }
        if (type.equals("image/png")) {
            return ".png";
        }
        if (type.equals("image/webp")) {
            return ".webp";
        }
        if (type.equals("image/gif")) {
            return ".gif";
        }

        String name = originalFilename == null ? "" : originalFilename.toLowerCase(Locale.ROOT);
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return ".jpg";
        }
        if (name.endsWith(".png")) {
            return ".png";
        }
        if (name.endsWith(".webp")) {
            return ".webp";
        }
        if (name.endsWith(".gif")) {
            return ".gif";
        }
        return null;
    }
}
