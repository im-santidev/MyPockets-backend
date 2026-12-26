package io.github.imsantidev.mypockets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MypocketsApplication {

	public static void main(String[] args) {
		SpringApplication.run(MypocketsApplication.class, args);
	}

}
