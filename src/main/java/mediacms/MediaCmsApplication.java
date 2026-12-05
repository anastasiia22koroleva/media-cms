package mediacms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MediaCmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(MediaCmsApplication.class, args);
    }
}
