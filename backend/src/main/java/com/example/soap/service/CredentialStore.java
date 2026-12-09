package com.example.soap.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Reads email:password pairs from a text file.
 * The file is re-read on every call, so edits apply without a restart.
 */
@Component
public class CredentialStore {

    private static final Logger log = LoggerFactory.getLogger(CredentialStore.class);
    private static final char BOM = '﻿';

    private final Path file;

    public CredentialStore(@Value("${credentials.file}") String credentialsFile) {
        this.file = Path.of(credentialsFile);
        // Log where the file is actually resolved, so a wrong working directory is visible at startup.
        Path absolute = file.toAbsolutePath();
        if (Files.isRegularFile(file)) {
            log.info("Credentials file: {}", absolute);
        } else {
            log.warn("Credentials file NOT FOUND at {} (working dir: {}). No user can log in until it exists.",
                    absolute, Path.of("").toAbsolutePath());
        }
    }

    /** Returns true if the email/password pair matches an entry in the file. */
    public boolean isValid(String email, String password) {
        if (isBlank(email) || isBlank(password)) {
            return false;
        }
        String wantedEmail = email.trim().toLowerCase(Locale.ROOT);
        for (String line : readLines()) {
            String[] parts = parseLine(line);
            if (parts != null && parts[0].equals(wantedEmail) && parts[1].equals(password)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Parses "email:password" on the first colon only, so passwords may contain ':'.
     * Returns {email, password} or null for comments, blank lines and malformed lines.
     */
    static String[] parseLine(String rawLine) {
        String line = rawLine;
        if (!line.isEmpty() && line.charAt(0) == BOM) {
            line = line.substring(1);
        }
        line = line.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return null;
        }
        int colon = line.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        String email = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
        String password = line.substring(colon + 1);
        if (email.isEmpty() || password.isEmpty()) {
            return null;
        }
        return new String[] {email, password};
    }

    /**
     * Decodes file bytes by BOM: UTF-16 LE/BE (what Notepad's "Unicode" option saves),
     * otherwise UTF-8 (a UTF-8 BOM, if present, is stripped later in parseLine).
     */
    static String decode(byte[] bytes) {
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE) {
            return new String(bytes, 2, bytes.length - 2, Charset.forName("UTF-16LE"));
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF) {
            return new String(bytes, 2, bytes.length - 2, Charset.forName("UTF-16BE"));
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private List<String> readLines() {
        try {
            return decode(Files.readAllBytes(file)).lines().toList();
        } catch (IOException e) {
            // Never expose the password or file content to the client; the path goes to the server log only.
            log.warn("Cannot read credentials file {}: {}", file.toAbsolutePath(), e.toString());
            return List.of();
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
