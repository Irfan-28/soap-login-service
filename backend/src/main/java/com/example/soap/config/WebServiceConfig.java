package com.example.soap.config;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.SimpleWsdl11Definition;

/**
 * Exposes the Login SOAP endpoint at /ws/login and its WSDL at /ws/login.wsdl.
 * The WSDL is hand-written (wsdl/login.wsdl) so the Login operation has both
 * input and output messages; the auto-generated one only had the output.
 */
@EnableWs
@Configuration
public class WebServiceConfig {

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    /** Bean name "login" determines the WSDL file name: /ws/login.wsdl. */
    @Bean(name = "login")
    public SimpleWsdl11Definition login() {
        return new SimpleWsdl11Definition(new ClassPathResource("wsdl/login.wsdl"));
    }
}
