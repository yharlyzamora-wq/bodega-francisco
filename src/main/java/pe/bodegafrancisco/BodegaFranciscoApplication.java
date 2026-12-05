package pe.bodegafrancisco;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Punto de entrada de la aplicación web de Bodega Francisco. */
@SpringBootApplication
@EnableScheduling
public class BodegaFranciscoApplication {

    public static void main(String[] args) {
        SpringApplication.run(BodegaFranciscoApplication.class, args);
    }
}