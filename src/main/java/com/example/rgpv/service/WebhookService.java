package com.example.rgpv.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.HashMap;

@Service
public class WebhookService {

    @Value("${app.name}")
    private String name;

    @Value("${app.regNo}")
    private String regNo;

    @Value("${app.email}")
    private String email;

    private final RestTemplate rt = new RestTemplate();

    public void process() {
        try {
            String generateUrl = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

            Map<String, String> body = new HashMap<>();
            body.put("name", name);
            body.put("regNo", regNo);
            body.put("email", email);

            System.out.println("→ Sending generateWebhook request...");
            ResponseEntity<Map> response = rt.postForEntity(generateUrl, body, Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map resp = response.getBody();
                String webhook = (String) resp.get("webhook");
                String accessToken = (String) resp.get("accessToken");

                System.out.println("Webhook: " + webhook);
                System.out.println("AccessToken: " + (accessToken != null ? "[RECEIVED]" : "[MISSING]"));

                String finalQuery = buildFinalQueryByRegNo(regNo);
                System.out.println("Final SQL Query to submit:\n" + finalQuery);

                // prepare request
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setBearerAuth(accessToken == null ? "" : accessToken);

                Map<String, String> submitBody = new HashMap<>();
                submitBody.put("finalQuery", finalQuery);

                HttpEntity<Map<String, String>> request = new HttpEntity<>(submitBody, headers);

                System.out.println("→ Submitting finalQuery to webhook...");
                ResponseEntity<String> submitResp = rt.postForEntity(webhook, request, String.class);
                System.out.println("Submission status: " + submitResp.getStatusCode());
                System.out.println("Submission response: " + submitResp.getBody());
            } else {
                System.err.println("Generate webhook failed: " + response.getStatusCode());
            }
        } catch (Exception ex) {
            System.err.println("Error in process(): " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private String buildFinalQueryByRegNo(String regNo) {
        // extract last two digits numeric; fallback to odd
        int lastNum = -1;
        try {
            String digits = regNo.replaceAll("\\D+", "");
            if (digits.length() >= 2) {
                lastNum = Integer.parseInt(digits.substring(digits.length()-2));
            } else if (!digits.isEmpty()) {
                lastNum = Integer.parseInt(digits);
            }
        } catch (Exception e) { lastNum = -1; }

        boolean odd = (lastNum < 0) ? true : (lastNum % 2 == 1);

        if (odd) {
            // Question 1: highest salary not on 1st
            return "SELECT p.AMOUNT AS SALARY, CONCAT(e.FIRST_NAME,' ',e.LAST_NAME) AS NAME, "
                 + "TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE, d.DEPARTMENT_NAME "
                 + "FROM PAYMENTS p JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID "
                 + "JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID "
                 + "WHERE DAY(p.PAYMENT_TIME) <> 1 ORDER BY p.AMOUNT DESC LIMIT 1;";
        } else {
            // Question 2: younger employees count per employee
            return "SELECT e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME, "
                 + "(SELECT COUNT(*) FROM EMPLOYEE e2 WHERE e2.DEPARTMENT = e1.DEPARTMENT AND e2.DOB > e1.DOB) AS YOUNGER_EMPLOYEES_COUNT "
                 + "FROM EMPLOYEE e1 JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID ORDER BY e1.EMP_ID DESC;";
        }
    }
}
