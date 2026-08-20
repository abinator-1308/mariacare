package com.mariacare.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Provider(
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        String name,
        @JsonProperty("clinic_name") String clinicName,
        String location,
        String speciality,
        String address,
        String phone,
        String email,
        @JsonProperty("postal_code") String postalCode,
        String county,
        @JsonProperty("years_experience") int yearsExperience,
        String education,
        List<String> languages,
        String availability,
        double rating) {

    public Provider withName(String derivedName) {
        return new Provider(
                firstName,
                lastName,
                derivedName,
                clinicName,
                location,
                speciality,
                address,
                phone,
                email,
                postalCode,
                county,
                yearsExperience,
                education,
                languages,
                availability,
                rating);
    }
}
