package com.blobai.infrastructure.cache;

import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;

/**
 * Redis-backed Spring Cache configuration.
 *
 * <p>Two named caches with distinct TTLs:
 * <ul>
 *   <li>{@code agents} — global, rarely mutated; 10-minute TTL.</li>
 *   <li>{@code capabilities} — per-org, mutated on create/evolve; 5-minute TTL.</li>
 * </ul>
 * JSON serialization is used so cached values survive a rolling restart without
 * requiring Java serialization compatibility.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String AGENTS = "agents";
    public static final String CAPABILITIES = "capabilities";

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer() {
        return builder -> builder
                .withCacheConfiguration(AGENTS, ttl(Duration.ofMinutes(10)))
                .withCacheConfiguration(CAPABILITIES, ttl(Duration.ofMinutes(5)));
    }

    private RedisCacheConfiguration ttl(Duration duration) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(duration)
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()));
    }
}
