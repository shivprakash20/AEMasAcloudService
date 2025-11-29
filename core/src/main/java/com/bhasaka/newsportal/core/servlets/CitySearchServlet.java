package com.bhasaka.newsportal.core.servlets;

import com.bhasaka.newsportal.core.config.SolrConfig;
import com.bhasaka.newsportal.core.services.SolrService;
import org.apache.sling.api.servlets.SlingSafeMethodsServlet;
import org.apache.sling.api.servlets.HttpConstants;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.Designate;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;

import javax.json.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URL;

@Component(
    service = javax.servlet.Servlet.class,
    property = {
        "sling.servlet.paths=/bin/searchcities",
        "sling.servlet.methods=" + HttpConstants.METHOD_GET
    }
)
@Designate(ocd = SolrConfig.class)
public class CitySearchServlet extends SlingSafeMethodsServlet {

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
            String solrUrl = solrService.getCitiesBaseUrl()+ "/select?q=city_name:*" + query + "*&wt=json";
            URL url = new URL(solrUrl);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) {
                sb.append(line);
            }
            in.close();

            JsonObject solrResponse = Json.createReader(new StringReader(sb.toString())).readObject();
            JsonArray docs = solrResponse.getJsonObject("response").getJsonArray("docs");

            JsonArrayBuilder predictions = Json.createArrayBuilder();

            for (JsonValue docVal : docs) {
                JsonObject doc = docVal.asJsonObject();

                String id = doc.getString("id", "");
                String mainText = doc.containsKey("city_name") ? doc.getJsonArray("city_name").getString(0) : "";
                String description = doc.containsKey("display_name") ? doc.getJsonArray("display_name").getString(0) : "";
                String state = doc.containsKey("state") ? doc.getJsonArray("state").getString(0) : "";
                double latitude = doc.containsKey("latitude") ? doc.getJsonArray("latitude").getJsonNumber(0).doubleValue() : 0.0;
                double longitude = doc.containsKey("longitude") ? doc.getJsonArray("longitude").getJsonNumber(0).doubleValue() : 0.0;

                JsonObject prediction = Json.createObjectBuilder()
                    .add("id", id)
                    .add("main_text", mainText)
                    .add("description", description)
                    .add("state", state)
                    .add("latitude", latitude)
                    .add("longitude", longitude)
                    .build();

                predictions.add(prediction);
            }

            JsonObject result = Json.createObjectBuilder()
                .add("success", true)
                .add("predictions", predictions)
                .build();

            response.getWriter().write(result.toString());

        } catch (Exception e) {
            response.setStatus(500);
            response.getWriter().write("{\"success\": false, \"error\": \"" + e.getMessage() + "\"}");
        }
    }
}
