package dev.czescjestemadam.database.tests.migrations;

import dev.czescjestemadam.database.migration.DatabaseMigration;
import dev.czescjestemadam.database.migration.MigrationBuilder;

public class IndexMigration implements DatabaseMigration {
	@Override
	public void up(MigrationBuilder builder) {
		builder.createTable(
			"index_examples", table -> {
				table.id();
				table.bigInt("account_id");
				table.string("currency");
				table.string("note").nullable();
				table.unique("account_id", "currency");
				table.index("note").name("idx_notes");
			}
		);

		builder.table(
			"index_examples", table -> {
				table.string("temp").nullable();
				table.index("temp");
				table.index("currency");
			}
		);

		builder.table("index_examples", table -> table.dropIndex("index_examples_temp_index"));
	}

	@Override
	public void down(MigrationBuilder builder) {
		builder.dropTable("index_examples");
	}
}
