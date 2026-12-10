package com.picacomic.fregata.utils;

import java.nio.ByteBuffer;
import java.util.Locale;

import coil.map.Mapper;
import coil.request.Options;
import okio.ByteString;

/** Maps bounded base64 image data URIs to Coil's built-in ByteBuffer fetcher. */
public final class DataUriMapper implements Mapper<String, ByteBuffer> {
    private static final int MAX_IMAGE_BYTES = 16 * 1024 * 1024;
    private static final int MAX_BASE64_LENGTH = ((MAX_IMAGE_BYTES + 2) / 3) * 4;
    private static final int MAX_HEADER_LENGTH = 48;

    @Override
    public ByteBuffer map(String data, Options options) {
        if (!data.regionMatches(true, 0, "data:", 0, 5)) {
            return null;
        }
        // Reject before allocating a decoded copy, and never include the payload in errors.
        if (data.length() > MAX_HEADER_LENGTH + 1 + MAX_BASE64_LENGTH) {
            throw new IllegalArgumentException("Image data URI exceeds the 16 MiB limit");
        }
        int comma = data.indexOf(',');
        if (comma < 0 || comma > MAX_HEADER_LENGTH) {
            throw new IllegalArgumentException("Invalid image data URI header");
        }
        String header = data.substring(5, comma).toLowerCase(Locale.ROOT);
        if (!header.equals("image/jpeg;base64") && !header.equals("image/png;base64")
                && !header.equals("image/webp;base64") && !header.equals("image/gif;base64")
                && !header.equals("image/bmp;base64")) {
            throw new IllegalArgumentException("Unsupported image data URI format");
        }
        int length = data.length() - comma - 1;
        if (length == 0 || length > MAX_BASE64_LENGTH || length % 4 != 0) {
            throw new IllegalArgumentException("Invalid image data URI base64 length");
        }
        int padding = data.endsWith("==") ? 2 : data.endsWith("=") ? 1 : 0;
        if ((long) length / 4 * 3 - padding > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Image data URI exceeds the 16 MiB limit");
        }
        for (int i = comma + 1; i < data.length() - padding; i++) {
            char c = data.charAt(i);
            if (!(c >= 'A' && c <= 'Z') && !(c >= 'a' && c <= 'z')
                    && !(c >= '0' && c <= '9') && c != '+' && c != '/') {
                throw new IllegalArgumentException("Invalid image data URI base64 data");
            }
        }
        ByteString bytes = ByteString.decodeBase64(data.substring(comma + 1));
        if (bytes == null || bytes.size() == 0) {
            throw new IllegalArgumentException("Invalid image data URI base64 data");
        }
        return bytes.asByteBuffer();
    }
}
