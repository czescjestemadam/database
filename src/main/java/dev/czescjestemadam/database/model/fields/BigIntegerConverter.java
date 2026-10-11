package dev.czescjestemadam.database.model.fields;

import java.math.BigInteger;

public class BigIntegerConverter implements FieldDataConverter {
	@Override
	public Object fromDatabase(Object data) {
		if (data == null) {
			return null;
		}

		if (data instanceof BigInteger) {
			return data;
		}

		if (data instanceof Number number) {
			return BigInteger.valueOf(number.longValue());
		}

		throw new IllegalArgumentException("Cannot convert " + data.getClass() + " to BigInteger");
	}
}
