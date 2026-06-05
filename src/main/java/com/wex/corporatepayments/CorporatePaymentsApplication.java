package com.wex.corporatepayments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CorporatePaymentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(CorporatePaymentsApplication.class, args);
    }
}
