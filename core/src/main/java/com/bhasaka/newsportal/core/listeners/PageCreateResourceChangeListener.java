package com.bhasaka.newsportal.core.listeners;

import com.bhasaka.newsportal.core.services.PageIndexingService;
import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.api.resource.observation.ResourceChange;
import org.apache.sling.api.resource.observation.ResourceChangeListener;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.propertytypes.ServiceDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

@Component(
        service = ResourceChangeListener.class,
        immediate = true,
        property = {
                ResourceChangeListener.PATHS + "=/content/AEMasAcloudService/us/en",
                ResourceChangeListener.CHANGES + "=ADDED",
                ResourceChangeListener.CHANGES + "=REMOVED"
        }
)
@ServiceDescription("Listener for page creation in /content/AEMasAcloudService/us/en")
public class PageCreateResourceChangeListener implements ResourceChangeListener {

    private static final Logger LOG = LoggerFactory.getLogger(PageCreateResourceChangeListener.class);

    private static final String SYSTEM_USER = "learningsysuser";

    @Reference
    private ResourceResolverFactory resourceResolverFactory;

    @Reference
    private PageIndexingService pageIndexingService;

    @Override
    public void onChange(List<ResourceChange> changes) {

        // To ensure we index EACH PAGE ONLY ONCE per batch
        Set<String> processedPagePaths = new HashSet<>();

        Map<String, Object> param = new HashMap<>();
        param.put(ResourceResolverFactory.SUBSERVICE, SYSTEM_USER);

        try (ResourceResolver resourceResolver =
                     resourceResolverFactory.getServiceResourceResolver(param)) {

            PageManager pageManager = resourceResolver.adaptTo(PageManager.class);
            if (pageManager == null) {
                LOG.error("PageManager not available from service resolver");
                return;
            }

            for (ResourceChange change : changes) {

                LOG.info("ResourceChange Event: type={} path={}", change.getType(), change.getPath());

                String changedPath = change.getPath();

                // Handle CREATE
                if (change.getType() == ResourceChange.ChangeType.ADDED) {
                    // Only react when the root jcr:content for page is created
                    if (!changedPath.endsWith("/jcr:content")) {
                        LOG.debug("Skipping change for non-root content node: {}", changedPath);
                        continue;
                    }

                    Page page = pageManager.getContainingPage(changedPath);
                    if (page == null) {
                        LOG.warn("No containing page found for path {}", changedPath);
                        continue;
                    }

                    String pagePath = page.getPath();

                    if (!processedPagePaths.add(pagePath)) {
                        LOG.debug("Page {} already processed in this event batch. Skipping", pagePath);
                        continue;
                    }

                    String pageTitle = page.getTitle() != null ? page.getTitle() : "";
                    String pageName = page.getName();

                    LOG.info("Indexing Page ⇒ path={}, title={}, name={}", pagePath, pageTitle, pageName);

                    pageIndexingService.indexPage(pagePath, pageTitle, pageName);
                }
                // Handle DELETE
                else if (change.getType() == ResourceChange.ChangeType.REMOVED) {
                    String pagePath = changedPath;

                    if (!processedPagePaths.add(pagePath)) {
                        LOG.debug("Page {} already processed in this event batch. Skipping.", pagePath);
                        continue;
                    }

                    LOG.info("Deleting indexed page: path={}", pagePath);
                    pageIndexingService.deleteIndexedPage(pagePath);
                }
            }

        } catch (Exception e) {
            LOG.error("Error while processing resource changes", e);
        }
    }
}
