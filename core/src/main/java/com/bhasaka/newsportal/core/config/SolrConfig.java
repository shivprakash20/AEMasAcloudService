package com.bhasaka.newsportal.core.config;

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@ObjectClassDefinition(
    name = "Solr Endpoint Configuration",
    description = "Configures Solr base URLs"
)
public @interface SolrConfig {

    @AttributeDefinition(
        name = "Cities Collection Solr Base URL",
        description = "The base URL for Solr queries (e.g., http://localhost:8983/solr/cities)"
    )
    String citiesBaseUrl() default "http://localhost:8983/solr/cities";

    @AttributeDefinition(
            name = "Page Collection Solr Base URL",
            description = "The base URL for Solr queries (e.g., http://localhost:8983/solr/page_collection)"
    )
    String pageBaseUrl() default "http://localhost:8983/solr/page_collection";
}
