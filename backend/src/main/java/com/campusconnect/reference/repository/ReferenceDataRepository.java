package com.campusconnect.reference.repository;

import java.util.List;
import java.util.Optional;

import com.campusconnect.reference.enums.LookupValue;

public interface ReferenceDataRepository {

    <E extends Enum<E> & LookupValue> List<E> findAll(Class<E> enumType);

    <E extends Enum<E> & LookupValue> Optional<E> findById(Class<E> enumType, Integer id);
}
