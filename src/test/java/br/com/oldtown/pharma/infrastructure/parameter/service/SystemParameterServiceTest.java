package br.com.oldtown.pharma.infrastructure.parameter.service;

import br.com.oldtown.pharma.infrastructure.parameter.repository.SystemParameterRepository;
import br.com.oldtown.pharma.shared.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import static br.com.oldtown.pharma.infrastructure.parameter.entity.SystemParameterKey.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
@Sql(statements = """
        INSERT INTO system_parameter (param_key, param_value, description, active) VALUES
        ('BARCODE_PRODUCT_CODE_LENGTH', '7', 'Length', true),
        ('BARCODE_COMPANY_CODE', '009', 'Company', false);
        """)
class SystemParameterServiceTest {
    @Autowired private SystemParameterService service;
    @Autowired private SystemParameterRepository repository;

    @Test
    void shouldLoadActiveParameterAndConvertToInteger() {
        var parameter = repository.findByKeyAndActiveTrue(BARCODE_PRODUCT_CODE_LENGTH).orElseThrow();
        assertThat(parameter.getId()).isPositive();
        assertThat(parameter.getKey()).isEqualTo(BARCODE_PRODUCT_CODE_LENGTH);
        assertThat(parameter.getDescription()).isEqualTo("Length");
        assertThat(parameter.isActive()).isTrue();
        assertThat(service.get(BARCODE_PRODUCT_CODE_LENGTH)).isEqualTo("7");
        assertThat(service.getInteger(BARCODE_PRODUCT_CODE_LENGTH)).isEqualTo(7);
    }

    @Test
    void shouldRejectInactiveAndMissingParameters() {
        assertThatThrownBy(() -> service.get(BARCODE_COMPANY_CODE)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.get(BARCODE_COUNTRY_PREFIX)).isInstanceOf(NotFoundException.class);
    }
}
