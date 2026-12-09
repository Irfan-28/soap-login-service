package com.example.soap.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CredentialStoreParseTest {

    @Test
    void commentsAndBlankLinesAreIgnored() {
        assertThat(CredentialStore.parseLine("# a comment")).isNull();
        assertThat(CredentialStore.parseLine("")).isNull();
        assertThat(CredentialStore.parseLine("   ")).isNull();
    }

    @Test
    void splitsOnFirstColonOnly() {
        assertThat(CredentialStore.parseLine("user@example.com:pa:ss:word"))
                .containsExactly("user@example.com", "pa:ss:word");
    }

    @Test
    void emailIsLowercased() {
        assertThat(CredentialStore.parseLine("Admin@Example.com:pw"))
                .containsExactly("admin@example.com", "pw");
    }

    @Test
    void utf8BomOnFirstLineIsStripped() {
        assertThat(CredentialStore.parseLine("﻿admin@example.com:pw"))
                .containsExactly("admin@example.com", "pw");
    }

    @Test
    void malformedLinesAreSkipped() {
        assertThat(CredentialStore.parseLine("no-colon-here")).isNull();
        assertThat(CredentialStore.parseLine(":password-only")).isNull();
        assertThat(CredentialStore.parseLine("email-only:")).isNull();
    }

    @Test
    void decodesPlainUtf8() {
        String text = CredentialStore.decode("admin@example.com:pw".getBytes(StandardCharsets.UTF_8));
        assertThat(text).isEqualTo("admin@example.com:pw");
    }

    @Test
    void decodesUtf16LeWithBomAsSavedByNotepad() {
        byte[] bytes = new byte[] {(byte) 0xFF, (byte) 0xFE};
        byte[] body = "admin@example.com:admin@123\r\njane@example.com:jane@123"
                .getBytes(java.nio.charset.Charset.forName("UTF-16LE"));
        byte[] all = new byte[bytes.length + body.length];
        System.arraycopy(bytes, 0, all, 0, bytes.length);
        System.arraycopy(body, 0, all, bytes.length, body.length);

        String text = CredentialStore.decode(all);
        assertThat(text.lines().toList())
                .containsExactly("admin@example.com:admin@123", "jane@example.com:jane@123");
    }

    @Test
    void decodesUtf16BeWithBom() {
        byte[] bytes = new byte[] {(byte) 0xFE, (byte) 0xFF};
        byte[] body = "admin@example.com:pw".getBytes(java.nio.charset.Charset.forName("UTF-16BE"));
        byte[] all = new byte[bytes.length + body.length];
        System.arraycopy(bytes, 0, all, 0, bytes.length);
        System.arraycopy(body, 0, all, bytes.length, body.length);

        assertThat(CredentialStore.decode(all)).isEqualTo("admin@example.com:pw");
    }
}
