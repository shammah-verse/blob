package com.blobai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Entry point for the Blob AI backend.
 *
 * <p>Blob AI is an Organizational Intelligence Platform: successful AI-assisted
 * work is captured as reusable {@code Capability} intelligence so future
 * executions become cheaper and faster.
 */
@SpringBootApplication
@EnableJpaAuditing
public class BlobAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlobAiApplication.class, args);
    }
}
