package com.sockbrand.common.storage;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.common.api.BizException;
import com.sockbrand.common.api.ErrorCode;
import com.sockbrand.common.context.TenantContext;
import com.sockbrand.common.crypto.AesUtil;
import com.sockbrand.common.util.MaskUtil;
import com.sockbrand.modules.platform.service.QuotaService;
import com.sockbrand.modules.system.entity.SysStorageConfig;
import com.sockbrand.modules.system.entity.SysStorageFile;
import com.sockbrand.modules.system.mapper.SysStorageConfigMapper;
import com.sockbrand.modules.system.mapper.SysStorageFileMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageManager {

    private final SysStorageConfigMapper configMapper;
    private final SysStorageFileMapper fileMapper;
    private final QuotaService quotaService;
    private final ObjectMapper objectMapper;

    @Value("${app.storage.local-dir:./data/storage}")
    private String localDir;

    @Value("${app.storage.public-base:/uploads}")
    private String localPublicBase;

    private static final Set<String> ALLOWED_EXT = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "svg", "pdf", "doc", "docx", "xls", "xlsx",
            "ppt", "pptx", "mp4", "mov", "mp3", "wav", "txt", "csv");

    private static final Set<String> DRIVERS = Set.of("local", "s3", "oss", "cos", "minio");

    public SysStorageConfig currentConfig() {
        SysStorageConfig config = configMapper.selectOne(new LambdaQueryWrapper<SysStorageConfig>().last("limit 1"));
        if (config == null) {
            config = new SysStorageConfig();
            config.setDriver("local");
            config.setConfigJson("{}");
            config.setStatus("active");
        }
        return config;
    }

    public Map<String, Object> maskedConfig() {
        SysStorageConfig config = currentConfig();
        Map<String, Object> cfg = parse(config.getConfigJson());
        cfg.put("accessKey", MaskUtil.secret(String.valueOf(cfg.getOrDefault("accessKey", ""))));
        cfg.put("secretKey", cfg.containsKey("secretKey") ? "********" : "");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("driver", config.getDriver());
        m.put("config", cfg);
        m.put("status", config.getStatus());
        m.put("lastTestAt", config.getLastTestAt());
        return m;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> test(String driver, Map<String, Object> cfg) {
        if (!DRIVERS.contains(driver)) {
            throw new BizException(ErrorCode.STORAGE_DRIVER_ERROR, "不支持的存储驱动");
        }
        if ("local".equals(driver)) {
            try {
                Path dir = Paths.get(localDir).toAbsolutePath().normalize();
                Files.createDirectories(dir);
                Path probe = dir.resolve(".probe-" + UUID.randomUUID());
                Files.writeString(probe, "ok");
                Files.delete(probe);
            } catch (IOException e) {
                throw new BizException(ErrorCode.STORAGE_DRIVER_ERROR, "本地目录不可写：" + localDir);
            }
            return Map.of("ok", true, "message", "本地存储可用", "driver", "local");
        }
        try (S3Client client = buildClient(cfg)) {
            client.headBucket(HeadBucketRequest.builder().bucket(str(cfg.get("bucket"))).build());
            return Map.of("ok", true, "message", "连接成功", "driver", driver);
        } catch (Exception e) {
            log.warn("存储连接测试失败: {}", e.getMessage());
            throw new BizException(ErrorCode.STORAGE_DRIVER_ERROR, "连接失败：" + rootMessage(e));
        }
    }

    public void saveConfig(String driver, Map<String, Object> cfg) {
        if (!DRIVERS.contains(driver)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不支持的存储驱动");
        }
        SysStorageConfig existing = currentConfig();
        Map<String, Object> old = parse(existing.getConfigJson());
        Map<String, Object> merged = new LinkedHashMap<>(cfg);
        if (isBlank(merged.get("accessKey"))) {
            merged.put("accessKey", old.get("accessKey"));
        }
        if (isBlank(merged.get("secretKey"))) {
            merged.put("secretKey", old.get("secretKey"));
        }
        test(driver, merged);
        try {
            existing.setDriver(driver);
            existing.setConfigJson(objectMapper.writeValueAsString(merged));
            existing.setStatus("active");
            existing.setLastTestAt(LocalDateTime.now());
            if (existing.getId() == null) {
                configMapper.insert(existing);
            } else {
                configMapper.updateById(existing);
            }
        } catch (Exception e) {
            throw new BizException(ErrorCode.STORAGE_DRIVER_ERROR, "保存配置失败");
        }
    }

    public Map<String, Object> upload(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择文件");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(ErrorCode.STORAGE_TYPE_NOT_ALLOWED, "不支持的文件类型：" + ext);
        }
        quotaService.assertStorageQuota(file.getSize());
        SysStorageConfig config = currentConfig();
        Long tenantId = TenantContext.requireTenantId();
        String safeBiz = bizType == null ? "common" : bizType.replaceAll("[^a-zA-Z0-9_-]", "");
        if (safeBiz.isBlank()) {
            safeBiz = "common";
        }
        String key = "tenants/" + tenantId + "/" + safeBiz + "/"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM")) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String url;
        try {
            byte[] bytes = file.getBytes();
            url = "local".equals(config.getDriver())
                    ? uploadLocal(key, bytes)
                    : uploadS3(config, key, bytes, file.getContentType());
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("上传失败", e);
            throw new BizException(ErrorCode.STORAGE_UPLOAD_ERROR, "上传失败：" + rootMessage(e));
        }
        SysStorageFile record = new SysStorageFile();
        record.setDriver(config.getDriver());
        record.setPath(key);
        record.setUrl(url);
        record.setSizeBytes(file.getSize());
        record.setContentType(file.getContentType());
        record.setBizType(bizType);
        fileMapper.insert(record);
        quotaService.recalc();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("url", url);
        result.put("path", key);
        result.put("size", file.getSize());
        result.put("name", original);
        return result;
    }

    public void delete(String key) {
        if (key == null || key.contains("..") || !key.startsWith("tenants/")) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的文件路径");
        }
        SysStorageConfig config = currentConfig();
        try {
            if ("local".equals(config.getDriver())) {
                Files.deleteIfExists(Paths.get(localDir).resolve(key));
            } else {
                Map<String, Object> cfg = parse(config.getConfigJson());
                try (S3Client client = buildClient(cfg)) {
                    client.deleteObject(DeleteObjectRequest.builder()
                            .bucket(str(cfg.get("bucket"))).key(key).build());
                }
            }
            fileMapper.delete(new LambdaQueryWrapper<SysStorageFile>().eq(SysStorageFile::getPath, key));
        } catch (Exception e) {
            throw new BizException(ErrorCode.STORAGE_UPLOAD_ERROR, "删除失败");
        }
    }

    public List<SysStorageFile> files(int limit) {
        return fileMapper.selectList(new LambdaQueryWrapper<SysStorageFile>()
                .orderByDesc(SysStorageFile::getId).last("limit " + Math.min(Math.max(limit, 1), 200)));
    }

    private String uploadLocal(String key, byte[] bytes) throws IOException {
        Path target = Paths.get(localDir).toAbsolutePath().normalize().resolve(key).normalize();
        Files.createDirectories(target.getParent());
        Files.write(target, bytes);
        return localPublicBase + "/" + key;
    }

    private String uploadS3(SysStorageConfig config, String key, byte[] bytes, String contentType) {
        Map<String, Object> cfg = parse(config.getConfigJson());
        try (S3Client client = buildClient(cfg)) {
            String bucket = str(cfg.get("bucket"));
            try {
                client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            } catch (Exception e) {
                client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            }
            client.putObject(PutObjectRequest.builder()
                    .bucket(bucket).key(key).contentType(contentType == null ? "application/octet-stream" : contentType).build(),
                    RequestBody.fromBytes(bytes));
            String base = str(cfg.get("publicBase"));
            if (base == null || base.isBlank()) {
                base = str(cfg.get("endpoint")) + "/" + bucket;
            }
            return trimEnd(base) + "/" + key;
        } catch (Exception e) {
            throw new BizException(ErrorCode.STORAGE_UPLOAD_ERROR, "上传到对象存储失败：" + rootMessage(e));
        }
    }

    private S3Client buildClient(Map<String, Object> cfg) {
        String endpoint = str(cfg.get("endpoint"));
        String region = str(cfg.get("region"));
        String ak = str(cfg.get("accessKey"));
        String sk = str(cfg.get("secretKey"));
        if (isBlank(endpoint) || isBlank(ak) || isBlank(sk)) {
            throw new BizException(ErrorCode.STORAGE_DRIVER_ERROR, "Endpoint / AccessKey / SecretKey 不能为空");
        }
        var builder = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region == null || region.isBlank() ? "us-east-1" : region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(ak, sk)))
                .forcePathStyle(true);
        return builder.build();
    }

    private Map<String, Object> parse(String json) {
        try {
            if (json == null || json.isBlank()) {
                return new LinkedHashMap<>();
            }
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private boolean isBlank(Object v) {
        return v == null || String.valueOf(v).isBlank();
    }

    private String trimEnd(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private String rootMessage(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        String msg = t.getMessage();
        return msg == null ? t.getClass().getSimpleName() : msg.length() > 160 ? msg.substring(0, 160) : msg;
    }
}
