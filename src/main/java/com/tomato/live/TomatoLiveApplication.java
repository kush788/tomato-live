package com.tomato.live;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableScheduling
@SpringBootApplication
public class TomatoLiveApplication {

	public static void main(String[] args) {
		SpringApplication.run(TomatoLiveApplication.class, args);
	}

}
