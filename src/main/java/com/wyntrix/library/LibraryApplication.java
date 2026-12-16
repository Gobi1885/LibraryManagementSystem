package com.wyntrix.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Web entry point. Spring Boot starts the embedded Tomcat server, wires the
 * service layer and serves the front end from the static resources folder.
 */
@SpringBootApplication
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }
}
