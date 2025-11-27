package com.bhasaka.newsportal.core.services.impl;

import com.bhasaka.newsportal.core.services.PageIndexingService;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@Component(service = PageIndexingService.class, immediate = true)
public class PageIndexingServiceImpl implements PageIndexingService {

    private static final Logger LOG = LoggerFactory.getLogger(PageIndexingServiceImpl.class);

    // Change to env variable / OSGi config later if needed
    private static final String SOLR_COLLECTION_URL = "http://localhost:8983/solr/page_collection";

    @Override
    public void indexPage(String pagePath, String pageTitle, String pageName) {

        LOG.info("Starting Solr indexing for page: {}", pagePath);

        // Create Solr client
        try (SolrClient solrClient = new HttpSolrClient.Builder(SOLR_COLLECTION_URL).build()) {

            // Prepare Solr document
            SolrInputDocument document = new SolrInputDocument();
            document.addField("id", pagePath);
            document.addField("page_path", pagePath);
            document.addField("page_title", pageTitle);
            document.addField("page_name", pageName);

            // Add document to Solr
            solrClient.add(document);
            solrClient.commit(true,true);

            LOG.info("Successfully indexed page into Solr. Path: {}", pagePath);

        } catch (SolrServerException e) {
            LOG.error("Solr server exception while indexing page: {}", pagePath, e);
        } catch (IOException e) {
            LOG.error("IO exception while indexing page: {}", pagePath, e);
        } catch (Exception e) {
            LOG.error("Unexpected exception while indexing page: {}", pagePath, e);
        }
    }

    @Override
    public void deleteIndexedPage(String id) {

        LOG.info("Deleting Solr indexed page with ID: {}", id);

        try (SolrClient solrClient = new HttpSolrClient.Builder(SOLR_COLLECTION_URL).build()) {

            // Delete by ID
            solrClient.deleteById(id);

            // Commit changes
            solrClient.commit(true, true);

            LOG.info("Successfully deleted indexed page from Solr. ID: {}", id);

        } catch (SolrServerException e) {
            LOG.error("Solr server exception while deleting page ID: {}", id, e);
        } catch (IOException e) {
            LOG.error("IO exception while deleting page ID: {}", id, e);
        } catch (Exception e) {
            LOG.error("Unexpected exception while deleting page ID: {}", id, e);
        }
    }
}