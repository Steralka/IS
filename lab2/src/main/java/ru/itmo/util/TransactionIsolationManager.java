package ru.itmo.util;

import jakarta.persistence.EntityManager;
import java.sql.Connection;

public class TransactionIsolationManager {

    public enum IsolationLevel {
        READ_COMMITTED(Connection.TRANSACTION_READ_COMMITTED),
        REPEATABLE_READ(Connection.TRANSACTION_REPEATABLE_READ),
        SERIALIZABLE(Connection.TRANSACTION_SERIALIZABLE);

        private final int level;

        IsolationLevel(int level) {
            this.level = level;
        }

        public int getLevel() {
            return level;
        }
    }

    /**
     * Sets the transaction isolation level for the given EntityManager.
     * This method must be called within an active transaction.
     */
    public static void setIsolationLevel(EntityManager em, IsolationLevel level) {
        try {
            // For EclipseLink JPA provider
            em.unwrap(Connection.class).setTransactionIsolation(level.getLevel());
        } catch (Exception e) {
            // Log warning if unable to set isolation level
            System.err.println("Warning: Could not set transaction isolation level: " + e.getMessage());
        }
    }

    /**
     * Executes a callback within a SERIALIZABLE transaction.
     */
    public static <T> T executeSerializable(SerializableCallback<T> callback) {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            setIsolationLevel(em, IsolationLevel.SERIALIZABLE);
            T result = callback.execute(em);
            em.getTransaction().commit();
            return result;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new RuntimeException(e);
        } finally {
            em.close();
        }
    }

    /**
     * Executes a callback within a READ_COMMITTED transaction.
     */
    public static <T> T executeReadCommitted(SerializableCallback<T> callback) {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            setIsolationLevel(em, IsolationLevel.READ_COMMITTED);
            T result = callback.execute(em);
            em.getTransaction().commit();
            return result;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new RuntimeException(e);
        } finally {
            em.close();
        }
    }

    /**
     * Functional interface for transaction callbacks.
     */
    @FunctionalInterface
    public interface SerializableCallback<T> {
        T execute(EntityManager em) throws Exception;
    }
}
