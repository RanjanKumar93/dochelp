package com.ranjan.dochelp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class DochelpApplication {

	public static void main(String[] args) {
		SpringApplication.run(DochelpApplication.class, args);
	}

}
