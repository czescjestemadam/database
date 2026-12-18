package dev.czescjestemadam.database.tests;

import dev.czescjestemadam.database.dialect.SqlDialect;
import dev.czescjestemadam.database.migration.MigrationBuilder;
import dev.czescjestemadam.database.query.AbstractPreparedQuery;
import dev.czescjestemadam.database.query.Query;
import dev.czescjestemadam.database.DatabaseConnectionManager;
import dev.czescjestemadam.database.HikariConfigBuilder;
import dev.czescjestemadam.database.migration.DatabaseMigration;
import dev.czescjestemadam.database.migration.MigrationAction;
import dev.czescjestemadam.database.migration.MigrationManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

class DialectTest {
	@Test
	void sqlite() {
		assertEquals(SqlDialect.SQLITE, SqlDialect.detect("jdbc:sqlite:test.db"));
	}

	@Test
	void mysql() {
		assertEquals(SqlDialect.MYSQL, SqlDialect.detect("jdbc:mysql:localhost:3306/db"));
	}

	@Test
	void other() {
		assertThrowsExactly(
			IllegalArgumentException.class,
			() -> SqlDialect.detect("")
		);
	}

	@Test
	void unsignedMysql() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.MYSQL);
		builder.createTableIfNotExists(
			"test", tableBuilder -> {
				tableBuilder.integer("age").unsigned();
				tableBuilder.bigInt("user_id").unsigned();
				tableBuilder.tinyInt("status");
			}
		);

		final Query<?> query = builder.build().get(0);
		final String sql = ((AbstractPreparedQuery<?>)query).getSql();

		assertEquals(
			"CREATE TABLE IF NOT EXISTS test (age INTEGER UNSIGNED NOT NULL, " +
			"user_id BIGINT UNSIGNED NOT NULL, " +
			"status TINYINT NOT NULL);",
			sql
		);
	}

	@Test
	void unsizedVarcharMysql() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.MYSQL);
		builder.createTableIfNotExists(
			"test", tableBuilder -> {
				tableBuilder.string("name");
				tableBuilder.string(32, "short");
			}
		);

		final Query<?> query = builder.build().get(0);
		final String sql = ((AbstractPreparedQuery<?>)query).getSql();

		assertEquals(
			"CREATE TABLE IF NOT EXISTS test (name VARCHAR(255) NOT NULL, " +
			"short VARCHAR(32) NOT NULL);",
			sql
		);
	}

	@Test
	void unsizedVarcharSqlite() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.SQLITE);
		builder.createTableIfNotExists(
			"test", tableBuilder -> {
				tableBuilder.string("name");
				tableBuilder.string(32, "short");
			}
		);

		final Query<?> query = builder.build().get(0);
		final String sql = ((AbstractPreparedQuery<?>)query).getSql();

		assertEquals(
			"CREATE TABLE IF NOT EXISTS test (name VARCHAR NOT NULL, " +
			"short VARCHAR(32) NOT NULL);",
			sql
		);
	}

	@Test
	void unsignedSqlite() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.SQLITE);
		builder.createTableIfNotExists(
			"test", tableBuilder -> {
				tableBuilder.integer("age").unsigned();
				tableBuilder.bigInt("user_id").unsigned();
				tableBuilder.tinyInt("status");
			}
		);

		final Query<?> query = builder.build().get(0);
		final String sql = ((AbstractPreparedQuery<?>)query).getSql();

		assertEquals(
			"CREATE TABLE IF NOT EXISTS test (age INTEGER NOT NULL, " +
			"user_id BIGINT NOT NULL, " +
			"status TINYINT NOT NULL);",
			sql
		);
	}

	@Test
	void newTypesMysql() {
		assertEquals(
			"CREATE TABLE IF NOT EXISTS test (uuid BINARY(16) NOT NULL, ip VARBINARY(16) NOT NULL, " +
			"data MEDIUMBLOB NOT NULL, payload JSON NOT NULL);",
			newTypesSql(SqlDialect.MYSQL)
		);
	}

	@Test
	void newTypesSqlite() {
		assertEquals(
			"CREATE TABLE IF NOT EXISTS test (uuid BLOB(16) NOT NULL, ip BLOB(16) NOT NULL, " +
			"data BLOB NOT NULL, payload TEXT NOT NULL);",
			newTypesSql(SqlDialect.SQLITE)
		);
	}

	@Test
	void newTypesSqliteRoundTrip(@TempDir Path dir) throws SQLException {
		final DatabaseConnectionManager manager = new DatabaseConnectionManager(
			new HikariConfigBuilder()
				.sqlite(dir.resolve("types.db"))
				.build()
		);

		new MigrationManager(List.of(), manager).runMigration(
			new DatabaseMigration() {
				@Override
				public void up(MigrationBuilder builder) {
					builder.createTable(
						"binary_json", table -> {
							table.id();
							table.varBinary(16, "uuid");
							table.json("payload");
						}
					);
				}

				@Override
				public void down(MigrationBuilder builder) {
					builder.dropTable("binary_json");
				}
			}, MigrationAction.UP
		);

		final byte[] bytes = new byte[16];
		for (int i = 0; i < bytes.length; i++) {
			bytes[i] = (byte)(i * 7 + 1);
		}

		try (final Connection connection = manager.getConnection()) {
			try (final PreparedStatement insert = connection.prepareStatement("INSERT INTO binary_json (uuid, payload) VALUES (?, ?)")) {
				insert.setBytes(1, bytes);
				insert.setString(2, "123");
				insert.executeUpdate();
			}

			try (
				final PreparedStatement select = connection.prepareStatement("SELECT uuid, payload FROM binary_json");
				final ResultSet resultSet = select.executeQuery()
			) {
				assertTrue(resultSet.next());
				assertArrayEquals(bytes, resultSet.getBytes("uuid"));
				final Object payload = resultSet.getObject("payload");
				assertInstanceOf(String.class, payload);
				assertEquals("123", payload);
			}
		}
	}

	private static String newTypesSql(SqlDialect dialect) {
		final MigrationBuilder builder = new MigrationBuilder(dialect);
		builder.createTableIfNotExists(
			"test", tableBuilder -> {
				tableBuilder.binary(16, "uuid");
				tableBuilder.varBinary(16, "ip");
				tableBuilder.mediumBlob("data");
				tableBuilder.json("payload");
			}
		);

		return ((AbstractPreparedQuery<?>)builder.build().get(0)).getSql();
	}
}
