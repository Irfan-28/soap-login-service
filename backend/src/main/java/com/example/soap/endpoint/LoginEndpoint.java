package com.example.soap.endpoint;

import com.example.soap.generated.Login;
import com.example.soap.generated.LoginResponse;
import com.example.soap.service.CredentialStore;
import org.springframework.stereotype.Component;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
@Component
public class LoginEndpoint {

    static final String NAMESPACE = "http://login.example.com/wsdl";

    private static final String SUCCESS_MESSAGE = "Login successful";
    private static final String FAILURE_MESSAGE = "Invalid email or password";

    private final CredentialStore credentialStore;

    public LoginEndpoint(CredentialStore credentialStore) {
        this.credentialStore = credentialStore;
    }

    /**
     * Business failures (wrong password, unknown email, blank fields) return success=false
     * in a normal response. A missing <email> or <password> element is a malformed request
     * and raises a SOAP fault (see MalformedRequestException).
     */
    @PayloadRoot(namespace = NAMESPACE, localPart = "Login")
    @ResponsePayload
    public LoginResponse login(@RequestPayload Login request) {
        if (request.getEmail() == null || request.getPassword() == null) {
            throw new MalformedRequestException("Login requires both <email> and <password> elements");
        }

        boolean ok = credentialStore.isValid(request.getEmail(), request.getPassword());

        LoginResponse response = new LoginResponse();
        response.setSuccess(ok);
        response.setMessage(ok ? SUCCESS_MESSAGE : FAILURE_MESSAGE);
        return response;
    }
}
