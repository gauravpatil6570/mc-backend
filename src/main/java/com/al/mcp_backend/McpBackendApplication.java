package com.al.mcp_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class McpBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(McpBackendApplication.class, args);
	}

}
