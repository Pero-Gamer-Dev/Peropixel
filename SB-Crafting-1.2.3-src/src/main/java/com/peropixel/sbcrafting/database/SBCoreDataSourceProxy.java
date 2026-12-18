package com.peropixel.sbcrafting.database;
import com.peropixel.sbcore.database.MySQLManager;
import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.*;
import java.util.logging.Logger;
public class SBCoreDataSourceProxy implements DataSource {
    private final MySQLManager m;
    public SBCoreDataSourceProxy(MySQLManager m){this.m=m;}
    @Override public Connection getConnection() throws SQLException{return m.getConnection();}
    @Override public Connection getConnection(String u,String p) throws SQLException{return m.getConnection();}
    @Override public PrintWriter getLogWriter(){return null;}
    @Override public void setLogWriter(PrintWriter o){}
    @Override public void setLoginTimeout(int s){}
    @Override public int getLoginTimeout(){return 0;}
    @Override public Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException{throw new java.sql.SQLFeatureNotSupportedException();}
    @Override public <T> T unwrap(Class<T> i) throws SQLException{throw new SQLException();}
    @Override public boolean isWrapperFor(Class<?> i){return false;}
}
