package com.bhasaka.newsportal.core.services;

import com.bhasaka.newsportal.core.config.SolrConfig;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.metatype.annotations.Designate;

@Designate(ocd = SolrConfig.class)
@Component(service = SolrService.class, immediate = true)
public class SolrService {
    private String citiesBaseUrl;
    private String pageBaseUrl;

    @Activate
    @Modified
    protected void activate(SolrConfig config) {
        this.citiesBaseUrl = config.citiesBaseUrl();
        this.pageBaseUrl = config.pageBaseUrl();
    }

    public String getCitiesBaseUrl() {
        return citiesBaseUrl;
    }

    public String getPageBaseUrl() {
        return pageBaseUrl;
    }
}
