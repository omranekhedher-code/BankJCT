package com.bankjct;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {
        "com.bankjct",
        "application",
        "auth",
        "banking",
        "db",
        "exceptions",
        "operations"
})
public class Application {

    public static void main(String[] args) {

        System.setProperty("bankjct.data.dir", "./data");

        SpringApplication.run(Application.class, args);
    }
}
