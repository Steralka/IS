package ru.itmo.db;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import ru.itmo.model.ImportOperation;
import ru.itmo.model.User;
import ru.itmo.util.JPAUtil;

import java.util.List;

@ApplicationScoped
public class ImportOperationRepository {

    public List<ImportOperation> findAll() {
        EntityManager em = JPAUtil.em();
        try {
            return em.createQuery("select io from ImportOperation io order by io.startTime desc", 
                    ImportOperation.class).getResultList();
        } finally {
            em.close();
        }
    }

    public List<ImportOperation> findByUser(User user) {
        EntityManager em = JPAUtil.em();
        try {
            return em.createQuery("select io from ImportOperation io where io.user.id = :userId order by io.startTime desc", 
                    ImportOperation.class)
                    .setParameter("userId", user.getId())
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public ImportOperation findById(Long id) {
        EntityManager em = JPAUtil.em();
        try {
            return em.find(ImportOperation.class, id);
        } finally {
            em.close();
        }
    }

    public ImportOperation save(ImportOperation operation) {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            ImportOperation merged = em.merge(operation);
            em.getTransaction().commit();
            return merged;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public ImportOperation saveWithoutClose(ImportOperation operation, EntityManager em) {
        return em.merge(operation);
    }
}
