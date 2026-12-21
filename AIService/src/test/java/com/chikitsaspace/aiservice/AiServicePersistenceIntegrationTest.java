package com.chikitsaspace.aiservice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.chikitsaspace.aiservice.entity.ReportStatus;
import com.chikitsaspace.aiservice.repository.MedicalReportRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Testcontainers(disabledWithoutDocker = true)
class AiServicePersistenceIntegrationTest {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("pgvector/pgvector:pg16");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MedicalReportRepository reports;

    @Test
    void migratesAiTablesAndEnablesPgvector() {
        assertEquals(0, reports.countByStatus(ReportStatus.PENDING_REVIEW));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from pg_extension where extname = 'vector'", Integer.class));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'ai_messages'", Integer.class));
    }
}
