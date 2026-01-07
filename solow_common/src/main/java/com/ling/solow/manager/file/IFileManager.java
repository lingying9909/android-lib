package com.ling.solow.manager.file;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

interface IFileManager {
    String readFile(File file) throws IOException;
    void writeFile(File file, String content) throws IOException;
    void appendFile(FileWriter fileWriter, String content) throws IOException;

    void processAging();
}
