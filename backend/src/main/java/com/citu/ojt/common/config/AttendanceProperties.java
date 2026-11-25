package com.citu.ojt.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalTime;

@ConfigurationProperties(prefix = "app.attendance")
public record AttendanceProperties(
        String zone,
        LocalTime lateCutoff
) {
}
