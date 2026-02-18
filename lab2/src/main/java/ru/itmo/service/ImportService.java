package ru.itmo.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import ru.itmo.db.CityRepository;
import ru.itmo.db.HumanRepository;
import ru.itmo.db.ImportOperationRepository;
import ru.itmo.model.City;
import ru.itmo.model.Human;
import ru.itmo.model.ImportOperation;
import ru.itmo.model.User;
import ru.itmo.util.JPAUtil;

import java.io.InputStream;
import java.util.*;

@ApplicationScoped
public class ImportService {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();
    private final ObjectMapper mapper;

    @Inject
    private CityRepository cityRepo;

    @Inject
    private HumanRepository humanRepo;

    @Inject
    private ImportOperationRepository importOpRepo;

    public ImportService() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
    }

    public ImportOperation importCities(InputStream fileInputStream, User user) {
        ImportOperation operation = new ImportOperation(user);
        EntityManager em = JPAUtil.em();
        
        try {
            em.getTransaction().begin();
            operation = em.merge(operation);
            em.getTransaction().commit();
            
            em = JPAUtil.em();
            em.getTransaction().begin();
            
            List<Map<String, Object>> cityDataList = mapper.readValue(fileInputStream, 
                    new TypeReference<List<Map<String, Object>>>() {});
            
            List<City> citiesToSave = new ArrayList<>();
            Map<String, Human> governorsToSave = new HashMap<>();
            
            Set<String> cityNames = new HashSet<>();
            Set<String> governorNames = new HashSet<>();
            
            for (Map<String, Object> cityData : cityDataList) {
                City city = parseCityFromMap(cityData);
                
                String cityNameLower = city.getName().toLowerCase();
                if (cityNames.contains(cityNameLower)) {
                    throw new IllegalArgumentException("Дублирование имени города в файле импорта: '" + city.getName() + "'");
                }
                cityNames.add(cityNameLower);
                
                if (cityRepo.existsByName(city.getName())) {
                    throw new IllegalArgumentException("Город с именем '" + city.getName() + "' уже существует в БД");
                }
                
                if (city.getGovernor() != null) {
                    String govNameLower = city.getGovernor().getName().toLowerCase();
                    
                    if (governorNames.contains(govNameLower)) {
                        throw new IllegalArgumentException("Дублирование имени губернатора в файле импорта: '" + city.getGovernor().getName() + "'");
                    }
                    governorNames.add(govNameLower);
                    
                    if (humanRepo.existsByName(city.getGovernor().getName())) {
                        throw new IllegalArgumentException("Губернатор с именем '" + city.getGovernor().getName() + "' уже существует в БД");
                    }
                    
                    governorsToSave.put(govNameLower, city.getGovernor());
                }
                
                validateOrThrow(city);
                
                citiesToSave.add(city);
            }
            
            for (Human governor : governorsToSave.values()) {
                em.merge(governor);
            }
            
            for (City city : citiesToSave) {
                em.merge(city);
            }
            
            em.getTransaction().commit();
            
            em = JPAUtil.em();
            em.getTransaction().begin();
            operation = em.find(ImportOperation.class, operation.getId());
            operation.setStatus(ImportOperation.Status.SUCCESS);
            operation.setCreatedCount((long) citiesToSave.size());
            operation.setEndTime(java.time.LocalDateTime.now());
            em.merge(operation);
            em.getTransaction().commit();
            
            return operation;
            
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            
            EntityManager errorEm = JPAUtil.em();
            try {
                errorEm.getTransaction().begin();
                operation = errorEm.find(ImportOperation.class, operation.getId());
                if (operation != null) {
                    operation.setStatus(ImportOperation.Status.FAILED);
                    operation.setErrorMessage(e.getMessage());
                    operation.setEndTime(java.time.LocalDateTime.now());
                    errorEm.merge(operation);
                }
                errorEm.getTransaction().commit();
            } catch (Exception ex) {
                if (errorEm.getTransaction().isActive()) {
                    errorEm.getTransaction().rollback();
                }
            } finally {
                errorEm.close();
            }
            
            throw new RuntimeException("Ошибка при импорте: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    private City parseCityFromMap(Map<String, Object> data) {
        City city = new City();
        
        String name = (String) data.get("name");
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Поле 'name' не может быть пустым");
        }
        city.setName(name);
        
        Map<String, Object> coordData = (Map<String, Object>) data.get("coordinates");
        if (coordData == null) {
            throw new IllegalArgumentException("Поле 'coordinates' обязательно");
        }
        
        double x = getDoubleValue(coordData.get("x"));
        Integer y = getIntValue(coordData.get("y"));
        if (y == null) {
            throw new IllegalArgumentException("Координата Y не может быть null");
        }
        city.setCoordinates(new ru.itmo.model.Coordinates(x, y));
        
        long area = getLongValue(data.get("area"));
        city.setArea(area);
        
        long population = getLongValue(data.get("population"));
        if (population <= 0) {
            throw new IllegalArgumentException("Население должно быть больше 0");
        }
        city.setPopulation(population);
        
        Object estDateObj = data.get("establishment_date");
        if (estDateObj == null) {
            estDateObj = data.get("establishmentDate");
        }
        
        if (estDateObj != null && estDateObj instanceof String) {
            try {
                city.setEstablishmentDate(java.time.LocalDate.parse((String) estDateObj));
            } catch (Exception e) {
                throw new IllegalArgumentException("Неверный формат даты establishment_date. Ожидается yyyy-MM-dd, получено: " + estDateObj);
            }
        }
        
        if (data.get("capital") != null) {
            city.setCapital((Boolean) data.get("capital"));
        }
        
        double meters = getDoubleValue(data.get("metersAboveSeaLevel"));
        city.setMetersAboveSeaLevel(meters);
        
        String climate = (String) data.get("climate");
        if (climate == null || climate.trim().isEmpty()) {
            throw new IllegalArgumentException("Поле 'climate' обязательно");
        }
        try {
            city.setClimate(ru.itmo.model.Climate.valueOf(climate));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Неверное значение climate: " + climate);
        }
        
        String government = (String) data.get("government");
        if (government == null || government.trim().isEmpty()) {
            throw new IllegalArgumentException("Поле 'government' обязательно");
        }
        try {
            city.setGovernment(ru.itmo.model.Government.valueOf(government));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Неверное значение government: " + government);
        }
        
        String standardOfLiving = (String) data.get("standardOfLiving");
        if (standardOfLiving == null || standardOfLiving.trim().isEmpty()) {
            throw new IllegalArgumentException("Поле 'standardOfLiving' обязательно");
        }
        try {
            city.setStandardOfLiving(ru.itmo.model.StandardOfLiving.valueOf(standardOfLiving));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Неверное значение standardOfLiving: " + standardOfLiving);
        }
        
        Map<String, Object> govData = (Map<String, Object>) data.get("governor");
        if (govData != null) {
            String govName = (String) govData.get("name");
            if (govName != null && !govName.trim().isEmpty()) {
                Human governor = new Human(govName);
                city.setGovernor(governor);
            }
        }
        
        return city;
    }

    private double getDoubleValue(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Неверное значение для числа: " + value);
        }
    }

    private long getLongValue(Object value) {
        if (value == null) return 0L;
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Неверное значение для числа: " + value);
        }
    }

    private Integer getIntValue(Object value) {
        if (value == null) return null;
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Неверное значение для числа: " + value);
        }
    }

    private void validateOrThrow(City city) {
        Set<ConstraintViolation<City>> violations = VALIDATOR.validate(city);
        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ConstraintViolation<City> v : violations) {
                sb.append(v.getPropertyPath()).append(": ").append(v.getMessage()).append("; ");
            }
            throw new IllegalArgumentException(sb.toString().trim());
        }
    }
}
