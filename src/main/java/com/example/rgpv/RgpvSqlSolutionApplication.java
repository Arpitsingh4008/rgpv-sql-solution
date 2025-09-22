package com.example.rgpv;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.example.rgpv.service.WebhookService;

@SpringBootApplication
public class RgpvSqlSolutionApplication implements CommandLineRunner {

    private final WebhookService webhookService;

    public RgpvSqlSolutionApplication(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    public static void main(String[] args) {
        SpringApplication.run(RgpvSqlSolutionApplication.class, args);
    }

    @Override
    public void run(String... args) {
        webhookService.process();
        // App will keep running; press Ctrl+C to stop once you see completion logs.
    }
}
