package com.codev.commerce.config;

import org.hibernate.dialect.H2Dialect;
import org.hibernate.dialect.function.StandardSQLFunction;
import org.hibernate.type.StandardBasicTypes;

import java.sql.Types;

public class CustomH2Dialect extends H2Dialect {

    public CustomH2Dialect() {
        super();
        registerColumnType(Types.CLOB, "clob");
        registerFunction("round_currency", new StandardSQLFunction("round", StandardBasicTypes.BIG_DECIMAL));
    }
}
