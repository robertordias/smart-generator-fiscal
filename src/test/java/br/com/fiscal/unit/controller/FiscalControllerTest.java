package br.com.fiscal.unit.controller;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.fiscal.controller.FiscalController;
import br.com.fiscal.controller.FiscalExceptionHandler;
import br.com.fiscal.model.FiscalModels.IssuerInput;
import br.com.fiscal.service.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.*;
import org.springframework.web.server.ResponseStatusException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class FiscalControllerTest {
    @Mock IssuerService issuers;
    @Mock RecipientService recipients;
    @Mock FiscalDefaultsService policies;
    @Mock DraftService drafts;
    @InjectMocks FiscalController controller;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        // Standalone MVC: exercises HTTP binding/validation, not Spring Boot or security filters.
        mvc =
                MockMvcBuilders.standaloneSetup(controller)
                        .setControllerAdvice(new FiscalExceptionHandler())
                        .setCustomArgumentResolvers(
                                new HandlerMethodArgumentResolver() {
                                    @Override
                                    public boolean supportsParameter(MethodParameter parameter) {
                                        return parameter.hasParameterAnnotation(
                                                AuthenticationPrincipal.class);
                                    }

                                    @Override
                                    public Object resolveArgument(
                                            MethodParameter parameter,
                                            ModelAndViewContainer container,
                                            NativeWebRequest request,
                                            org.springframework.web.bind.support
                                                            .WebDataBinderFactory
                                                    binder) {
                                        return manager();
                                    }
                                })
                        .build();
    }

    @Test
    void validRequestIsMappedToTheServiceAndResponseDto() throws Exception {
        var input = new IssuerInput("11222333000181", "Empresa", "3550308");
        when(issuers.createIssuer(manager(), input)).thenReturn(issuer());
        mvc.perform(
                        post("/api/issuers")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"cnpj\":\"11222333000181\",\"name\":\"Empresa\",\"municipality\":\"3550308\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ISSUER.toString()))
                .andExpect(jsonPath("$.cnpj").value("11222333000181"))
                .andExpect(jsonPath("$.municipality").value("3550308"));
        verify(issuers).createIssuer(manager(), input);
    }

    @Test
    void invalidDtoReturnsFieldErrorsWithoutCallingAnyService() throws Exception {
        mvc.perform(
                        post("/api/issuers")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"cnpj\":\"invalid\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Revise os campos informados"))
                .andExpect(jsonPath("$.fields.cnpj").exists())
                .andExpect(jsonPath("$.fields.name").exists());
        verifyNoInteractions(issuers, recipients, policies, drafts);
    }

    @Test
    void persistenceConflictIsTranslatedWithoutExposingSql() throws Exception {
        when(issuers.createIssuer(any(), any()))
                .thenThrow(
                        new DataIntegrityViolationException("private SQL and constraint details"));
        mvc.perform(
                        post("/api/issuers")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"cnpj\":\"11222333000181\",\"name\":\"Empresa\",\"municipality\":\"3550308\"}"))
                .andExpect(status().isConflict())
                .andExpect(
                        jsonPath("$.error")
                                .value(
                                        "Cadastro, vigência ou chave já existente; consulte o"
                                                + " recurso antes de tentar novamente"))
                .andExpect(jsonPath("$.fields").doesNotExist());
    }

    @Test
    void missingDraftPreservesTheServiceNotFoundStatus() throws Exception {
        when(drafts.getDraft(manager(), ISSUER))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/api/drafts/" + ISSUER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Recurso não encontrado ou indisponível"));
    }
}
