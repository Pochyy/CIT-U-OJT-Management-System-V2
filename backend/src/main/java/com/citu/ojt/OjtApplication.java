package com.citu.ojt;

import com.citu.ojt.common.config.AppProperties;
import com.citu.ojt.common.config.AttendanceProperties;
import com.citu.ojt.common.config.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({AppProperties.class, StorageProperties.class, AttendanceProperties.class})
@org.springframework.scheduling.annotation.EnableScheduling
public class OjtApplication {

    public static void main(String[] args) {
        SpringApplication.run(OjtApplication.class, args);
    }
}
