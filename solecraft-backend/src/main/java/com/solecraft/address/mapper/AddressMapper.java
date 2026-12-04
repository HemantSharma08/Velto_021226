package com.solecraft.address.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.solecraft.address.dto.AddressRequest;
import com.solecraft.address.dto.AddressResponse;
import com.solecraft.address.entity.Address;

@Mapper(componentModel = "spring")
public interface AddressMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "addressType", expression = "java(request.getAddressType() != null ? request.getAddressType() : com.solecraft.address.entity.AddressType.HOME)")
    @Mapping(target = "defaultAddress", expression = "java(Boolean.TRUE.equals(request.getDefaultAddress()))")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Address toEntity(AddressRequest request);

    AddressResponse toResponse(Address address);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "addressType", expression = "java(request.getAddressType() != null ? request.getAddressType() : address.getAddressType())")
    @Mapping(target = "defaultAddress", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(AddressRequest request, @MappingTarget Address address);
}
