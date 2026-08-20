package com.mariacare.ingest;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariacare.MariacareProperties;
import com.mariacare.model.Provider;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class DataIngestService {

    private final ObjectMapper objectMapper;
    private final MariacareProperties properties;

    public DataIngestService(ObjectMapper objectMapper, MariacareProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public List<Provider> loadProviders() throws IOException {
        String override = System.getenv("MARIACARE_DATA_PATH");
        try (InputStream in = open(override != null && !override.isBlank() ? override : properties.getDataPath())) {
            List<Provider> raw = objectMapper.readValue(in, new TypeReference<>() {});
            List<Provider> providers = new ArrayList<>(raw.size());
            for (Provider provider : raw) {
                String first = provider.firstName() == null ? "" : provider.firstName().trim();
                String last = provider.lastName() == null ? "" : provider.lastName().trim();
                String name = (first + " " + last).trim();
                providers.add(provider.withName(name));
            }
            return providers;
        }
    }

    private InputStream open(String location) throws IOException {
        if (location.startsWith("classpath:") || location.startsWith("file:")) {
            Resource resource = new DefaultResourceLoader().getResource(location);
            return resource.getInputStream();
        }
        return Files.newInputStream(Path.of(location));
    }
}
