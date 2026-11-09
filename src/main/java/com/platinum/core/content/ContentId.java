package com.platinum.core.content;

import java.util.Objects;
import java.util.regex.Pattern;

/** Stable namespaced identity shared by server logic and platform asset outputs. */
public record ContentId(String namespace, String value) {

    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9._-]+");
    private static final Pattern VALUE = Pattern.compile("[a-z0-9/._-]+");

    public ContentId {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(value, "value");
        if (!NAMESPACE.matcher(namespace).matches()) {
            throw new IllegalArgumentException("Invalid content namespace: " + namespace);
        }
        if (!VALUE.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid content value: " + value);
        }
    }

    public static ContentId parse(String id) {
        Objects.requireNonNull(id, "id");
        int separator = id.indexOf(':');
        if (separator <= 0 || separator != id.lastIndexOf(':')
                || separator == id.length() - 1) {
            throw new IllegalArgumentException("Content ID must use namespace:value format");
        }
        return new ContentId(id.substring(0, separator), id.substring(separator + 1));
    }

    @Override
    public String toString() {
        return namespace + ":" + value;
    }
}
