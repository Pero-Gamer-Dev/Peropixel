package com.peropixel.sbminions.database;

import com.peropixel.sbcore.database.MySQLManager;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.logging.Logger;

/** Thin {@link DataSource} wrapper that borrows SB-Core's MySQLManager pool. */
public class SBCoreDataSourceProxy implements DataSource {

    private final MySQLManager mySQLManager;

    public SBCoreDataSourceProxy(MySQLManager mySQLManager) {
        this.mySQLManager = mySQLManager;
    }

    @Override public Connection getConnection() throws SQLException         { return mySQLManager.getConnection(); }
    @Override public Connection getConnection(String u, String p) throws SQLException { return mySQLManager.getConnection(); }
    @Override public PrintWriter getLogWriter()                              { return null; }
    @Override public void setLogWriter(PrintWriter o)                        {}
    @Override public void setLoginTimeout(int s)                            {}
    @Override public int getLoginTimeout()                                  { return 0; }
    @Override public Logger getParentLogger() throws SQLFeatureNotSupportedException { throw new SQLFeatureNotSupportedException(); }
    @Override public <T> T unwrap(Class<T> i) throws SQLException           { throw new SQLException("Not a wrapper"); }
    @Override public boolean isWrapperFor(Class<?> i)                       { return false; }
}
