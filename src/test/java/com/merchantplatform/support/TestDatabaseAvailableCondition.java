package com.merchantplatform.support;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.DockerClientFactory;

/**
 * Runs the PostgreSQL integration tests when {@code TEST_DB_URL} is set or Docker is available;
 * otherwise skips them with an explanation (visible in the Maven output as "skipped").
 */
public class TestDatabaseAvailableCondition implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        if (TestDatabase.externalConfigured()) {
            return ConditionEvaluationResult.enabled("Using the PostgreSQL in TEST_DB_URL");
        }
        if (dockerAvailable()) {
            return ConditionEvaluationResult.enabled("Using a PostgreSQL 18 Docker container");
        }
        return ConditionEvaluationResult.disabled(
                "Skipped: set TEST_DB_URL to a prepared test database (scripts/setup-test-db.ps1) or start Docker");
    }

    private static boolean dockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }
}
