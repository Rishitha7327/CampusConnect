package com.campusconnect.reference.service;

import java.util.List;
import java.util.Optional;

import com.campusconnect.reference.dto.ReferenceDataDto;
import com.campusconnect.reference.enums.LookupValue;
import com.campusconnect.reference.mapper.ReferenceDataMapper;
import com.campusconnect.reference.repository.ReferenceDataRepository;
import org.springframework.stereotype.Service;

@Service
public class ReferenceDataService {

    private final ReferenceDataRepository repository;

    public ReferenceDataService(ReferenceDataRepository repository) {
        this.repository = repository;
    }

    public <E extends Enum<E> & LookupValue> List<ReferenceDataDto> findAll(Class<E> enumType) {
        return repository.findAll(enumType).stream()
                .map(ReferenceDataMapper::toDto)
                .toList();
    }

    public <E extends Enum<E> & LookupValue> Optional<ReferenceDataDto> findById(
            Class<E> enumType, Integer id) {
        return repository.findById(enumType, id).map(ReferenceDataMapper::toDto);
    }
}
