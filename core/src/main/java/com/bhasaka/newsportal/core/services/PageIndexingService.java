package com.bhasaka.newsportal.core.services;

public interface PageIndexingService {
    void indexPage(String pagePath, String pageTitle, String pageName);

    void deleteIndexedPage(String id);
}
