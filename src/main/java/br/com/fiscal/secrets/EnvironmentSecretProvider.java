package br.com.fiscal.secrets;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.file.*;

@Component
public class EnvironmentSecretProvider implements SecretProvider {
    private final Environment env;

    public EnvironmentSecretProvider(Environment env) {
        this.env = env;
    }

    public String required(String name) {
        String file = env.getProperty(name + "_FILE", "");
        try {
            if (!file.isBlank()) {
                Path path = Path.of(file);
                if (!Files.isRegularFile(path) || Files.size(path) > 16384)
                    throw new IllegalArgumentException();
                String value = Files.readString(path).strip();
                if (value.isBlank()) throw new IllegalArgumentException();
                return value;
            }
            String value = env.getProperty(name, "");
            if (value.isBlank()) throw new IllegalArgumentException();
            return value;
        } catch (Exception ex) {
            throw new IllegalStateException("Segredo obrigatório indisponível: " + name);
        }
    }
}
