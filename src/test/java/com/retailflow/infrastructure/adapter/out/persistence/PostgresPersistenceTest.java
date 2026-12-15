package com.retailflow.infrastructure.adapter.out.persistence;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class PostgresPersistenceTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndReadDataFromPostgres() {
        entityManager.createNativeQuery("""
                CREATE TEMPORARY TABLE persistence_test (
                    id SERIAL PRIMARY KEY,
                    description VARCHAR(100) NOT NULL
                )
                """).executeUpdate();

        entityManager.createNativeQuery("""
                INSERT INTO persistence_test (description)
                VALUES ('RetailFlow persistence test')
                """).executeUpdate();

        String result = (String) entityManager.createNativeQuery("""
                SELECT description
                FROM persistence_test
                WHERE id = 1
                """).getSingleResult();

        assertEquals("RetailFlow persistence test", result);
    }
}