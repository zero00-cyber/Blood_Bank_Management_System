package in.saksham.bloodbank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class SakshamBloodBankApplication {

    public static void main(String[] args) {
        SpringApplication.run(SakshamBloodBankApplication.class, args);
    }
}
