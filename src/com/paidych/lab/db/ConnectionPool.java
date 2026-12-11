package com.paidych.lab.db;

import com.paidych.lab.exception.ConnectionPoolException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;


public final class ConnectionPool implements ConnectionProvider {

  public static final int DEFAULT_SIZE = 4;
  public static final long DEFAULT_TIMEOUT_MILLIS = 5000;

  private static ConnectionPool instance;

  private final List<Connection> allConnections = new ArrayList<>();
  private final Deque<Connection> idleConnections = new ArrayDeque<>();
  private final long timeoutMillis;
  private boolean closed;

  public static synchronized ConnectionPool getInstance() {
    if (instance == null) {
      instance =
          new ConnectionPool(new H2ConnectionProvider(), DEFAULT_SIZE, DEFAULT_TIMEOUT_MILLIS);
    }
    return instance;
  }


  public ConnectionPool(ConnectionProvider source, int size, long timeoutMillis) {
    if (size <= 0) {
      throw new ConnectionPoolException("Pool size must be positive");
    }
    this.timeoutMillis = timeoutMillis;
    try {
      for (int i = 0; i < size; i++) {
        Connection connection = source.getConnection();
        allConnections.add(connection);
        idleConnections.push(connection);
      }
    } catch (SQLException e) {
      closeAllConnections();
      throw new ConnectionPoolException("Failed to create connections for the pool", e);
    }
  }

  @Override
  public Connection getConnection() {
    Connection real = takeIdleConnection();
    return (Connection) Proxy.newProxyInstance(
        ConnectionPool.class.getClassLoader(),
        new Class<?>[] {Connection.class},
        new PooledConnectionHandler(real));
  }

  public synchronized int getAvailableCount() {
    return idleConnections.size();
  }

  public synchronized int getSize() {
    return allConnections.size();
  }

  public void shutdown() {
    closeAndMarkClosed();
    clearInstance(this);
  }

  private synchronized void closeAndMarkClosed() {
    closed = true;
    closeAllConnections();
    idleConnections.clear();
    notifyAll();
  }

  private static synchronized void clearInstance(ConnectionPool pool) {
    if (instance == pool) {
      instance = null;
    }
  }

  private void closeAllConnections() {
    for (Connection connection : allConnections) {
      try {
        connection.close();
      } catch (SQLException e) {
      }
    }
    allConnections.clear();
  }

  private synchronized Connection takeIdleConnection() {
    long deadline = System.currentTimeMillis() + timeoutMillis;
    while (idleConnections.isEmpty() && !closed) {
      long remaining = deadline - System.currentTimeMillis();
      if (remaining <= 0) {
        throw new ConnectionPoolException("Timed out waiting for a free connection");
      }
      try {
        wait(remaining);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new ConnectionPoolException("Interrupted while waiting for a connection", e);
      }
    }
    if (closed) {
      throw new ConnectionPoolException("Connection pool is closed");
    }
    return idleConnections.pop();
  }

  private synchronized void release(Connection connection) {
    if (closed) {
      return;
    }
    resetState(connection);
    idleConnections.push(connection);
    notifyAll();
  }

  private void resetState(Connection connection) {
    try {
      if (!connection.getAutoCommit()) {
        connection.rollback();
        connection.setAutoCommit(true);
      }
    } catch (SQLException e) {
    }
  }

  private final class PooledConnectionHandler implements InvocationHandler {

    private final Connection real;
    private boolean returned;

    private PooledConnectionHandler(Connection real) {
      this.real = real;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
      String name = method.getName();
      if (method.getDeclaringClass() == Object.class) {
        return invokeObjectMethod(proxy, name, args);
      }
      if ("close".equals(name)) {
        if (markReturned()) {
          release(real);
        }
        return null;
      }
      if ("isClosed".equals(name)) {
        return isReturned() || real.isClosed();
      }
      if (isReturned()) {
        throw new SQLException("Connection was already returned to the pool");
      }
      try {
        return method.invoke(real, args);
      } catch (InvocationTargetException e) {
        throw e.getCause();
      }
    }

    private Object invokeObjectMethod(Object proxy, String name, Object[] args) {
      switch (name) {
        case "equals":
          return proxy == args[0];
        case "hashCode":
          return System.identityHashCode(proxy);
        default:
          return "PooledConnection[" + real + "]";
      }
    }

    private synchronized boolean markReturned() {
      if (returned) {
        return false;
      }
      returned = true;
      return true;
    }

    private synchronized boolean isReturned() {
      return returned;
    }
  }
}
