package com.finvasia.refer.reward.data.util;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

@Slf4j
public class FileUtils {

    private FileUtils() {
    }

    public static String readFileFromClasspath(String fileName) {
        InputStream inputStream = FileUtils.class.getResourceAsStream(fileName);
        return readFromInputStream(inputStream);
    }

    private static String readFromInputStream(InputStream inputStream) {
        StringBuilder resultStringBuilder = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = br.readLine()) != null) {
                resultStringBuilder.append(line).append("\n");
            }
        } catch (Exception e) {
            log.error("Exception Occur : {}", e.getMessage());
            resultStringBuilder.append("{}");
        }
        return resultStringBuilder.toString();
    }

}