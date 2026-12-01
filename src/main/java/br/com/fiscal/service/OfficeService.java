package br.com.fiscal.service;

import static br.com.fiscal.model.OfficeModels.*;

import br.com.fiscal.domain.AccessPolicy;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.repository.OfficeRepository;

import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.zip.*;

@Service
public class OfficeService {
    private final OfficeRepository repository;
    private final IssuerService issuerService;
    private static final int MAX_DOCUMENTS = 500, MAX_XML_BYTES = 50 * 1024 * 1024;

    public OfficeService(OfficeRepository repository, IssuerService issuerService) {
        this.repository = repository;
        this.issuerService = issuerService;
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static void environment(String env) {
        if (!Set.of("PRODUCAO", "HOMOLOGACAO").contains(env))
            throw bad("Escolha produção ou homologação");
    }

    private UUID scope(AuthModels.Account a, UUID issuerId) {
        if (issuerId != null) {
            issuerService.issuer(a, issuerId, false);
            return issuerId;
        }
        return a.issuer();
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:read')")
    public Overview dashboard(
            AuthModels.Account a, UUID issuerId, LocalDate referenceDate, String environment) {
        if (referenceDate.getYear() < 2000 || referenceDate.getYear() > 2100)
            throw bad("Data de referência inválida");
        environment(environment);
        return repository.dashboard(a.tenant(), scope(a, issuerId), referenceDate, environment);
    }

    private void validateAccounting(
            AuthModels.Account a, String env, LocalDate from, LocalDate to) {
        AccessPolicy.requireManager(a);
        environment(env);
        if (from == null
                || to == null
                || from.isAfter(to)
                || java.time.temporal.ChronoUnit.DAYS.between(from, to) > 366)
            throw bad("Escolha um período de competência de até 367 dias");
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:download')")
    public ExportSummary summary(
            AuthModels.Account a, UUID issuerId, String environment, LocalDate from, LocalDate to) {
        validateAccounting(a, environment, from, to);
        return repository.summary(a.tenant(), scope(a, issuerId), environment, from, to);
    }

    @org.springframework.security.access.prepost.PreAuthorize(
            "@permissions.allowed(#a, 'fiscal:download')")
    @Transactional(readOnly = true)
    public byte[] export(
            AuthModels.Account a, UUID issuerId, String environment, LocalDate from, LocalDate to)
            throws IOException {
        var summary = summary(a, issuerId, environment, from, to);
        UUID selected = scope(a, issuerId);
        if (summary.documents() == 0)
            throw bad("Não há XMLs oficiais para os filtros selecionados");
        if (summary.documents() > MAX_DOCUMENTS)
            throw bad("Mais de 500 documentos: reduza o período ou selecione uma empresa");
        var output = new ByteArrayOutputStream();
        var manifest =
                new StringBuilder(
                        "arquivo;cnpj;competencia;numero;ambiente;situacao;valor;sha256\r\n");
        int[] bytes = {0}, count = {0};
        try (var zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            repository.forEachXml(
                    a.tenant(),
                    selected,
                    environment,
                    from,
                    to,
                    row -> {
                        if (++count[0] > MAX_DOCUMENTS)
                            throw bad("Mais de 500 documentos: reduza o período");
                        String prefix = row.cnpj() + "/" + row.competence() + "/nfse-" + row.id();
                        for (String column : List.of("official_xml", "cancel_event")) {
                            String xml =
                                    column.equals("official_xml")
                                            ? row.officialXml()
                                            : row.cancelEvent();
                            if (xml == null) continue;
                            byte[] content = xml.getBytes(StandardCharsets.UTF_8);
                            bytes[0] += content.length;
                            if (bytes[0] > MAX_XML_BYTES)
                                throw bad("Os XMLs excedem 50 MB: reduza o período");
                            String file =
                                    prefix
                                            + (column.equals("cancel_event")
                                                    ? "-cancelamento.xml"
                                                    : ".xml");
                            try {
                                zip.putNextEntry(new ZipEntry(file));
                                zip.write(content);
                                zip.closeEntry();
                                String hash =
                                        HexFormat.of()
                                                .formatHex(
                                                        java.security.MessageDigest.getInstance(
                                                                        "SHA-256")
                                                                .digest(content));
                                manifest.append(
                                                String.join(
                                                        ";",
                                                        List.of(
                                                                file,
                                                                row.cnpj(),
                                                                row.competence().toString(),
                                                                safeCsv(row.officialNumber()),
                                                                row.environment(),
                                                                row.status(),
                                                                row.amount().toPlainString(),
                                                                hash)))
                                        .append("\r\n");
                            } catch (IOException | java.security.NoSuchAlgorithmException ex) {
                                throw new IllegalStateException("Falha ao gerar pacote XML", ex);
                            }
                        }
                    });
            zip.putNextEntry(new ZipEntry("manifesto.csv"));
            zip.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return output.toByteArray();
    }

    private static String safeCsv(String value) {
        if (value == null) return "";
        if (value.matches("^[=+@-].*")) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
