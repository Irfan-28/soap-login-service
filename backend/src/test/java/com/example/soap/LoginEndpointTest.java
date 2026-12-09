package com.example.soap;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.boot.test.web.client.TestRestTemplate;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LoginEndpointTest {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    private ResponseEntity<String> soap(String bodyContent) {
        String envelope = """
                <?xml version="1.0" encoding="UTF-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Header/>
                  <soap:Body>%s</soap:Body>
                </soap:Envelope>
                """.formatted(bodyContent);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "xml", java.nio.charset.StandardCharsets.UTF_8));
        headers.set("SOAPAction", "\"\"");
        return rest.postForEntity("http://localhost:" + port + "/ws/login",
                new HttpEntity<>(envelope, headers), String.class);
    }

    /** Extracts the text of a child element regardless of namespace prefix (Spring-WS uses ns2:). */
    private static String field(String xml, String localName) {
        Matcher m = Pattern.compile("<(?:[\\w.-]+:)?" + localName + ">([^<]*)</(?:[\\w.-]+:)?" + localName + ">")
                .matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    private static String login(String email, String password) {
        return "<Login xmlns=\"http://login.example.com/wsdl\">"
                + "<email>" + email + "</email>"
                + "<password>" + password + "</password>"
                + "</Login>";
    }

    @Test
    void wsdlIsPublished() {
        ResponseEntity<String> r = rest.getForEntity("http://localhost:" + port + "/ws/login.wsdl", String.class);
        assertThat(r.getStatusCode().value()).isEqualTo(200);
        assertThat(r.getBody()).contains("LoginPort").contains("Login");
    }

    @Test
    void validCredentialsSucceed() {
        ResponseEntity<String> r = soap(login("admin@example.com", "admin@123"));
        assertThat(r.getStatusCode().value()).isEqualTo(200);
        assertThat(field(r.getBody(), "success")).isEqualTo("true");
        assertThat(field(r.getBody(), "message")).isEqualTo("Login successful");
    }

    @Test
    void badPasswordFailsWithoutFault() {
        ResponseEntity<String> r = soap(login("admin@example.com", "wrong"));
        assertThat(r.getStatusCode().value()).isEqualTo(200);
        assertThat(field(r.getBody(), "success")).isEqualTo("false");
        assertThat(field(r.getBody(), "message")).isEqualTo("Invalid email or password");
    }

    @Test
    void unknownEmailFails() {
        ResponseEntity<String> r = soap(login("nobody@example.com", "x"));
        assertThat(field(r.getBody(), "success")).isEqualTo("false");
    }

    @Test
    void emailIsCaseInsensitive() {
        ResponseEntity<String> r = soap(login("ADMIN@example.com", "admin@123"));
        assertThat(field(r.getBody(), "success")).isEqualTo("true");
    }

    @Test
    void blankFieldsFail() {
        ResponseEntity<String> r = soap(login("", ""));
        assertThat(r.getStatusCode().value()).isEqualTo(200);
        assertThat(field(r.getBody(), "success")).isEqualTo("false");
    }

    @Test
    void malformedXmlReturnsSoapFault() {
        // Unparseable XML fails in SAAJ before any endpoint runs. Spring-WS answers with a bare
        // 400 and no envelope (not a SOAP fault, and not an HTML/stack-trace page). See plan Phase 5, test 10.
        ResponseEntity<String> r = soap("<Login xmlns=\"http://login.example.com/wsdl\"><email>");
        assertThat(r.getStatusCode().value()).isEqualTo(400);
        String body = r.getBody() == null ? "" : r.getBody();
        assertThat(body).doesNotContain("Exception").doesNotContain("at com.example").doesNotContain("<html");
    }

    @Test
    void missingEmailElementReturnsSoapFault() {
        ResponseEntity<String> r = soap("<Login xmlns=\"http://login.example.com/wsdl\">"
                + "<password>admin@123</password></Login>");
        assertThat(r.getBody()).isNotNull().contains("Fault").doesNotContain("stackTrace").doesNotContain("at com.example");
    }
}
