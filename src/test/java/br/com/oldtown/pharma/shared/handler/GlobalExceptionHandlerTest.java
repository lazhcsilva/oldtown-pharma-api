package br.com.oldtown.pharma.shared.handler;

import br.com.oldtown.pharma.shared.exception.InvalidPriceException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/v1/products/1");

    @Test
    void shouldReportInvalidPrice() {
        var response = handler.handleBadRequest(new InvalidPriceException("Invalid price"), request);
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().message()).isEqualTo("Invalid price");
    }

    @Test
    void shouldIncludeConstraintPathAndMessage() {
        record Input(@NotBlank(message = "Required") String name) {}
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(new Input(""));
            var response = handler.handleConstraintViolation(new ConstraintViolationException(violations), request);
            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody().details()).containsExactly("name: Required");
        }
    }

    @Test
    void shouldHideInternalErrorDetails() {
        var response = handler.handleGenericException(new IllegalStateException("internal detail"), request);
        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().message()).isEqualTo("An unexpected internal error occurred.");
        assertThat(response.getBody().path()).isEqualTo(request.getRequestURI());
    }

    @Test
    void shouldHideDatabaseDetailsOnIntegrityConflict() {
        var response = handler.handleIntegrityConflict(new DataIntegrityViolationException("SQL detail"), request);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().message()).isEqualTo("Operation conflicts with existing records or relationships.");
    }

    @Test
    void shouldSuggestReloadOnConcurrentUpdate() {
        var response = handler.handleConcurrentUpdate(new OptimisticLockingFailureException("stale"), request);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().message()).contains("Reload");
    }
}
