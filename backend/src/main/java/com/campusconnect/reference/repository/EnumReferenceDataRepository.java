package com.campusconnect.reference.repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.campusconnect.reference.enums.LookupValue;
import org.springframework.stereotype.Repository;

@Repository
public class EnumReferenceDataRepository implements ReferenceDataRepository {

    @Override
    public <E extends Enum<E> & LookupValue> List<E> findAll(Class<E> enumType) {
        return List.copyOf(Arrays.asList(enumType.getEnumConstants()));
    }

    @Override
    public <E extends Enum<E> & LookupValue> Optional<E> findById(Class<E> enumType, Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return Arrays.stream(enumType.getEnumConstants())
                .filter(value -> value.getId() == id)
                .findFirst();
    }
}
