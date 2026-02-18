package ru.itmo.db;

import ru.itmo.model.City;
import ru.itmo.util.JPAUtil;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;


@ApplicationScoped
public class CityRepository {

    public List<City> findAll() {
        EntityManager em = JPAUtil.em();
        try {
            return em.createQuery("select c from City c order by c.id asc", City.class).getResultList();
        } finally {
            em.close();
        }
    }

    public City findById(Long id) {
        EntityManager em = JPAUtil.em();
        try {
            return em.find(City.class, id);
        } finally {
            em.close();
        }
    }

    public City save(City city) {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            City merged = em.merge(city);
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
            City managed = em.find(City.class, id);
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

    public City findAnyWithMinId() {
        EntityManager em = JPAUtil.em();
        try {
            TypedQuery<City> q = em.createQuery("select c from City c order by c.id asc", City.class);
            q.setMaxResults(1);
            List<City> res = q.getResultList();
            return res.isEmpty() ? null : res.get(0);
        } finally {
            em.close();
        }
    }

    public City findAnyWithMaxCapital() {
        EntityManager em = JPAUtil.em();
        try {
            TypedQuery<City> q = em.createQuery(
                    "select c from City c order by case when c.capital = true then 2 when c.capital = false then 1 else 0 end desc",
                    City.class);
            q.setMaxResults(1);
            List<City> res = q.getResultList();
            return res.isEmpty() ? null : res.get(0);
        } finally {
            em.close();
        }
    }

    public long countByGovernorName(String governorName) {
        EntityManager em = JPAUtil.em();
        try {
            Long count = em.createQuery(
                            "select count(c) from City c where c.governor is not null and lower(c.governor.name) = :n",
                            Long.class)
                    .setParameter("n", governorName.toLowerCase())
                    .getSingleResult();
            return count == null ? 0L : count;
        } finally {
            em.close();
        }
    }

    public List<City> findThreeWithMinPopulation() {
        EntityManager em = JPAUtil.em();
        try {
            return em.createQuery("select c from City c order by c.population asc", City.class)
                    .setMaxResults(3)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public boolean existsByName(String name) {
        EntityManager em = JPAUtil.em();
        try {
            Long count = em.createQuery(
                            "select count(c) from City c where lower(c.name) = :name",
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
                            "select count(c) from City c where lower(c.name) = :name and c.id <> :excludeId",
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
