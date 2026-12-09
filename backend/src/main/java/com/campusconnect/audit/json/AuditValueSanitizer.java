package com.campusconnect.audit.json;

import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class AuditValueSanitizer {

    private AuditValueSanitizer() {
    }

    public static Map<String, Object> sanitize(Map<String, ?> values) {
        if (values == null) {
            return null;
        }
        return sanitizeMap(values);
    }

    private static Map<String, Object> sanitizeMap(Map<?, ?> values) {
        Map<String, Object> sanitized = new LinkedHashMap<>();
        values.forEach((key, value) -> {
            if (!(key instanceof String stringKey)) {
                throw new IllegalArgumentException("Audit JSON object keys must be strings");
            }
            if (!isSensitiveKey(stringKey)) {
                sanitized.put(stringKey, sanitizeValue(value));
            }
        });
        return Collections.unmodifiableMap(sanitized);
    }

    private static Object sanitizeValue(Object value) {
        if (value == null || value instanceof String || value instanceof Boolean
                || value instanceof BigDecimal || value instanceof BigInteger
                || value instanceof Byte || value instanceof Short
                || value instanceof Integer || value instanceof Long) {
            return value;
        }
        if (value instanceof Character || value instanceof UUID || value instanceof TemporalAccessor) {
            return value.toString();
        }
        if (value instanceof Float number) {
            return finiteNumber(number.doubleValue());
        }
        if (value instanceof Double number) {
            return finiteNumber(number);
        }
        if (value instanceof Enum<?> enumValue) {
            return enumValue.name();
        }
        if (value instanceof Map<?, ?> map) {
            return sanitizeMap(map);
        }
        if (value instanceof Iterable<?> values) {
            List<Object> sanitized = new ArrayList<>();
            for (Object element : values) {
                sanitized.add(sanitizeValue(element));
            }
            return Collections.unmodifiableList(sanitized);
        }
        if (value.getClass().isArray()) {
            List<Object> sanitized = new ArrayList<>(Array.getLength(value));
            for (int index = 0; index < Array.getLength(value); index++) {
                sanitized.add(sanitizeValue(Array.get(value, index)));
            }
            return Collections.unmodifiableList(sanitized);
        }
        throw new IllegalArgumentException(
                "Unsupported audit JSON value type: " + value.getClass().getName());
    }

    private static Double finiteNumber(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Audit JSON numbers must be finite");
        }
        return value;
    }

    private static boolean isSensitiveKey(String key) {
        String normalized = key.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
        return normalized.contains("password")
                || normalized.contains("passwd")
                || normalized.contains("token")
                || normalized.contains("secret")
                || normalized.contains("credential")
                || normalized.contains("authorization")
                || normalized.contains("apikey")
                || normalized.contains("privatekey")
                || normalized.contains("signingkey")
                || normalized.contains("encryptionkey")
                || normalized.contains("salt");
    }
}
