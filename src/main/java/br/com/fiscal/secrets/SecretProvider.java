package br.com.fiscal.secrets;

/** Port for environment/file providers or a future self-hosted/cloud secret store. */
public interface SecretProvider {
    String required(String name);
}
