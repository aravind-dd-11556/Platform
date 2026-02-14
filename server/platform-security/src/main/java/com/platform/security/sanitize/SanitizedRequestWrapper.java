package com.platform.security.sanitize;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public class SanitizedRequestWrapper extends HttpServletRequestWrapper {

    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]*>");

    private final byte[] cachedBody;

    public SanitizedRequestWrapper(HttpServletRequest request) throws IOException {
        super(request);
        InputStream is = request.getInputStream();
        this.cachedBody = is.readAllBytes();
    }

    @Override
    public String getParameter(String name) {
        String value = super.getParameter(name);
        return value != null ? sanitize(value) : null;
    }

    @Override
    public String[] getParameterValues(String name) {
        String[] values = super.getParameterValues(name);
        if (values == null) return null;
        String[] sanitized = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            sanitized[i] = sanitize(values[i]);
        }
        return sanitized;
    }

    @Override
    public ServletInputStream getInputStream() {
        byte[] sanitizedBody = sanitizeBody(cachedBody);
        ByteArrayInputStream bais = new ByteArrayInputStream(sanitizedBody);
        return new ServletInputStream() {
            @Override
            public boolean isFinished() { return bais.available() == 0; }

            @Override
            public boolean isReady() { return true; }

            @Override
            public void setReadListener(ReadListener listener) {
                // no-op for sync processing
            }

            @Override
            public int read() { return bais.read(); }
        };
    }

    @Override
    public BufferedReader getReader() {
        return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
    }

    private byte[] sanitizeBody(byte[] body) {
        if (body == null || body.length == 0) return body;
        String content = new String(body, StandardCharsets.UTF_8);
        String sanitized = sanitize(content);
        return sanitized.getBytes(StandardCharsets.UTF_8);
    }

    static String sanitize(String value) {
        if (value == null) return null;
        return HTML_TAG_PATTERN.matcher(value).replaceAll("");
    }
}
