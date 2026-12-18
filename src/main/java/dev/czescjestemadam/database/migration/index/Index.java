package dev.czescjestemadam.database.migration.index;

import dev.czescjestemadam.database.dialect.SqlDialect;

import java.util.List;

public class Index {
	private final String table;
	private final List<String> columns;
	private final boolean unique;
	private String name;

	public Index(String table, List<String> columns, boolean unique) {
		if (columns.isEmpty()) {
			throw new IllegalArgumentException("Index requires at least one column");
		}

		this.table = table;
		this.columns = List.copyOf(columns);
		this.unique = unique;
		this.name = table + '_' + String.join("_", columns) + (unique ? "_unique" : "_index");
	}

	public String getTable() {
		return table;
	}

	public List<String> getColumns() {
		return columns;
	}

	public boolean isUnique() {
		return unique;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String toInlineSql() {
		return (unique ? "UNIQUE INDEX " : "INDEX ") + name + " (" + String.join(", ", columns) + ')';
	}

	public String toCreateSql(SqlDialect dialect, boolean ifNotExists) {
		final StringBuilder sql = new StringBuilder("CREATE ");

		if (unique) {
			sql.append("UNIQUE ");
		}

		sql.append("INDEX ");

		if (ifNotExists && dialect == SqlDialect.SQLITE) {
			sql.append("IF NOT EXISTS ");
		}

		return sql.append(name)
			.append(" ON ")
			.append(table)
			.append(" (")
			.append(String.join(", ", columns))
			.append(");")
			.toString();
	}

	public static String toDropSql(SqlDialect dialect, String table, String name) {
		return dialect == SqlDialect.MYSQL
			? "DROP INDEX " + name + " ON " + table + ';'
			: "DROP INDEX " + name + ';';
	}

	@Override
	public String toString() {
		return "Index{" +
		       "table='" + table + '\'' +
		       ", columns=" + columns +
		       ", unique=" + unique +
		       ", name='" + name + '\'' +
		       '}';
	}
}
