package com.aigc.tools.file;

import java.util.Map;
import java.util.Set;

/**
 * 文件类型检测工具类
 * <p>
 * 通过文件魔数（Magic Number）检测真实文件类型，防止文件类型伪造。
 */
public final class FileTypeUtils {

    // 支持的图像类型
    public static final Set<String> SUPPORTED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp", "image/bmp"
    );

    // 支持的音频类型
    public static final Set<String> SUPPORTED_AUDIO_TYPES = Set.of(
            "audio/mpeg", "audio/wav", "audio/ogg", "audio/aac", "audio/flac"
    );

    // 支持的视频类型
    public static final Set<String> SUPPORTED_VIDEO_TYPES = Set.of(
            "video/mp4", "video/mpeg", "video/quicktime", "video/x-msvideo", "video/webm"
    );

    // 文件扩展名 -> MIME Type 映射
    private static final Map<String, String> EXT_TO_MIME = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"),
            Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"),
            Map.entry("mp3", "audio/mpeg"),
            Map.entry("wav", "audio/wav"),
            Map.entry("ogg", "audio/ogg"),
            Map.entry("aac", "audio/aac"),
            Map.entry("mp4", "video/mp4"),
            Map.entry("mov", "video/quicktime"),
            Map.entry("avi", "video/x-msvideo"),
            Map.entry("webm", "video/webm")
    );

    // 文件魔数 -> MIME Type 映射
    private static final Map<String, String> MAGIC_TO_MIME = Map.of(
            "FFD8FF", "image/jpeg",
            "89504E47", "image/png",
            "47494638", "image/gif",
            "52494646", "image/webp",  // RIFF....WEBP
            "494433", "audio/mpeg",    // ID3 (MP3)
            "FFFB", "audio/mpeg",
            "52494646", "audio/wav",   // RIFF....WAVE
            "00000018", "video/mp4",
            "00000020", "video/mp4"
    );

    private FileTypeUtils() {}

    /**
     * 根据文件扩展名获取 MIME Type
     */
    public static String getMimeTypeByExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "application/octet-stream";
        }
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        return EXT_TO_MIME.getOrDefault(ext, "application/octet-stream");
    }

    /**
     * 根据文件头字节检测 MIME Type（更安全）
     */
    public static String getMimeTypeByMagic(byte[] fileHeader) {
        if (fileHeader == null || fileHeader.length < 4) {
            return "application/octet-stream";
        }
        String hex = bytesToHex(fileHeader, Math.min(fileHeader.length, 8)).toUpperCase();
        for (Map.Entry<String, String> entry : MAGIC_TO_MIME.entrySet()) {
            if (hex.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "application/octet-stream";
    }

    /**
     * 判断是否为支持的图像类型
     */
    public static boolean isImage(String mimeType) {
        return SUPPORTED_IMAGE_TYPES.contains(mimeType);
    }

    /**
     * 判断是否为支持的音频类型
     */
    public static boolean isAudio(String mimeType) {
        return SUPPORTED_AUDIO_TYPES.contains(mimeType);
    }

    /**
     * 判断是否为支持的视频类型
     */
    public static boolean isVideo(String mimeType) {
        return SUPPORTED_VIDEO_TYPES.contains(mimeType);
    }

    /**
     * 格式化文件大小（B/KB/MB/GB）
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    /**
     * 从文件名中提取扩展名
     */
    public static String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    private static String bytesToHex(byte[] bytes, int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length && i < bytes.length; i++) {
            sb.append(String.format("%02X", bytes[i]));
        }
        return sb.toString();
    }
}
