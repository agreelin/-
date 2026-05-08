package com.xueji.utils;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ZipUtils {

    private ZipUtils() {
    }

    public static void createZip(Map<String, byte[]> files, OutputStream out) {
        try (ZipArchiveOutputStream zos = new ZipArchiveOutputStream(out)) {
            Set<String> createdDirs = new HashSet<>();
            for (Map.Entry<String, byte[]> entry : files.entrySet()) {
                String path = normalizePath(entry.getKey());
                ensureParentDirectories(zos, path, createdDirs);
                ZipArchiveEntry zipEntry = new ZipArchiveEntry(path);
                zos.putArchiveEntry(zipEntry);
                byte[] data = entry.getValue() == null ? new byte[0] : entry.getValue();
                zos.write(data);
                zos.closeArchiveEntry();
            }
            zos.finish();
        } catch (IOException exception) {
            throw new RuntimeException("创建ZIP失败", exception);
        }
    }

    public static String extractZip(MultipartFile file, String targetDir) {
        try {
            Path baseDir = Paths.get(targetDir, "xueji-import-" + System.currentTimeMillis()).toAbsolutePath().normalize();
            Files.createDirectories(baseDir);

            try (ZipArchiveInputStream zis = new ZipArchiveInputStream(new BufferedInputStream(file.getInputStream()))) {
                ZipArchiveEntry entry;
                while ((entry = zis.getNextZipEntry()) != null) {
                    String entryName = entry.getName().replace("\\", "/");
                    while (entryName.startsWith("/")) {
                        entryName = entryName.substring(1);
                    }
                    if (Paths.get(entryName).isAbsolute()) {
                        throw new RuntimeException("非法ZIP路径");
                    }
                    if (entryName.contains("../") || entryName.contains("..\\") || entryName.equals("..")) {
                        throw new RuntimeException("非法ZIP路径");
                    }

                    Path targetPath = baseDir.resolve(entryName).toAbsolutePath().normalize();
                    if (entry.isDirectory()) {
                        Files.createDirectories(targetPath);
                        continue;
                    }
                    Files.createDirectories(targetPath.getParent());
                    Files.copy(zis, targetPath);
                }
            }
            return baseDir.toString();
        } catch (IOException exception) {
            throw new RuntimeException("解压ZIP失败", exception);
        }
    }

    public static void addDirectory(ZipArchiveOutputStream zos, String dirName) {
        try {
            String normalized = normalizePath(dirName);
            if (!normalized.endsWith("/")) {
                normalized = normalized + "/";
            }
            ZipArchiveEntry entry = new ZipArchiveEntry(normalized);
            zos.putArchiveEntry(entry);
            zos.closeArchiveEntry();
        } catch (IOException exception) {
            throw new RuntimeException("添加目录失败", exception);
        }
    }

    public static void deleteDirectory(String dirPath) {
        if (dirPath == null) {
            return;
        }
        File file = new File(dirPath);
        if (!file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isDirectory()) {
                    deleteDirectory(child.getAbsolutePath());
                } else {
                    child.delete();
                }
            }
        }
        file.delete();
    }

    private static String normalizePath(String path) {
        return path.replace("\\", "/");
    }

    private static void ensureParentDirectories(ZipArchiveOutputStream zos, String path, Set<String> createdDirs)
            throws IOException {
        int index = path.lastIndexOf('/');
        if (index <= 0) {
            return;
        }
        String[] segments = path.substring(0, index).split("/");
        StringBuilder current = new StringBuilder();
        for (String segment : segments) {
            if (segment.isBlank()) {
                continue;
            }
            current.append(segment).append('/');
            if (!createdDirs.add(current.toString())) {
                continue;
            }
            ZipArchiveEntry dirEntry = new ZipArchiveEntry(current.toString());
            zos.putArchiveEntry(dirEntry);
            zos.closeArchiveEntry();
        }
    }
}
