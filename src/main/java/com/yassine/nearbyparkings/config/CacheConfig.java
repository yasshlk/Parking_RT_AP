package com.yassine.nearbyparkings.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/** Caffeine config (TTL, maximum size) sur le fichier application.yml */

@Configuration
@EnableCaching
public class CacheConfig {
}
