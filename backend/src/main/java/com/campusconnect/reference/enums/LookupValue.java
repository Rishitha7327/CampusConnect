package com.campusconnect.reference.enums;

import com.campusconnect.reference.exception.UnknownLookupIdException;

public interface LookupValue {

    int getId();

    String getName();

    String getDescription();

    int getSortOrder();

    default String getCode() {
        if (this instanceof Enum<?> enumValue) {
            return enumValue.name();
        }
        throw new IllegalStateException("Lookup values must be enum constants");
    }

    default boolean isActive() {
        return true;
    }

    static <E extends Enum<E> & LookupValue> E fromId(Class<E> enumType, Integer id) {
        if (id == null) {
            return null;
        }
        for (E value : enumType.getEnumConstants()) {
            if (value.getId() == id) {
                return value;
            }
        }
        throw new UnknownLookupIdException(enumType, id);
    }
}
