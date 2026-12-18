package dev.czescjestemadam.database.tests;

import dev.czescjestemadam.database.dialect.SqlDialect;
import dev.czescjestemadam.database.migration.MigrationBuilder;
import dev.czescjestemadam.database.query.AbstractPreparedQuery;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IndexSqlTest {
	@Test
	void sqliteCreatesIndexesAfterTable() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.SQLITE);
		builder.createTableIfNotExists(
			"postings", table -> {
				table.bigInt("account_id");
				table.bigInt("transaction_id");
				table.index("account_id", "transaction_id");
				table.unique("transaction_id").name("uniq_tx");
			}
		);

		assertEquals(
			List.of(
				"CREATE TABLE IF NOT EXISTS postings (account_id BIGINT NOT NULL, transaction_id BIGINT NOT NULL);",
				"CREATE INDEX IF NOT EXISTS postings_account_id_transaction_id_index ON postings (account_id, transaction_id);",
				"CREATE UNIQUE INDEX IF NOT EXISTS uniq_tx ON postings (transaction_id);"
			),
			sql(builder)
		);
	}

	@Test
	void sqliteCreateTableWithoutIfNotExists() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.SQLITE);
		builder.createTable(
			"postings", table -> {
				table.bigInt("account_id");
				table.index("account_id");
			}
		);

		assertEquals(
			List.of(
				"CREATE TABLE postings (account_id BIGINT NOT NULL);",
				"CREATE INDEX postings_account_id_index ON postings (account_id);"
			),
			sql(builder)
		);
	}

	@Test
	void mysqlInlinesIndexesInCreateTable() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.MYSQL);
		builder.createTableIfNotExists(
			"balances", table -> {
				table.bigInt("account_id");
				table.string("currency");
				table.unique("account_id", "currency");
				table.index("currency");
			}
		);

		assertEquals(
			List.of(
				"CREATE TABLE IF NOT EXISTS balances (account_id BIGINT NOT NULL, currency VARCHAR(255) NOT NULL, " +
				"UNIQUE INDEX balances_account_id_currency_unique (account_id, currency), " +
				"INDEX balances_currency_index (currency));"
			),
			sql(builder)
		);
	}

	@Test
	void alterTableAddsAndDropsIndexes() {
		final MigrationBuilder sqlite = new MigrationBuilder(SqlDialect.SQLITE);
		sqlite.table(
			"accounts", table -> {
				table.unique("type", "account_key");
				table.dropIndex("old_index");
			}
		);

		assertEquals(
			List.of(
				"CREATE UNIQUE INDEX accounts_type_account_key_unique ON accounts (type, account_key);",
				"DROP INDEX old_index;"
			),
			sql(sqlite)
		);

		final MigrationBuilder mysql = new MigrationBuilder(SqlDialect.MYSQL);
		mysql.table("accounts", table -> table.dropIndex("old_index"));

		assertEquals(List.of("DROP INDEX old_index ON accounts;"), sql(mysql));
	}

	@Test
	void indexRequiresColumns() {
		final MigrationBuilder builder = new MigrationBuilder(SqlDialect.SQLITE);

		assertThrows(
			IllegalArgumentException.class,
			() -> builder.createTable("empty", table -> table.index())
		);
	}

	private static List<String> sql(MigrationBuilder builder) {
		return builder.build()
			.stream()
			.map(query -> ((AbstractPreparedQuery<?>)query).getSql())
			.toList();
	}
}
