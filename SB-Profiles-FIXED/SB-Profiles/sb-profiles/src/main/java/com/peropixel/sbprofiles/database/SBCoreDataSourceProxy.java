package com.peropixel.sbprofiles.database;

import com.peropixel.sbcore.database.MySQLManager;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.ConnectionBuilder;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.ShardingKeyBuilder;
import java.util.logging.Logger;

/**
 * Thin {@link DataSource} wrapper around SB-DatabaseCore's
 * {@link MySQLManager}.
 *
 * <p>SB-Profiles borrows the existing HikariCP pool managed by SB-Core
 * rather than opening a second connection pool to the same database.
 * {@link MySQLManager#getConnection()} already returns pooled connections,
 * so every call to {@link #getConnection()} here is just a delegation.</p>
 *
 * <p>Only {@link #getConnection()} is implemented — all other
 * {@link DataSource} methods either throw
 * {@link SQLFeatureNotSupportedException} or return sensible no-op
 * values, which is fine since {@link com.peropixel.sbprofiles.database.ProfileRepository}
 * only ever calls {@code getConnection()}.</p>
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
    public Connection getConnection(String username, String password) throws SQLException {
        return mySQLManager.getConnection();
    }

    // ------------------------------------------------------------------
    // Unused DataSource boilerplate
    // ------------------------------------------------------------------

    @Override public PrintWriter getLogWriter()                    { return null; }
    @Override public void setLogWriter(PrintWriter out)            {}
    @Override public void setLoginTimeout(int seconds)            {}
    @Override public int getLoginTimeout()                        { return 0; }
    @Override public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }
    @Override public <T> T unwrap(Class<T> iface) throws SQLException {
        throw new SQLException("Not a wrapper for " + iface);
    }
    @Override public boolean isWrapperFor(Class<?> iface)         { return false; }
}
