package com.example.equipmentcatalog.data.dto

import com.google.gson.annotations.SerializedName

data class ModuleWithDetailsDto(
    @SerializedName("module")
    val module: ModuleDto,

    @SerializedName("equipment_model")
    val equipmentModel: EquipmentModelDto?,

    @SerializedName("manufacturer")
    val manufacturer: ManufacturerDto?,

    @SerializedName("module_type")
    val moduleType: ModuleTypeDto?,

    @SerializedName("equipment_group")
    val equipmentGroup: EquipmentGroupDto?,

    @SerializedName("current_location")
    val currentLocation: LocationDto?,

    @SerializedName("verifications")
    val verifications: List<VerificationDto>
)