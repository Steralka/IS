package ru.itmo.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "city")
public class City {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Embedded
    private Coordinates coordinates;

    @Column(name = "creation_date", nullable = false, updatable = false)
    private LocalDateTime creationDate;

    @Column(nullable = false)
    private long area;

    @Column(nullable = false)
    private long population;

    @Column(name = "establishment_date")
    private LocalDate establishmentDate;

    @Column
    private Boolean capital;

    @Column(name = "meters_above_sea_level", nullable = false)
    private double metersAboveSeaLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Climate climate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Government government;

    @Enumerated(EnumType.STRING)
    @Column(name = "standard_of_living", nullable = false)
    private StandardOfLiving standardOfLiving;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "governor_id")
    private Human governor;

    public City() {
    }

    public City(String name, Coordinates coordinates, long area, long population,
                Climate climate, Government government, StandardOfLiving standardOfLiving) {
        setName(name);
        setCoordinates(coordinates);
        setArea(area);
        setPopulation(population);
        setClimate(climate);
        setGovernment(government);
        setStandardOfLiving(standardOfLiving);
        this.creationDate = LocalDateTime.now();
    }

    @PrePersist
    public void prePersist() {
        if (creationDate == null) {
            creationDate = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        if (id != null && id <= 0) throw new IllegalArgumentException("ID должен быть больше 0");
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Имя города не может быть пустым");
        }
        this.name = name;
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    public void setCoordinates(Coordinates coordinates) {
        if (coordinates == null) {
            throw new IllegalArgumentException("Координаты не могут быть null");
        }
        this.coordinates = coordinates;
    }

    public LocalDateTime getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDateTime creationDate) {
        this.creationDate = creationDate;
    }

    public long getArea() {
        return area;
    }

    public void setArea(long area) {
        if (area <= 0) {
            throw new IllegalArgumentException("Площадь должна быть больше 0");
        }
        this.area = area;
    }

    public long getPopulation() {
        return population;
    }

    public void setPopulation(long population) {
        if (population < 0) {
            throw new IllegalArgumentException("Население не может быть отрицательным");
        }
        this.population = population;
    }

    public LocalDate getEstablishmentDate() {
        return establishmentDate;
    }

    public void setEstablishmentDate(LocalDate establishmentDate) {
        this.establishmentDate = establishmentDate;
    }

    public Boolean getCapital() {
        return capital;
    }

    public void setCapital(Boolean capital) {
        this.capital = capital;
    }

    public double getMetersAboveSeaLevel() {
        return metersAboveSeaLevel;
    }

    public void setMetersAboveSeaLevel(double metersAboveSeaLevel) {
        this.metersAboveSeaLevel = metersAboveSeaLevel;
    }

    public Climate getClimate() {
        return climate;
    }

    public void setClimate(Climate climate) {
        if (climate == null) {
            throw new IllegalArgumentException("Климат не может быть null");
        }
        this.climate = climate;
    }

    public Government getGovernment() {
        return government;
    }

    public void setGovernment(Government government) {
        if (government == null) {
            throw new IllegalArgumentException("Форма правления не может быть null");
        }
        this.government = government;
    }

    public StandardOfLiving getStandardOfLiving() {
        return standardOfLiving;
    }

    public void setStandardOfLiving(StandardOfLiving standardOfLiving) {
        if (standardOfLiving == null) {
            throw new IllegalArgumentException("Уровень жизни не может быть null");
        }
        this.standardOfLiving = standardOfLiving;
    }

    public Human getGovernor() {
        return governor;
    }

    public void setGovernor(Human governor) {
        this.governor = governor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof City)) return false;
        return id != null && id.equals(((City) o).id);
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id != null ? id : 0);
    }

    @Override
    public String toString() {
        return "City{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", area=" + area +
                ", population=" + population +
                ", capital=" + capital +
                '}';
    }
}
