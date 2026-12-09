package com.example.soap.endpoint;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/**
 * Raised for protocol-level problems (e.g. missing required elements).
 * Mapped to a SOAP Client fault with a plain message and no stack trace.
 */
@SoapFault(faultCode = FaultCode.CLIENT)
public class MalformedRequestException extends RuntimeException {

    public MalformedRequestException(String message) {
        super(message);
    }
}
