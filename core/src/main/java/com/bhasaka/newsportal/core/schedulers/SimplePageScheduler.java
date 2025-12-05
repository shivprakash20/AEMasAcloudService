package com.bhasaka.newsportal.core.schedulers;

import com.bhasaka.newsportal.core.config.SimpleSchedulerConfig;
import com.day.cq.dam.api.AssetManager;
import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import org.apache.jackrabbit.value.BinaryImpl;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.commons.scheduler.ScheduleOptions;
import org.apache.sling.commons.scheduler.Scheduler;
import org.json.JSONArray;
import org.json.JSONObject;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.Designate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Component(service = Runnable.class, immediate = true)
@Designate(ocd = SimpleSchedulerConfig.class)
public class SimplePageScheduler implements Runnable {

    private static final Logger LOG = LoggerFactory.getLogger(SimplePageScheduler.class);
    private static final String SYSTEM_USER = "learningsysuser";

    @Reference
    private Scheduler scheduler;

    @Reference
    private ResourceResolverFactory resourceResolverFactory;

    private String cron;
    private String rootPath;
    private boolean enabled;

    private final String schedulerName = "SimplePageListingScheduler";

    @Activate
    @Modified
    protected void activate(SimpleSchedulerConfig config) {
        enabled = config.enabled();
        cron = config.scheduler_expression();
        rootPath = config.rootPath();

        if (enabled) {
            ScheduleOptions options = scheduler.EXPR(cron);
            options.name(schedulerName);
            options.canRunConcurrently(false);
            scheduler.schedule(this, options);
            LOG.info("Scheduler Started with CRON: {}", cron);
        } else {
            scheduler.unschedule(schedulerName);
            LOG.info("Scheduler Disabled");
        }
    }

    @Deactivate
    protected void deactivate() {
        scheduler.unschedule(schedulerName);
        LOG.info("Scheduler Stopped");
    }

    @Override
    public void run() {
        LOG.info("Scheduler Running For Path: {}", rootPath);

        Map<String, Object> param = new HashMap<String, Object>();
        param.put(ResourceResolverFactory.SUBSERVICE, SYSTEM_USER);

        try (ResourceResolver resolver = resourceResolverFactory.getServiceResourceResolver(param)) {

            PageManager pageManager = resolver.adaptTo(PageManager.class);
            if (pageManager == null) {
                LOG.warn("PageManager is null");
                return;
            }

            Page root = pageManager.getPage(rootPath);
            if (root == null) {
                LOG.warn("Path not found: {}", rootPath);
                return;
            }

            JSONArray jsonArray = new JSONArray();

            // Add root page
            jsonArray.put(toJson(root));

            // Add all child pages (deep)
            Iterator<Page> pages = root.listChildren(null, true);
            while (pages.hasNext()) {
                jsonArray.put(toJson(pages.next()));
            }

            LOG.info("Page JSON Output:\n{}", jsonArray.toString(2));

            // Write JSON to DAM as an asset
            writeJsonToDam(resolver, jsonArray);

        } catch (Exception e) {
            LOG.error("Error in Scheduler Execution", e);
        }
    }

    private JSONObject toJson(Page page) {
        JSONObject obj = new JSONObject();
        obj.put("title", page.getTitle() != null ? page.getTitle() : page.getName());
        obj.put("path", page.getPath());
        return obj;
    }

    /**
     * Writes the JSON array to /content/dam/AEMasAcloudService/page-list.json
     */
    private void writeJsonToDam(ResourceResolver resolver, JSONArray jsonArray) {
        String folderPath = "/content/dam/AEMasAcloudService";
        String assetPath = folderPath + "/page-list.json";

        try {
            // Ensure DAM root exists
            Resource damRoot = resolver.getResource("/content/dam");
            if (damRoot == null) {
                LOG.error("/content/dam does not exist. Cannot write asset.");
                return;
            }

            // Ensure folder exists
            Resource folderResource = resolver.getResource(folderPath);
            if (folderResource == null) {
                Map<String, Object> folderProps = new HashMap<String, Object>();
                folderProps.put("jcr:primaryType", "sling:Folder");
                folderResource = resolver.create(damRoot, "AEMasAcloudService", folderProps);
                LOG.info("Created DAM folder at: {}", folderPath);
            }

            // Get AssetManager
            AssetManager assetManager = resolver.adaptTo(AssetManager.class);
            if (assetManager == null) {
                LOG.error("AssetManager is null. Unable to create or update JSON asset.");
                return;
            }

            // Build InputStream from JSON
            ByteArrayInputStream inputStream =
                    new ByteArrayInputStream(jsonArray.toString().getBytes(StandardCharsets.UTF_8));

            // wrap in Binary
            BinaryImpl binary = new BinaryImpl(inputStream);

            // Create or update asset
            assetManager.createOrUpdateAsset(
                    assetPath,
                    binary,
                    "application/json",
                    true
            );

            resolver.commit();
            LOG.info("JSON asset created/updated at: {}", assetPath);

        } catch (Exception e) {
            LOG.error("Error while writing JSON to DAM", e);
        }
    }
}
