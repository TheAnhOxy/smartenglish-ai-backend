package com.englishsmart.content;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

@SpringBootApplication
@Slf4j
public class ContentServiceApplication {

    public static void main(String[] args) {
        loadDotEnv();
        SpringApplication.run(ContentServiceApplication.class, args);
    }

    private static void loadDotEnv() {
        String[] paths = {".env", "../.env", "../../.env", "smartenglish-ai-backend/.env"};
        for (String p : paths) {
            File envFile = new File(p);
            if (envFile.exists() && envFile.isFile()) {
                try (BufferedReader reader = new BufferedReader(new FileReader(envFile))) {
                    String line;
                    int count = 0;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        int eqIdx = line.indexOf('=');
                        if (eqIdx > 0) {
                            String key = line.substring(0, eqIdx).trim();
                            String value = line.substring(eqIdx + 1).trim();
                            if (System.getProperty(key) == null && System.getenv(key) == null) {
                                System.setProperty(key, value);
                                count++;
                            }
                        }
                    }
                    log.info("Đã nạp {} cấu hình từ tệp môi trường: {}", count, envFile.getAbsolutePath());
                    break;
                } catch (IOException ignored) {
                }
            }
        }
    }
}

