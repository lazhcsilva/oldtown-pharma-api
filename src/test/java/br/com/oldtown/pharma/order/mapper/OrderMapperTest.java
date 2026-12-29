package br.com.oldtown.pharma.order.mapper;

import br.com.oldtown.pharma.order.entity.Order;
import br.com.oldtown.pharma.order.entity.OrderItem;
import br.com.oldtown.pharma.order.entity.OrderStatus;
import br.com.oldtown.pharma.product.entity.Product;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class OrderMapperTest {
    @Test
    void shouldPreserveOrderIdentityAndHistoricalItemPrice() {
        var order = new Order();
        order.setId(12L);
        var created = LocalDateTime.of(2026, 5, 10, 9, 30);
        order.setCreatedAt(created);
        order.setStatus(OrderStatus.PAID);
        order.setTotalAmount(new BigDecimal("24.00"));
        order.prePersist();

        var product = new Product();
        product.setId(15L);
        product.setName("Test product");
        product.setOriginalPrice(new BigDecimal("18.00"));
        var item = new OrderItem();
        item.setId(32L);
        item.setProduct(product);
        item.setOrder(order);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("12.00"));
        order.getItems().add(item);

        var response = Mappers.getMapper(OrderMapper.class).toResponse(order);
        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.createdAt()).isEqualTo(created);
        assertThat(response.status()).isEqualTo(OrderStatus.PAID);
        assertThat(response.totalAmount()).isEqualByComparingTo("24.00");
        assertThat(response.items()).singleElement().satisfies(line -> {
            assertThat(line.id()).isEqualTo(32L);
            assertThat(line.productId()).isEqualTo(15L);
            assertThat(line.unitPrice()).isEqualByComparingTo("12.00");
            assertThat(line.subtotal()).isEqualByComparingTo("24.00");
        });
    }
}
