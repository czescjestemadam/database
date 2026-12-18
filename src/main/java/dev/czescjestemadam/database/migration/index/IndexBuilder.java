package dev.czescjestemadam.database.migration.index;

import java.util.List;

public class IndexBuilder {
	private final Index index;

	public IndexBuilder(String table, List<String> columns, boolean unique) {
		index = new Index(table, columns, unique);
	}

	public IndexBuilder name(String name) {
		index.setName(name);
		return this;
	}


	public Index build() {
		return index;
	}
}
