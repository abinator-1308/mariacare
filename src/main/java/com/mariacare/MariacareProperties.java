package com.mariacare;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mariacare")
public class MariacareProperties {

    private String dataPath = "classpath:data/healthcare_data.json";
    private int pageSize = 20;
    private int maxPageSize = 100;
    private String elasticsearchUri = "http://localhost:9200";
    private String indexName = "providers";

    public String getDataPath() {
        return dataPath;
    }

    public void setDataPath(String dataPath) {
        this.dataPath = dataPath;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int getMaxPageSize() {
        return maxPageSize;
    }

    public void setMaxPageSize(int maxPageSize) {
        this.maxPageSize = maxPageSize;
    }

    public String getElasticsearchUri() {
        return elasticsearchUri;
    }

    public void setElasticsearchUri(String elasticsearchUri) {
        this.elasticsearchUri = elasticsearchUri;
    }

    public String getIndexName() {
        return indexName;
    }

    public void setIndexName(String indexName) {
        this.indexName = indexName;
    }
}
