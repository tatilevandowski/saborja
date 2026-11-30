package br.com.saborja;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/** A autenticação é feita por JWT (SecurityConfig); o usuário em memória padrão do Spring é desativado. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class SaborjaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SaborjaApplication.class, args);
    }
}
