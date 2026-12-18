package dev.czescjestemadam.database.tests;

import dev.czescjestemadam.database.DatabaseConnectionManager;
import dev.czescjestemadam.database.HikariConfigBuilder;
import dev.czescjestemadam.database.migration.MigrationAction;
import dev.czescjestemadam.database.migration.MigrationManager;
import dev.czescjestemadam.database.tests.migrations.IndexMigration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class IndexMigrationTest {
	private static final IndexMigration MIGRATION = new IndexMigration();
	private static final Path sqlitePath = Path.of("src/test/resources/test-index.db");

	private static final DatabaseConnectionManager MANAGER = new DatabaseConnectionManager(
		new HikariConfigBuilder()
			.sqlite(sqlitePath)
			.build()
	);

	private static final MigrationManager MIGRATION_MANAGER = new MigrationManager(List.of(), MANAGER);

	@BeforeAll
	static void init() {
		MIGRATION_MANAGER.runMigration(MIGRATION, MigrationAction.UP);
	}

	@AfterAll
	static void cleanup() {
		MIGRATION_MANAGER.runMigration(MIGRATION, MigrationAction.DOWN);
	}

	@Test
	void createsAndDropsIndexes() throws SQLException {
		final Map<String, Boolean> indexes = new HashMap<>();

		try (
			final Connection connection = MANAGER.getConnection();
			final Statement statement = connection.createStatement();
			final ResultSet resultSet = statement.executeQuery("PRAGMA index_list(index_examples)")
		) {
			while (resultSet.next()) {
				indexes.put(resultSet.getString("name"), resultSet.getBoolean("unique"));
			}
		}

		assertEquals(Boolean.TRUE, indexes.get("index_examples_account_id_currency_unique"));
		assertEquals(Boolean.FALSE, indexes.get("idx_notes"));
		assertEquals(Boolean.FALSE, indexes.get("index_examples_currency_index"));
		assertFalse(indexes.containsKey("index_examples_temp_index"), "dropped index should be gone");
	}

	@Test
	void uniqueIndexRejectsDuplicates() throws SQLException {
		try (
			final Connection connection = MANAGER.getConnection();
			final Statement statement = connection.createStatement()
		) {
			statement.executeUpdate("INSERT INTO index_examples (account_id, currency) VALUES (1, 'coins')");
			statement.executeUpdate("INSERT INTO index_examples (account_id, currency) VALUES (1, 'gems')");

			assertThrows(
				SQLException.class,
				() -> statement.executeUpdate("INSERT INTO index_examples (account_id, currency) VALUES (1, 'coins')")
			);
		}
	}
}
