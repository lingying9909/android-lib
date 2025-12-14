package com.ling.solow.manager.file;

import java.io.IOException;

public class FileManagerFactory {
    public static AgingFileManager createAgingFileManager(String rootPath, long maxTotalSizeMB, int maxFileAgeDays) throws IOException {
        return new AgingFileManager(rootPath, maxTotalSizeMB, maxFileAgeDays);
    }
}
