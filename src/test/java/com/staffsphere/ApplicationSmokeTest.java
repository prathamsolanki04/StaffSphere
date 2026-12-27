package com.staffsphere;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

/**
 * Exercises the real embedded Tomcat server (not just MockMvc) so that
 * static welcome-page forwarding and JSON over HTTP are both verified.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApplicationSmokeTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void frontendAndApiWorkOverRealHttp() throws Exception {
        ResponseEntity<String> home = restTemplate.getForEntity("/", String.class);
        assertThat(home.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(home.getBody()).contains("StaffSphere", "css/style.css", "js/app.js");

        assertThat(restTemplate.getForEntity("/css/style.css", String.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(restTemplate.getForEntity("/js/app.js", String.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String payload = "{\"firstName\":\"Maya\",\"lastName\":\"Kapoor\"," +
                "\"email\":\"maya.kapoor@example.com\",\"phone\":\"+1 555 010 9999\"," +
                "\"department\":\"Design\",\"designation\":\"UX Designer\"," +
                "\"salary\":72000.00,\"joiningDate\":\"2026-03-01\"}";

        ResponseEntity<String> created = restTemplate.postForEntity(
                "/api/employees", new HttpEntity<>(payload, headers), String.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        JsonNode body = objectMapper.readTree(created.getBody());
        int id = body.get("id").asInt();
        assertThat(body.get("firstName").asText()).isEqualTo("Maya");

        ResponseEntity<String> search = restTemplate.getForEntity(
                "/api/employees?keyword=maya&department=Design", String.class);
        assertThat(search.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(search.getBody()).size()).isEqualTo(1);

        ResponseEntity<Void> deleted = restTemplate.exchange(
                "/api/employees/" + id, HttpMethod.DELETE, HttpEntity.EMPTY, Void.class);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }
}
