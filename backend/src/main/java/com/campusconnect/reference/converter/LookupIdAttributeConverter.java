package com.campusconnect.reference.converter;

import com.campusconnect.reference.enums.LookupValue;
import jakarta.persistence.AttributeConverter;

public abstract class LookupIdAttributeConverter<E extends Enum<E> & LookupValue>
        implements AttributeConverter<E, Byte> {

    private final Class<E> enumType;

    protected LookupIdAttributeConverter(Class<E> enumType) {
        this.enumType = enumType;
    }

    @Override
    public final Byte convertToDatabaseColumn(E attribute) {
        return attribute == null ? null : (byte) attribute.getId();
    }

    @Override
    public final E convertToEntityAttribute(Byte databaseValue) {
        return LookupValue.fromId(
                enumType, databaseValue == null ? null : Byte.toUnsignedInt(databaseValue));
    }
}
