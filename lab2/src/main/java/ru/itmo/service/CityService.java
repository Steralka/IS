package ru.itmo.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import ru.itmo.db.CityRepository;
import ru.itmo.db.HumanRepository;
import ru.itmo.model.City;
import ru.itmo.model.Human;
import ru.itmo.util.JPAUtil;

import java.util.*;

@ApplicationScoped
public class CityService {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Inject
    private CityRepository repo;

    @Inject
    private HumanRepository humanRepo;

    public List<City> list() {
        return repo.findAll();
    }

    public City get(Long id) {
        City c = repo.findById(id);
        if (c == null) {
            throw new NoSuchElementException("City с id=" + id + " не найден");
        }
        return c;
    }

    public City create(City city) {
        city.setId(null);
        if (city.getPopulation() <= 0) {
            throw new IllegalArgumentException("population должно быть больше 0");
        }
        validateUniqueness(city);
        validateOrThrow(city);
        return repo.save(city);
    }

    public City update(Long id, City patch) {
        City existing = get(id);
        if (patch.getPopulation() <= 0) {
            throw new IllegalArgumentException("population должно быть больше 0");
        }
        existing.setName(patch.getName());
        existing.setCoordinates(patch.getCoordinates());
        existing.setArea(patch.getArea());
        existing.setPopulation(patch.getPopulation());
        existing.setEstablishmentDate(patch.getEstablishmentDate());
        existing.setCapital(patch.getCapital());
        existing.setMetersAboveSeaLevel(patch.getMetersAboveSeaLevel());
        existing.setClimate(patch.getClimate());
        existing.setGovernment(patch.getGovernment());
        existing.setStandardOfLiving(patch.getStandardOfLiving());
        existing.setGovernor(patch.getGovernor());

        validateUniqueness(existing);
        validateOrThrow(existing);
        return repo.save(existing);
    }

    public void delete(Long id) {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            City managed = em.find(City.class, id);
            if (managed != null) {
                Human governor = managed.getGovernor();
                em.remove(managed);
                if (governor != null) {
                    Long count = em.createQuery(
                                    "select count(c) from City c where c.governor.id = :gid and c.id <> :cid",
                                    Long.class)
                            .setParameter("gid", governor.getId())
                            .setParameter("cid", managed.getId())
                            .getSingleResult();
                    if (count != null && count == 0L) {
                        Human managedGov = em.find(Human.class, governor.getId());
                        if (managedGov != null) {
                            em.remove(managedGov);
                        }
                    }
                }
            }
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public City anyWithMinId() {
        City c = repo.findAnyWithMinId();
        if (c == null) throw new NoSuchElementException("Список городов пуст");
        return c;
    }

    public City anyWithMaxCapital() {
        City c = repo.findAnyWithMaxCapital();
        if (c == null) throw new NoSuchElementException("Список городов пуст");
        return c;
    }

    public long countByGovernorName(String governorName) {
        if (governorName == null || governorName.isBlank()) {
            throw new IllegalArgumentException("Имя губернатора не может быть пустым");
        }
        return repo.countByGovernorName(governorName);
    }

    public String relocatePopulation(Long id1, Long id2) {
        if (Objects.equals(id1, id2)) {
            throw new IllegalArgumentException("id1 и id2 должны быть разными");
        }
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();
            City c1 = em.find(City.class, id1);
            City c2 = em.find(City.class, id2);
            if (c1 == null || c2 == null) {
                throw new NoSuchElementException("Один из городов не найден");
            }
            long moved = c1.getPopulation();
            String result = String.format("Переселено %d жителей из города id=%d (%s) в город id=%d (%s)", 
                moved, c1.getId(), c1.getName(), c2.getId(), c2.getName());
            c1.setPopulation(0);
            c2.setPopulation(Math.addExact(c2.getPopulation(), moved));
            em.merge(c1);
            em.merge(c2);
            em.getTransaction().commit();
            return result;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public String relocateHalfOfCapitalToThreeMin() {
        EntityManager em = JPAUtil.em();
        try {
            em.getTransaction().begin();

            List<City> capitals = em.createQuery("select c from City c where c.capital = true order by c.id asc", City.class)
                    .setMaxResults(1)
                    .getResultList();
            if (capitals.isEmpty()) {
                throw new NoSuchElementException("В базе нет столицы (capital=true)");
            }
            City capital = capitals.get(0);

            List<City> targets = em.createQuery("select c from City c where c.id <> :capId order by c.population asc", City.class)
                    .setParameter("capId", capital.getId())
                    .setMaxResults(3)
                    .getResultList();
            if (targets.size() < 3) {
                throw new IllegalStateException("Нужно минимум 4 города (1 столица + 3 цели)");
            }

            long movedTotal = capital.getPopulation() / 2;
            long perCity = movedTotal / 3;
            long remainder = movedTotal % 3;

            StringBuilder result = new StringBuilder();
            result.append(String.format("Эвакуация из столицы id=%d (%s): переселено %d жителей (50%% населения) в 3 города:\n", 
                capital.getId(), capital.getName(), movedTotal));

            capital.setPopulation(capital.getPopulation() - movedTotal);
            em.merge(capital);

            for (int i = 0; i < targets.size(); i++) {
                long add = perCity + (i < remainder ? 1 : 0);
                City t = targets.get(i);
                result.append(String.format("  - id=%d (%s): +%d жителей\n", t.getId(), t.getName(), add));
                t.setPopulation(Math.addExact(t.getPopulation(), add));
                em.merge(t);
            }

            em.getTransaction().commit();
            return result.toString().trim();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    private void validateOrThrow(City city) {
        Set<ConstraintViolation<City>> violations = VALIDATOR.validate(city);
        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ConstraintViolation<City> v : violations) {
                sb.append(v.getPropertyPath()).append(": ").append(v.getMessage()).append("\n");
            }
            throw new IllegalArgumentException(sb.toString().trim());
        }
    }

    private void validateUniqueness(City city) {
        // Check city name uniqueness
        if (repo.existsByNameExcluding(city.getName(), city.getId())) {
            throw new IllegalArgumentException("Город с именем '" + city.getName() + "' уже существует");
        }
        
        // Check governor name uniqueness
        if (city.getGovernor() != null) {
            if (humanRepo.existsByName(city.getGovernor().getName())) {
                throw new IllegalArgumentException("Губернатор с именем '" + city.getGovernor().getName() + "' уже существует в системе");
            }
        }
    }
}
