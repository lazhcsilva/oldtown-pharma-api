package br.com.oldtown.pharma.product.mapper;

import br.com.oldtown.pharma.product.dto.request.UpdateProductRequest;
import br.com.oldtown.pharma.product.entity.Product;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ProductMapperTest {
    @Test
    void basicUpdateShouldLeaveAuditFieldsToJpa() {
        var product = new Product();
        var created = LocalDateTime.of(2026, 1, 1, 12, 0);
        product.setCreatedAt(created);
        product.setUpdatedAt(created.plusDays(1));

        var updated = Mappers.getMapper(ProductMapper.class)
                .toUpdateEntity(product, new UpdateProductRequest("New name", "New description"));

        assertThat(updated).isSameAs(product);
        assertThat(updated.getName()).isEqualTo("New name");
        assertThat(updated.getDescription()).isEqualTo("New description");
        assertThat(updated.getCreatedAt()).isEqualTo(created);
        assertThat(updated.getUpdatedAt()).isEqualTo(created.plusDays(1));
    }
}
