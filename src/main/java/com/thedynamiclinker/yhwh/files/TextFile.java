package com.thedynamiclinker.yhwh.files;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

record TextFile(byte[] bytes, String text, Charset charset, int bomLength) {
    static final int LIMIT = 8 * 1024 * 1024;

    static TextFile decode(byte[] bytes) {
        Charset charset = StandardCharsets.UTF_8;
        int bom = 0;
        if (startsWith(bytes, 0xff, 0xfe, 0, 0)) {
            charset = Charset.forName("UTF-32LE");
            bom = 4;
        } else if (startsWith(bytes, 0, 0, 0xfe, 0xff)) {
            charset = Charset.forName("UTF-32BE");
            bom = 4;
        } else if (startsWith(bytes, 0xef, 0xbb, 0xbf)) bom = 3;
        else if (startsWith(bytes, 0xff, 0xfe)) {
            charset = StandardCharsets.UTF_16LE;
            bom = 2;
        } else if (startsWith(bytes, 0xfe, 0xff)) {
            charset = StandardCharsets.UTF_16BE;
            bom = 2;
        } else {
            int pairs = Math.min(100, bytes.length / 2);
            int evenZeros = 0, oddZeros = 0;
            for (int pair = 0; pair < pairs; pair++) {
                if (bytes[2 * pair] == 0) evenZeros++;
                if (bytes[2 * pair + 1] == 0) oddZeros++;
            }
            if (pairs >= 2 && evenZeros == 0 && oddZeros * 5 >= pairs * 4) charset = StandardCharsets.UTF_16LE;
            if (pairs >= 2 && oddZeros == 0 && evenZeros * 5 >= pairs * 4) charset = StandardCharsets.UTF_16BE;
        }
        try {
            String text = charset.newDecoder().decode(ByteBuffer.wrap(bytes, bom, bytes.length - bom)).toString();
            if (text.startsWith("%PDF-")
                || text.chars().anyMatch(c -> (c < 32 && (c < 9 || c == 11 || c > 13))
                    || (c >= 127 && c <= 159))) return null;
            return new TextFile(bytes, text, charset, bom);
        } catch (CharacterCodingException error) {
            return null;
        }
    }

    byte[] encode(String updated) throws IOException {
        ByteBuffer body = charset.newEncoder().encode(CharBuffer.wrap(updated));
        byte[] output = new byte[bomLength + body.remaining()];
        System.arraycopy(bytes, 0, output, 0, bomLength);
        body.get(output, bomLength, body.remaining());
        return output;
    }

    private static boolean startsWith(byte[] bytes, int... signature) {
        if (bytes.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if (Byte.toUnsignedInt(bytes[i]) != signature[i]) return false;
        }
        return true;
    }
}
