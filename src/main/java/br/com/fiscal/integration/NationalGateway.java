package br.com.fiscal.integration;

import br.com.fiscal.model.CertificateModels;

import com.fasterxml.jackson.databind.JsonNode;

public interface NationalGateway {
    public record Reply(int status, JsonNode body) {
        @Override
        public String toString() {
            return "FiscalReply[status=" + status + ", payload=PROTECTED]";
        }
    }

    public Reply exchange(
            String environment,
            String method,
            String path,
            String payload,
            CertificateModels.Material material)
            throws Exception;
}
