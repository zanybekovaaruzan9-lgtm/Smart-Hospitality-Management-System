
package main;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(
        scanBasePackages = {
                "main",
                "controller",
                "service",
                "database",
                "factory",
                "model",
                "adapter",
                "builder",
                "observer",
                "singleton",
                "strategy",
                "template"
        }
)
public class SHMSApplication {

    public static void main(String[] args) {
        SpringApplication.run(SHMSApplication.class, args);
    }
}

