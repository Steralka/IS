package ru.itmo.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

@Converter(autoApply = true)
public class ZonedDateTimeConverter implements AttributeConverter<ZonedDateTime, Date> {

    @Override
    public Date convertToDatabaseColumn(ZonedDateTime attribute) {
        if (attribute == null) {
            return null;
        }
        // Преобразуем ZonedDateTime в java.util.Date для сохранения в БД
        return Date.from(attribute.toInstant());
    }

    @Override
    public ZonedDateTime convertToEntityAttribute(Date dbData) {
        if (dbData == null) {
            return null;
        }
        // Преобразуем java.util.Date обратно в ZonedDateTime (используя системный timezone)
        Instant instant = dbData.toInstant();
        return ZonedDateTime.ofInstant(instant, ZoneId.systemDefault());
    }
}
