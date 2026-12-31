package com.ledgerguard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class MigrationTest {

	@Autowired
	private JdbcClient jdbc;

	@Test
	void baselineMigrationRunsAtStartup() {
		var succeeded = jdbc.sql("SELECT success FROM flyway_schema_history WHERE version = :version")
				.param("version", "1")
				.query(Boolean.class)
				.list();

		assertThat(succeeded).containsExactly(true);
	}

}
