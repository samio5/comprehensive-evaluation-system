package com.sam.evaluation.service;

import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.dto.ApplicationDetail;
import com.sam.evaluation.entity.Attachment;
import com.sam.evaluation.entity.BonusApplication;
import com.sam.evaluation.mapper.AttachmentMapper;
import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.LoginUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Proof files of applications, stored on local disk under {@code app.upload-dir}. Only PDF, JPG and
 * PNG files are accepted, and the first bytes of the file must match the extension.
 */
@Slf4j
@Service
public class AttachmentService {

    public static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    public static final int MAX_FILES_PER_APPLICATION = 5;

    /** Allowed extensions with their content type and the bytes every such file starts with. */
    private static final Map<String, FileType> TYPES = Map.of(
            "pdf", new FileType("application/pdf", new byte[]{'%', 'P', 'D', 'F'}),
            "png", new FileType("image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G'}),
            "jpg", new FileType("image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
            "jpeg", new FileType("image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}));

    private final AttachmentMapper attachmentMapper;
    private final SysUserMapper userMapper;
    private final ApplicationService applicationService;
    private final Path uploadDir;

    public AttachmentService(AttachmentMapper attachmentMapper, SysUserMapper userMapper,
                             ApplicationService applicationService,
                             @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.attachmentMapper = attachmentMapper;
        this.userMapper = userMapper;
        this.applicationService = applicationService;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * Stores a proof file for the owner's draft or returned application.
     *
     * @throws BusinessException 400 for an empty, too large or wrong file; 409 if the application can no
     *                           longer be changed or already has the maximum number of files
     */
    public ApplicationDetail.AttachmentView upload(LoginUser user, Long applicationId, MultipartFile file) {
        BonusApplication application = applicationService.getOwnEditable(user, applicationId);
        if (applicationService.attachmentsOf(application.getId()).size() >= MAX_FILES_PER_APPLICATION) {
            throw BusinessException.conflict("An application can have at most " + MAX_FILES_PER_APPLICATION + " files");
        }
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("The file is empty");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw BusinessException.badRequest("File is larger than 5 MB");
        }
        String originalName = cleanName(file.getOriginalFilename());
        String extension = extensionOf(originalName);
        FileType type = TYPES.get(extension);
        if (type == null) {
            throw BusinessException.badRequest("Only PDF, JPG and PNG files are allowed");
        }
        if (!startsWith(file, type.signature())) {
            throw BusinessException.badRequest("The file content does not match its ." + extension + " extension");
        }

        LocalDate today = LocalDate.now();
        String storedPath = "%d/%02d/%s.%s".formatted(today.getYear(), today.getMonthValue(), UUID.randomUUID(), extension);
        Path target = resolve(storedPath);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not store the uploaded file", e);
        }

        Attachment attachment = new Attachment();
        attachment.setApplicationId(application.getId());
        attachment.setOriginalName(originalName);
        attachment.setStoredPath(storedPath);
        attachment.setFileSize(file.getSize());
        attachment.setContentType(type.contentType());
        attachmentMapper.insert(attachment);
        Attachment saved = attachmentMapper.selectById(attachment.getId());
        return new ApplicationDetail.AttachmentView(saved.getId(), saved.getOriginalName(), saved.getFileSize(),
                saved.getContentType(), saved.getCreatedAt());
    }

    /**
     * Returns an attachment and its file path if the user may see the application.
     *
     * @throws BusinessException 404 if the attachment or its file is missing, 403 if not allowed
     */
    public StoredFile load(LoginUser user, Long attachmentId) {
        Attachment attachment = getOrThrow(attachmentId);
        BonusApplication application = applicationService.getOrThrow(attachment.getApplicationId());
        applicationService.checkCanView(user, application, userMapper.selectById(application.getStudentId()));
        Path path = resolve(attachment.getStoredPath());
        if (!Files.isRegularFile(path)) {
            throw BusinessException.notFound("The file is missing on the server");
        }
        return new StoredFile(attachment, path);
    }

    /**
     * Removes a file from the owner's draft or returned application.
     *
     * @throws BusinessException 409 if the application can no longer be changed
     */
    public void delete(LoginUser user, Long attachmentId) {
        Attachment attachment = getOrThrow(attachmentId);
        applicationService.getOwnEditable(user, attachment.getApplicationId());
        attachmentMapper.deleteById(attachmentId);
        deleteFiles(List.of(attachment));
    }

    /** Deletes the files of attachments whose rows are already gone. Missing files are ignored. */
    public void deleteFiles(List<Attachment> attachments) {
        for (Attachment attachment : attachments) {
            try {
                Files.deleteIfExists(resolve(attachment.getStoredPath()));
            } catch (IOException e) {
                log.warn("Could not delete {}", attachment.getStoredPath(), e);
            }
        }
    }

    private Attachment getOrThrow(Long id) {
        Attachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) {
            throw BusinessException.notFound("File not found");
        }
        return attachment;
    }

    /** Resolves a stored path inside the upload folder and refuses anything outside it. */
    private Path resolve(String storedPath) {
        Path path = uploadDir.resolve(storedPath).normalize();
        if (!path.startsWith(uploadDir)) {
            throw BusinessException.badRequest("Invalid file path");
        }
        return path;
    }

    private static boolean startsWith(MultipartFile file, byte[] signature) {
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(signature.length);
            return Arrays.equals(head, signature);
        } catch (IOException e) {
            return false;
        }
    }

    /** Keeps only the file name part (browsers on Windows may send a full path) and limits its length. */
    private static String cleanName(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).trim();
        return base.length() > 200 ? base.substring(base.length() - 200) : base;
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private record FileType(String contentType, byte[] signature) {
    }

    /** An attachment row together with the file on disk. */
    public record StoredFile(Attachment attachment, Path path) {
    }
}
