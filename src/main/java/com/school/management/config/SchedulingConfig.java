package com.school.management.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling   // turns on @Scheduled (background jobs)
public class SchedulingConfig {
}
