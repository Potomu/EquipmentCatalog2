package com.example.equipmentcatalog.data.mappers

import com.example.equipmentcatalog.data.dto.*
import com.example.equipmentcatalog.data.local.entities.*
import com.example.equipmentcatalog.domain.model.*

// ============= DTO → Domain =============

fun ModuleDto.toDomain(): Module {
    return Module(
        id = this.id,
        modelId = null,  // ← ИСПРАВЛЕНО: временно null, будет заполнено после синхронизации equipment_models
        moduleType = this.moduleType,
        name = this.name,
        serialNumber = this.serialNumber ?: "",
        factoryNumber = this.factoryNumber ?: "",
        identificationNumber = this.identificationNumber,
        owner = this.owner,
        manufacturerName = this.manufacturerName,
        equipmentGroup = this.equipmentGroup,
        manufacturingDate = this.manufacturingDate,
        verificationDate = this.verificationDate,
        description = this.description,
        comments = this.comments,
        websiteLink = this.websiteLink,
        location = this.location,
        currentLocation = this.currentLocation ?: this.location,
        currentLocationId = null
    )
}

fun VerificationDto.toDomain(): Verification {
    return Verification(
        id = this.id,
        moduleId = this.moduleId,
        verificationDate = this.verificationDate ?: "",
        verificationLink = this.verificationLink,
        verificationResult = this.verificationResult,
        createdAt = this.createdAt,
        verificationOrganization = this.verificationOrganization,
        verificationEndDate = this.verificationEndDate,
        equipmentName = this.equipmentName
    )
}

fun LocationDto.toDomain(): Location {
    return Location(
        id = this.id,
        locationName = this.locationName,
        address = this.address
    )
}

fun ManufacturerDto.toDomain(): Manufacturer {
    return Manufacturer(
        id = this.id,
        name = this.name
    )
}

fun ModuleTypeDto.toDomain(): ModuleType {
    return ModuleType(
        id = this.id,
        name = this.name
    )
}

fun EquipmentGroupDto.toDomain(): EquipmentGroup {
    return EquipmentGroup(
        id = this.id,
        name = this.name
    )
}

fun EquipmentModelDto.toDomain(): EquipmentModel {
    return EquipmentModel(
        id = this.id,
        name = this.name,
        moduleTypeId = this.moduleTypeId,
        manufacturerId = this.manufacturerId,
        equipmentGroupId = this.equipmentGroupId,
        description = this.description,
        websiteLink = this.websiteLink,
        image = this.image?.toByteArray(),
        connectionScheme = this.connectionScheme?.toByteArray(),
        createdAt = this.createdAt
    )
}

fun UserDto.toDomain(): User {
    return User(
        id = this.id,
        username = this.username,
        passwordHash = "",
        roleId = this.roleId ?: 2,
        role = null
    )
}

fun RoleDto.toDomain(): Role {
    return Role(
        id = this.id,
        name = this.roleName
    )
}

fun UserMoveDto.toDomain(): UserMove {
    return UserMove(
        id = this.id,
        moduleId = this.moduleId ?: 0,
        fromLocationId = this.fromLocationId,
        toLocationId = this.toLocationId,
        userId = this.userId ?: 0,
        moveDate = this.moveDate,
        comment = this.comment,
        fromLocationName = this.fromLocationName,
        toLocationName = this.toLocationName,
        userName = this.username
    )
}

fun LoginResponseDto.toDomain(): AuthResponse {
    return AuthResponse(
        accessToken = this.accessToken,
        refreshToken = this.refreshToken,
        tokenType = this.tokenType,
        expiresIn = this.expiresIn,
        userId = this.userId,
        username = this.username,
        role = this.role
    )
}

// ============= Domain → DTO =============

fun Module.toDto(): ModuleDto {
    return ModuleDto(
        id = this.id,
        moduleType = this.moduleType,
        name = this.name,
        serialNumber = this.serialNumber,
        factoryNumber = this.factoryNumber,
        identificationNumber = this.identificationNumber,
        owner = this.owner,
        manufacturingDate = this.manufacturingDate,
        verificationDate = this.verificationDate,
        description = this.description,
        websiteLink = this.websiteLink,
        image = null,
        comments = this.comments,
        manufacturerName = this.manufacturerName,
        equipmentGroup = this.equipmentGroup,
        connectionScheme = null,
        location = this.location,
        currentLocation = this.currentLocation
    )
}

fun Verification.toDto(): VerificationDto {
    return VerificationDto(
        id = this.id,
        moduleId = this.moduleId,
        verificationDate = this.verificationDate,
        verificationLink = this.verificationLink,
        verificationResult = this.verificationResult,
        createdAt = this.createdAt,
        verificationOrganization = this.verificationOrganization,
        verificationEndDate = this.verificationEndDate,
        equipmentName = this.equipmentName
    )
}

fun LoginRequest.toDto(): LoginRequestDto {
    return LoginRequestDto(
        username = this.username,
        password = this.password
    )
}

// ============= Entity → Domain =============

fun ModuleEntity.toDomain(): Module {
    return Module(
        id = this.id,
        modelId = this.modelId,  // ← из Entity (после обновления)
        name = this.name,
        moduleType = this.moduleType ?: "",
        serialNumber = this.serialNumber ?: "",
        factoryNumber = this.factoryNumber ?: "",
        identificationNumber = this.identificationNumber,
        owner = this.owner,
        manufacturerName = this.manufacturerName,
        equipmentGroup = this.equipmentGroup,
        manufacturingDate = this.manufacturingDate,
        verificationDate = this.verificationDate,
        description = this.description,
        comments = this.comments,
        websiteLink = this.websiteLink,
        location = this.location,
        currentLocation = this.location,
        currentLocationId = null
    )
}

fun VerificationEntity.toDomain(): Verification {
    return Verification(
        id = this.id,
        moduleId = this.moduleId,
        verificationDate = this.verificationDate ?: "",
        verificationLink = this.verificationLink,
        verificationResult = this.verificationResult,
        createdAt = this.createdAt,
        verificationOrganization = this.verificationOrganization,
        verificationEndDate = this.verificationEndDate,
        equipmentName = this.equipmentName
    )
}

// ============= Domain → Entity =============

fun Module.toEntity(): ModuleEntity {
    return ModuleEntity(
        id = this.id,
        modelId = this.modelId ?: 0,  // ← если null, временно 0
        name = this.name,
        moduleType = this.moduleType,
        serialNumber = this.serialNumber,
        factoryNumber = this.factoryNumber,
        identificationNumber = this.identificationNumber,
        owner = this.owner,
        manufacturerName = this.manufacturerName,
        equipmentGroup = this.equipmentGroup,
        manufacturingDate = this.manufacturingDate,
        verificationDate = this.verificationDate,
        description = this.description,
        websiteLink = this.websiteLink,
        location = this.location,
        comments = this.comments,
        image = null,
        connectionScheme = null,
        currentLocation = this.currentLocation
    )
}

fun Verification.toEntity(): VerificationEntity {
    return VerificationEntity(
        id = this.id,
        moduleId = this.moduleId,
        verificationDate = this.verificationDate,
        verificationLink = this.verificationLink,
        verificationResult = this.verificationResult,
        createdAt = this.createdAt,
        verificationOrganization = this.verificationOrganization,
        verificationEndDate = this.verificationEndDate
    )
}