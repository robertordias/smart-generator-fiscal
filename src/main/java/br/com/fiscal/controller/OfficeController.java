package br.com.fiscal.controller;

import static br.com.fiscal.dto.mapper.DtoMapper.toResponse;

import br.com.fiscal.dto.response.OfficeDashboardResponse;
import br.com.fiscal.dto.response.XmlExportSummaryResponse;
import br.com.fiscal.model.AuthModels;
import br.com.fiscal.service.OfficeService;

import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.*;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.*;

@RestController
@RequestMapping("/api/office")
public class OfficeController {
    private final OfficeService service;

    public OfficeController(OfficeService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public OfficeDashboardResponse dashboard(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam(required = false) UUID issuerId,
            @RequestParam LocalDate referenceDate,
            @RequestParam(defaultValue = "PRODUCAO") String environment) {
        return toResponse(service.dashboard(a, issuerId, referenceDate, environment));
    }

    @GetMapping("/xml/summary")
    public XmlExportSummaryResponse summary(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam(required = false) UUID issuerId,
            @RequestParam String environment,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to) {
        return toResponse(service.summary(a, issuerId, environment, from, to));
    }

    @GetMapping("/xml/export")
    public ResponseEntity<byte[]> export(
            @AuthenticationPrincipal AuthModels.Account a,
            @RequestParam(required = false) UUID issuerId,
            @RequestParam String environment,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to)
            throws IOException {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"xml-"
                                + environment.toLowerCase(Locale.ROOT)
                                + "-"
                                + from
                                + "-"
                                + to
                                + ".zip\"")
                .body(service.export(a, issuerId, environment, from, to));
    }
}
