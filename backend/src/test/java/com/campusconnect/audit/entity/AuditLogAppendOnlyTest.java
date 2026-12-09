package com.campusconnect.audit.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;

import com.campusconnect.audit.repository.AuditLogRepository;
import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.Test;

class AuditLogAppendOnlyTest {

    @Test
    void entityAndRepositoryExposeNoOrdinaryUpdateOrDeletePath() {
        assertThat(AuditLog.class.getAnnotation(Immutable.class)).isNotNull();
        assertThat(Arrays.stream(AuditLog.class.getDeclaredMethods())
                .map(Method::getName)
                .noneMatch(name -> name.startsWith("set"))).isTrue();
        assertThat(Arrays.stream(AuditLogRepository.class.getDeclaredMethods())
                .map(Method::getName))
                .containsExactly("append");
    }
}
