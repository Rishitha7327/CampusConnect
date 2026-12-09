package com.campusconnect.reference.mapper;

import com.campusconnect.reference.dto.ReferenceDataDto;
import com.campusconnect.reference.enums.LookupValue;

public final class ReferenceDataMapper {

    private ReferenceDataMapper() {
    }

    public static ReferenceDataDto toDto(LookupValue value) {
        return new ReferenceDataDto(
                value.getId(),
                value.getCode(),
                value.getName(),
                value.getDescription(),
                value.getSortOrder(),
                value.isActive());
    }
}
