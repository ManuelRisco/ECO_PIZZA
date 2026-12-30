package com.ecopizza.identity.application.dto;

import com.ecopizza.identity.domain.model.Address;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AddressDTO {
    private Integer id;

    @NotNull(message = "El ID del usuario es obligatorio")
    private Integer userId;

    @NotBlank(message = "La línea 1 de la dirección es obligatoria")
    private String line1;

    @NotBlank(message = "La ciudad es obligatoria")
    private String city;

    @NotBlank(message = "El distrito es obligatorio")
    private String district;

    private String reference;

    @JsonProperty("isDefault")
    private Boolean isDefault;

    public AddressDTO(Address address) {
        this.id = address.getId();
        this.userId = address.getUserId();
        this.line1 = address.getLine1();
        this.city = address.getCity();
        this.district = address.getDistrict();
        this.reference = address.getReference();
        this.isDefault = address.getIsDefault();
    }
}
