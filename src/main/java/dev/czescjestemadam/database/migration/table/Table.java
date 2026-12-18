package dev.czescjestemadam.database.migration.table;

import dev.czescjestemadam.database.migration.column.Column;
import dev.czescjestemadam.database.migration.index.Index;
import dev.czescjestemadam.database.query.TableQueryAction;

import java.util.List;

public class Table {
	private final String name;
	private final TableQueryAction action;
	private final List<Column> columns;
	private final List<Index> indexes;
	private final boolean ifNotExists;

	public Table(String name, TableQueryAction action, List<Column> columns, boolean ifNotExists) {
		this(name, action, columns, List.of(), ifNotExists);
	}

	public Table(String name, TableQueryAction action, List<Column> columns, List<Index> indexes, boolean ifNotExists) {
		this.name = name;
		this.action = action;
		this.columns = columns;
		this.indexes = indexes;
		this.ifNotExists = ifNotExists;
	}

	public String getName() {
		return name;
	}

	public TableQueryAction getAction() {
		return action;
	}

	public List<Column> getColumns() {
		return columns;
	}

	public List<Index> getIndexes() {
		return indexes;
	}

	public boolean isIfNotExists() {
		return ifNotExists;
	}

	@Override
	public String toString() {
		return "Table{" +
			"name='" + name + '\'' +
			", action=" + action +
			", columns=" + columns +
			", indexes=" + indexes +
			", ifNotExists=" + ifNotExists +
			'}';
	}
}
