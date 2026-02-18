package ru.itmo.db;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import ru.itmo.model.Human;
import ru.itmo.util.JPAUtil;

import java.util.List;

@ApplicationScoped
public class HumanRepository {

    public List<Human> findAll() {
        EntityManager em = JPAUtil.em();
        try {
            return em.createQuery("select h from Human h order by h.name", Human.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public Human findById(Long id) {
        EntityManager em = JPAUtil.em();
        try {
            return em.find(Human.class, id);
        } finally {
            em.close();
        }
    }

    public Human save(Human human) {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            Human merged = em.merge(human);
            em.getTransaction().commit();
            return merged;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void delete(Long id) {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            Human managed = em.find(Human.class, id);
            if (managed != null) {
                em.remove(managed);
            }
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public Human findByName(String name) {
        EntityManager em = JPAUtil.em();
        try {
            var query = em.createQuery("select h from Human h where lower(h.name) = :name", Human.class);
            query.setParameter("name", name.toLowerCase());
            var results = query.getResultList();
            return results.isEmpty() ? null : results.get(0);
        } finally {
            em.close();
        }
    }

    public boolean existsByName(String name) {
        EntityManager em = JPAUtil.em();
        try {
            Long count = em.createQuery(
                            "select count(h) from Human h where lower(h.name) = :name",
                            Long.class)
                    .setParameter("name", name.toLowerCase())
                    .getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    public boolean existsByNameExcluding(String name, Long excludeId) {
        EntityManager em = JPAUtil.em();
        try {
            Long count = em.createQuery(
                            "select count(h) from Human h where lower(h.name) = :name and h.id <> :excludeId",
                            Long.class)
                    .setParameter("name", name.toLowerCase())
                    .setParameter("excludeId", excludeId)
                    .getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }
}
