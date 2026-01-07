package com.ling.solow.manager.file;

import android.os.Build;

import com.ling.solow.baselib.utils.FileUtil;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class AgingFileManager implements IFileManager {
    private final File rootDir;
    private final long maxTotalSize; // 字节单位
    private final long maxFileAge; // 毫秒单位

    private final ConcurrentHashMap<String, BufferedWriter> fileWriterMap;
    private String lastWrittenFileName = null;

    /**
     *
     * @param rootPath
     * @param maxTotalSizeMB
     * @param maxFileAgeDays
     * @throws IOException
     * @throws SecurityException
     */
    public AgingFileManager(String rootPath, long maxTotalSizeMB, int maxFileAgeDays) throws IOException {
        this.rootDir = FileUtil.createFileDir(rootPath);
        this.maxTotalSize = maxTotalSizeMB * 1024 * 1024;
        this.maxFileAge = maxFileAgeDays * 24 * 60 * 60 * 1000L;

        this.fileWriterMap = new ConcurrentHashMap<>();
    }

    public String readFile(String fileName) throws IOException {
        return readFile(new File(rootDir, fileName));
    }

    @Override
    public String readFile(File file) throws IOException {
        if (null == file) {
            throw new IOException("File is null");
        }
        if (!file.exists()) {
            throw new IOException("File not found: " + file.getName());
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } else {
            return new String(FileUtil.readAllBytesLegacy(file));
        }
    }

    public void writeFile(String fileName, String content) throws IOException {
        writeFile(new File(rootDir, fileName), content);
    }

    @Override
    public void writeFile(File file, String content) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Files.write(file.toPath(), content.getBytes(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } else {
            FileUtil.writeFileLegacy(file, content);
        }
        applyAgingPolicy();
    }

    public void appendFile(String fileName, String content) throws IOException {
        if (null == lastWrittenFileName) {
            lastWrittenFileName = fileName;
        } else {
            fileWriterMap.computeIfPresent(lastWrittenFileName, (key, value) -> {
                try {
                    value.flush();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                } finally {
                    try {
                        value.close();
                    } catch (IOException e) {
                    }
                }
                return null;
            });
            lastWrittenFileName = fileName;
        }

        fileWriterMap.compute(fileName, (key, value) -> {
            if (null == value) {
                try {
                    FileWriter writer = new FileWriter(new File(rootDir, fileName), true);
                    value = new BufferedWriter(writer);
                } catch (IOException e) {
                    return null;
                }
            }
            try {
                value.append(content);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

            return value;
        });
        applyAgingPolicy();
    }

    @Override
    public void appendFile(FileWriter fw, String content) throws IOException {
        fw.append(content);
        applyAgingPolicy();
    }

    public void processAging() {
        applyAgingPolicy();
    }

    private void applyAgingPolicy() {
        if (maxTotalSize <= 0 && maxFileAge <= 0) {
            return;
        }

        // 获取目录下所有文件
        File[] files = rootDir.listFiles();
        if (files == null) return;

        List<File> fileList = Arrays.stream(files)
                .sorted(Comparator.comparingLong(File::lastModified))
                .collect(Collectors.toList());

        long totalSize = 0;
        long currentTime = System.currentTimeMillis();
        boolean needCleanup = false;

        // 计算总大小和检查过期文件
        for (File file : fileList) {
            totalSize += file.length();
            if (currentTime - file.lastModified() > maxFileAge) {
                needCleanup = true;
            }
        }

        // 如果总大小超过限制或有过期文件，执行清理
        if (totalSize > maxTotalSize || needCleanup) {
            for (File file : fileList) {
                // 删除条件：文件过期或总大小仍超限
                if ((currentTime - file.lastModified() > maxFileAge) || (totalSize > maxTotalSize)) {
                    long fileSize = file.length();
                    if (file.delete()) {
                        totalSize -= fileSize;
                    }
                } else {
                    // 文件是按修改时间排序的，一旦遇到不需要删除的就可以停止
                    break;
                }
            }
        }
    }

    public double getCurrentDirSizeMB() {
        return FileUtil.getDirSizeMB(rootDir);
    }

    /**
     * 清理所有过期文件
     * throws SecurityException
     */
    public void cleanExpiredFiles() {
        long currentTime = System.currentTimeMillis();
        File[] files = rootDir.listFiles();
        if (null == files) return;

        for (File file : files) {
            if (currentTime - file.lastModified() > maxFileAge) {
                file.delete();
            }
        }
    }
}
