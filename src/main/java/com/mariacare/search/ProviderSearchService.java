package com.mariacare.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.bulk.BulkResponseItem;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.JsonData;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariacare.MariacareProperties;
import com.mariacare.ingest.DataIngestService;
import com.mariacare.model.AvailabilityWindow;
import com.mariacare.model.PagedResponse;
import com.mariacare.model.Provider;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ProviderSearchService {

    public record ProviderFilter(
            String firstName,
            String lastName,
            String name,
            String clinicName,
            String location,
            String speciality,
            String postalCode,
            String languages,
            Integer yearsExperienceMin,
            Integer yearsExperienceMax,
            Double ratingMin,
            Double ratingMax,
            Integer availabilityFrom,
            Integer availabilityTo) {}

    private static final Logger log = LoggerFactory.getLogger(ProviderSearchService.class);

    private static final List<String> SEARCH_FIELDS = List.of(
            "first_name",
            "last_name",
            "name",
            "location",
            "speciality",
            "first_name.ngram",
            "last_name.ngram",
            "name.ngram",
            "location.ngram",
            "speciality.ngram");

    private static final String INDEX_BODY = """
            {
              "settings": {
                "number_of_shards": 1,
                "number_of_replicas": 0,
                "analysis": {
                  "filter": {
                    "edge_ngram": {
                      "type": "edge_ngram",
                      "min_gram": 2,
                      "max_gram": 16
                    }
                  },
                  "analyzer": {
                    "folding": {
                      "type": "custom",
                      "tokenizer": "standard",
                      "filter": ["lowercase", "asciifolding"]
                    },
                    "edge_ngram": {
                      "type": "custom",
                      "tokenizer": "standard",
                      "filter": ["lowercase", "asciifolding", "edge_ngram"]
                    }
                  }
                }
              },
              "mappings": {
                "properties": {
                  "first_name": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "last_name": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "name": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "clinic_name": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "location": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "speciality": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "postal_code": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "languages": {
                    "type": "text",
                    "analyzer": "folding",
                    "fields": {
                      "ngram": { "type": "text", "analyzer": "edge_ngram", "search_analyzer": "folding" }
                    }
                  },
                  "years_experience": { "type": "integer" },
                  "rating": { "type": "float" },
                  "avail_start": { "type": "integer" },
                  "avail_end": { "type": "integer" }
                }
              }
            }
            """;

    private final DataIngestService ingestService;
    private final ObjectMapper objectMapper;
    private final ElasticsearchClient client;
    private final String indexName;

    public ProviderSearchService(
            DataIngestService ingestService,
            ObjectMapper objectMapper,
            ElasticsearchClient client,
            MariacareProperties properties) {
        this.ingestService = ingestService;
        this.objectMapper = objectMapper;
        this.client = client;
        this.indexName = properties.getIndexName();
    }

    @PostConstruct
    void index() throws IOException, InterruptedException {
        waitForElasticsearch();
        if (client.indices().exists(e -> e.index(indexName)).value()) {
            client.indices().delete(d -> d.index(indexName));
        }
        client.indices().create(c -> c.index(indexName).withJson(new StringReader(INDEX_BODY)));

        List<Provider> providers = ingestService.loadProviders();
        BulkRequest.Builder bulk = new BulkRequest.Builder();
        int count = 0;
        for (int i = 0; i < providers.size(); i++) {
            Map<String, Object> document = toDocument(providers.get(i));
            String id = String.valueOf(i);
            bulk.operations(op -> op.index(idx -> idx.index(indexName).id(id).document(document)));
            count++;
            if (count == 500) {
                flush(bulk.build());
                bulk = new BulkRequest.Builder();
                count = 0;
            }
        }
        if (count > 0) {
            flush(bulk.build());
        }
        client.indices().refresh(r -> r.index(indexName));
        log.info("Indexed {} providers into Elasticsearch index {}", providers.size(), indexName);
    }

    public PagedResponse<Provider> filter(ProviderFilter filter, int page, int limit) throws IOException {
        List<Query> must = new ArrayList<>();
        addFuzzy(must, "first_name", filter.firstName());
        addFuzzy(must, "last_name", filter.lastName());
        addFuzzy(must, "name", filter.name());
        addFuzzy(must, "clinic_name", filter.clinicName());
        addFuzzy(must, "location", filter.location());
        addFuzzy(must, "speciality", filter.speciality());
        addFuzzy(must, "postal_code", filter.postalCode());
        addFuzzy(must, "languages", filter.languages());
        addRange(must, "years_experience", filter.yearsExperienceMin(), filter.yearsExperienceMax());
        addRange(must, "rating", filter.ratingMin(), filter.ratingMax());
        addAvailabilityOverlap(must, filter.availabilityFrom(), filter.availabilityTo());
        Query query = must.isEmpty()
                ? Query.of(q -> q.matchAll(m -> m))
                : Query.of(q -> q.bool(b -> b.must(must)));
        return page(query, page, limit);
    }

    public PagedResponse<Provider> search(String q, int page, int limit) throws IOException {
        Query query = (q == null || q.isBlank())
                ? Query.of(builder -> builder.matchAll(m -> m))
                : Query.of(builder -> builder.multiMatch(mm -> mm.query(q)
                        .fields(SEARCH_FIELDS)
                        .fuzziness("AUTO")
                        .operator(Operator.And)
                        .type(TextQueryType.BestFields)));
        return page(query, page, limit);
    }

    private PagedResponse<Provider> page(Query query, int page, int limit) throws IOException {
        SearchResponse<Provider> response = client.search(
                s -> s.index(indexName)
                        .from(page * limit)
                        .size(limit)
                        .trackTotalHits(t -> t.enabled(true))
                        .query(query),
                Provider.class);
        long total = response.hits().total() == null ? 0 : response.hits().total().value();
        List<Provider> items = response.hits().hits().stream().map(Hit::source).toList();
        return new PagedResponse<>(page, limit, total, items);
    }

    private Map<String, Object> toDocument(Provider provider) {
        @SuppressWarnings("unchecked")
        Map<String, Object> document = objectMapper.convertValue(provider, Map.class);
        AvailabilityWindow window = AvailabilityWindow.parse(provider.availability());
        document.put("avail_start", window.startMinutes());
        document.put("avail_end", window.endMinutes());
        return document;
    }

    private void addFuzzy(List<Query> must, String field, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        must.add(Query.of(q -> q.bool(b -> b.should(s -> s.match(m -> m.field(field)
                        .query(value)
                        .fuzziness("AUTO")
                        .operator(Operator.And)))
                .should(s -> s.match(m -> m.field(field + ".ngram").query(value).operator(Operator.And)))
                .minimumShouldMatch("1"))));
    }

    private void addRange(List<Query> must, String field, Number min, Number max) {
        if (min == null && max == null) {
            return;
        }
        must.add(Query.of(q -> q.range(r -> r.untyped(u -> {
            u.field(field);
            if (min != null) {
                u.gte(JsonData.of(min));
            }
            if (max != null) {
                u.lte(JsonData.of(max));
            }
            return u;
        }))));
    }

    private void addAvailabilityOverlap(List<Query> must, Integer from, Integer to) {
        if (from == null && to == null) {
            return;
        }
        int queryFrom = from != null ? from : 0;
        int queryTo = to != null ? to : 24 * 60;
        must.add(Query.of(q -> q.range(r -> r.untyped(u -> u.field("avail_start").lt(JsonData.of(queryTo))))));
        must.add(Query.of(q -> q.range(r -> r.untyped(u -> u.field("avail_end").gt(JsonData.of(queryFrom))))));
    }

    private void flush(BulkRequest request) throws IOException {
        var response = client.bulk(request);
        if (response.errors()) {
            BulkResponseItem first = response.items().stream()
                    .filter(item -> item.error() != null)
                    .findFirst()
                    .orElse(null);
            throw new IOException("Elasticsearch bulk index failed: " + (first == null ? "unknown" : first.error()));
        }
    }

    private void waitForElasticsearch() throws InterruptedException, IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= 30; attempt++) {
            try {
                if (client.ping().value()) {
                    return;
                }
            } catch (IOException ex) {
                last = ex;
            }
            log.info("Waiting for Elasticsearch ({}/30)", attempt);
            Thread.sleep(2000);
        }
        throw new IOException(
                "Elasticsearch is not reachable. Start it with `docker compose up -d` then retry.", last);
    }
}
