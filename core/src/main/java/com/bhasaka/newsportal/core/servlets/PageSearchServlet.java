package com.bhasaka.newsportal.core.servlets;

import com.bhasaka.newsportal.core.config.SolrConfig;
import com.bhasaka.newsportal.core.services.SolrService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingSafeMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.Designate;

import javax.json.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component(
        service = javax.servlet.Servlet.class, property = {
        "sling.servlet.paths=/bin/searchpages",
        "sling.servlet.methods=" + HttpConstants.METHOD_GET})
@Designate(ocd = SolrConfig.class)
public class PageSearchServlet extends SlingSafeMethodsServlet {

    @Reference
    private SolrService solrService;

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response) throws IOException {

        String query = request.getParameter("query");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        if (query == null || query.isEmpty()) {
            response.getWriter().write("{\"success\": false, \"error\": \"Query parameter is missing.\"}");
            return;
        }

        try {
            String solrExpression = getSolrExpression(query);

            String encodedSolrExpression = URLEncoder.encode(solrExpression, StandardCharsets.UTF_8.toString());

            String solrUrl = solrService.getPageBaseUrl() + "/select?q=" + encodedSolrExpression + "&wt=json";

            URL url = new URL(solrUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            BufferedReader br = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder resultBuffer = new StringBuilder();
            String line;

            while ((line = br.readLine()) != null) {
                resultBuffer.append(line);
            }
            br.close();

            JsonObject solrJson = Json.createReader(new StringReader(resultBuffer.toString())).readObject();
            JsonArray docs = solrJson.getJsonObject("response").getJsonArray("docs");
            JsonArrayBuilder results = Json.createArrayBuilder();

            for (JsonValue docVal : docs) {
                JsonObject doc = docVal.asJsonObject();

                String id = doc.getString("id");
                String pagePath = doc.containsKey("page_path") ? doc.getJsonArray("page_path").getString(0) : "";
                String pageTitle = doc.containsKey("page_title") ? doc.getJsonArray("page_title").getString(0) : "";
                String pageName = doc.containsKey("page_name") ? doc.getJsonArray("page_name").getString(0) : "";
                JsonObject entry = Json.createObjectBuilder().add("id", id).add("page_path", pagePath).add("page_title", pageTitle).add("page_name", pageName).build();

                results.add(entry);
            }

            JsonObject finalResponse = Json.createObjectBuilder().add("success", true).add("results", results).build();

            response.getWriter().write(finalResponse.toString());

        } catch (Exception ex) {
            response.setStatus(500);
            response.getWriter().write("{\"success\": false, \"error\": \"" + ex.getMessage() + "\"}");
        }
    }

    private static String getSolrExpression(String query) {
        String trimmedQuery = query.trim();
        String safeQuery = trimmedQuery.replace("\"", "\\\"");

        String solrExpression;

        if (safeQuery.length() <= 3) {
            solrExpression = "(page_title:" + safeQuery + "* OR page_name:" + safeQuery + "*)";
        } else {
            String phrase = safeQuery.replaceAll("[^A-Za-z0-9]+", " ").trim();
            solrExpression = "(page_title:\"" + phrase + "\" OR page_name:\"" + phrase + "\")";
        }
        return solrExpression;
    }
}