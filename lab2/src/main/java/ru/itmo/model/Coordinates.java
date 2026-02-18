package ru.itmo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class Coordinates {

    @Column(name = "coord_x", nullable = false)
    private double x;

    @Column(name = "coord_y", nullable = false)
    private Integer y;

    public Coordinates() {
    }

    public Coordinates(double x, Integer y) {
        setX(x);
        setY(y);
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        if (x <= -617) {
            throw new IllegalArgumentException("X должно быть больше -617");
        }
        this.x = x;
    }

    public Integer getY() {
        return y;
    }

    public void setY(Integer y) {
        if (y == null) {
            throw new IllegalArgumentException("Y не может быть null");
        }
        if (y <= -73) {
            throw new IllegalArgumentException("Y должно быть больше -73");
        }
        this.y = y;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Coordinates)) return false;
        Coordinates that = (Coordinates) o;
        return Double.compare(that.x, x) == 0 && y.equals(that.y);
    }

    @Override
    public int hashCode() {
        return Long.hashCode(Double.doubleToLongBits(x)) + Integer.hashCode(y);
    }

    @Override
    public String toString() {
        return "Coordinates{" +
                "x=" + x +
                ", y=" + y +
                '}';
    }
}
