package com.peropixel.sbeconomy.database;

import com.peropixel.sbcore.database.MySQLManager;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.logging.Logger;

/**
 * Thin {@link DataSource} wrapper around SB-DatabaseCore's {@link MySQLManager}.
 * Lets SB-Economy borrow the existing HikariCP pool instead of opening a
 * second pool to the same MySQL server.
 */
public class SBCoreDataSourceProxy implements DataSource {

    private final MySQLManager mySQLManager;

    public SBCoreDataSourceProxy(MySQLManager mySQLManager) {
        this.mySQLManager = mySQLManager;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return mySQLManager.getConnection();
    }

    @Override
    public Connection getConnection(String u, String p) throws SQLException {
        return mySQLManager.getConnection();
    }

    @Override public PrintWriter getLogWriter()                   { return null; }
    @Override public void setLogWriter(PrintWriter out)           {}
    @Override public void setLoginTimeout(int seconds)           {}
    @Override public int getLoginTimeout()                       { return 0; }
    @Override public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }
    @Override public <T> T unwrap(Class<T> iface) throws SQLException {
        throw new SQLException("Not a wrapper");
    }
    @Override public boolean isWrapperFor(Class<?> iface)        { return false; }
}
