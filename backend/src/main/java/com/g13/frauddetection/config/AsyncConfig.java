package com.g13.frauddetection.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enables @Async for non-blocking email sends.
 * EmailService methods won't block the login response.
 */
@Configuration
@EnableAsync
public class AsyncConfig {
}
