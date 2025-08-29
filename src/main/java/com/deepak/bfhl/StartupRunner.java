package com.deepak.bfhl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class StartupRunner {

    @Value("${bfh.name}")    private String name;
    @Value("${bfh.regNo}")   private String regNo;
    @Value("${bfh.email}")   private String email;

    @Value("${bfh.baseUrl}")           private String baseUrl;
    @Value("${bfh.generatePath}")      private String generatePath;
    @Value("${bfh.fallbackSubmitUrl}") private String fallbackSubmitUrl;

    private final RestTemplate rest = new RestTemplate();

    @Bean
    ApplicationRunner runOnStartup() {
        return args -> {
            // 1) Generate webhook + token
            String generateUrl = baseUrl + generatePath;

            Map<String, Object> payload = new HashMap<>();
            payload.put("name", name);
            payload.put("regNo", regNo);
            payload.put("email", email);

            HttpHeaders genHeaders = new HttpHeaders();
            genHeaders.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> genReq = new HttpEntity<>(payload, genHeaders);
            ResponseEntity<GenerateResp> genResp = rest.postForEntity(generateUrl, genReq, GenerateResp.class);

            if (!genResp.getStatusCode().is2xxSuccessful() || genResp.getBody() == null) {
                throw new IllegalStateException("Failed to generate webhook/token. HTTP=" + genResp.getStatusCode());
            }

            String webhook = genResp.getBody().webhook != null ? genResp.getBody().webhook : fallbackSubmitUrl;
            String accessToken = genResp.getBody().accessToken;

            // 2) Decide which SQL to send (last two digits odd → Question 1)
            int lastTwo = Integer.parseInt(regNo.replaceAll("\\D", ""));
            lastTwo = lastTwo % 100;
            boolean odd = (lastTwo % 2) == 1;

            String finalQuery;
            if (odd) {
                finalQuery = SqlFactory.q1MySql(); // Question 1 (your case)
            } else {
                throw new IllegalStateException("This regNo expects Question 2, but this app is set for Q1.");
            }

            // 3) Submit the final SQL to webhook with JWT in Authorization header
            Map<String, Object> submit = new HashMap<>();
            submit.put("finalQuery", finalQuery);

            HttpHeaders subHeaders = new HttpHeaders();
            subHeaders.setContentType(MediaType.APPLICATION_JSON);
            // The PDF says use the JWT directly in Authorization header (no 'Bearer ' prefix).
            subHeaders.set("Authorization", accessToken);

            HttpEntity<Map<String, Object>> subReq = new HttpEntity<>(submit, subHeaders);
            ResponseEntity<String> subResp = rest.postForEntity(webhook, subReq, String.class);

            System.out.println("Submission HTTP status: " + subResp.getStatusCode());
            System.out.println("Submission response body: " + subResp.getBody());
        };
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GenerateResp {
        @JsonProperty("webhook")
        public String webhook;

        @JsonProperty("accessToken")
        public String accessToken;
    }
}
