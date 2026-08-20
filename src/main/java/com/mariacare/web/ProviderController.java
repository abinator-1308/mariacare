package com.mariacare.web;

import com.mariacare.MariacareProperties;
import com.mariacare.model.AvailabilityWindow;
import com.mariacare.model.PagedResponse;
import com.mariacare.model.Provider;
import com.mariacare.search.ProviderSearchService;
import com.mariacare.search.ProviderSearchService.ProviderFilter;
import java.io.IOException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProviderController {

    private final ProviderSearchService searchService;
    private final MariacareProperties properties;

    public ProviderController(ProviderSearchService searchService, MariacareProperties properties) {
        this.searchService = searchService;
        this.properties = properties;
    }

    @GetMapping("/api/providers")
    public PagedResponse<Provider> providers(
            @RequestParam(required = false) String firstName,
            @RequestParam(name = "first_name", required = false) String firstNameSnake,
            @RequestParam(required = false) String lastName,
            @RequestParam(name = "last_name", required = false) String lastNameSnake,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String clinicName,
            @RequestParam(name = "clinic_name", required = false) String clinicNameSnake,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String speciality,
            @RequestParam(required = false) String postalCode,
            @RequestParam(name = "postal_code", required = false) String postalCodeSnake,
            @RequestParam(required = false) String languages,
            @RequestParam(required = false) Integer yearsExperienceMin,
            @RequestParam(name = "years_experience_min", required = false) Integer yearsExperienceMinSnake,
            @RequestParam(required = false) Integer yearsExperienceMax,
            @RequestParam(name = "years_experience_max", required = false) Integer yearsExperienceMaxSnake,
            @RequestParam(required = false) Double ratingMin,
            @RequestParam(name = "rating_min", required = false) Double ratingMinSnake,
            @RequestParam(required = false) Double ratingMax,
            @RequestParam(name = "rating_max", required = false) Double ratingMaxSnake,
            @RequestParam(required = false) String availabilityFrom,
            @RequestParam(name = "availability_from", required = false) String availabilityFromSnake,
            @RequestParam(required = false) String availabilityTo,
            @RequestParam(name = "availability_to", required = false) String availabilityToSnake,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer limit)
            throws IOException {
        ProviderFilter filter = new ProviderFilter(
                firstNonBlank(firstName, firstNameSnake),
                firstNonBlank(lastName, lastNameSnake),
                name,
                firstNonBlank(clinicName, clinicNameSnake),
                location,
                speciality,
                firstNonBlank(postalCode, postalCodeSnake),
                languages,
                firstNonNull(yearsExperienceMin, yearsExperienceMinSnake),
                firstNonNull(yearsExperienceMax, yearsExperienceMaxSnake),
                firstNonNull(ratingMin, ratingMinSnake),
                firstNonNull(ratingMax, ratingMaxSnake),
                AvailabilityWindow.parseClock(firstNonBlank(availabilityFrom, availabilityFromSnake)),
                AvailabilityWindow.parseClock(firstNonBlank(availabilityTo, availabilityToSnake)));
        return searchService.filter(filter, sanitizePage(page), sanitizeLimit(limit));
    }

    @GetMapping("/api/search")
    public PagedResponse<Provider> search(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer limit)
            throws IOException {
        return searchService.search(q, sanitizePage(page), sanitizeLimit(limit));
    }

    private int sanitizePage(int page) {
        return Math.max(page, 0);
    }

    private int sanitizeLimit(Integer limit) {
        int value = limit == null ? properties.getPageSize() : limit;
        return Math.min(Math.max(value, 1), properties.getMaxPageSize());
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        if (b != null && !b.isBlank()) {
            return b;
        }
        return null;
    }

    private static <T> T firstNonNull(T a, T b) {
        return a != null ? a : b;
    }
}
