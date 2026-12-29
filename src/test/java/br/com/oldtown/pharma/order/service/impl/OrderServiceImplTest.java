package br.com.oldtown.pharma.order.service.impl;

import br.com.oldtown.pharma.order.dto.CreateOrderRequest;
import br.com.oldtown.pharma.order.dto.OrderItemRequest;
import br.com.oldtown.pharma.order.mapper.OrderMapper;
import br.com.oldtown.pharma.order.repository.OrderRepository;
import br.com.oldtown.pharma.product.entity.Product;
import br.com.oldtown.pharma.product.repository.ProductRepository;
import br.com.oldtown.pharma.shared.exception.BadRequestException;
import br.com.oldtown.pharma.shared.exception.ConflictException;
import br.com.oldtown.pharma.user.entity.User;
import br.com.oldtown.pharma.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {
    @Mock private OrderRepository orders;
    @Mock private UserRepository users;
    @Mock private ProductRepository products;
    @Mock private OrderMapper mapper;
    @InjectMocks private OrderServiceImpl service;

    @BeforeEach
    void activeCustomer() {
        when(users.findById(1L)).thenReturn(Optional.of(new User()));
    }

    private static List<OrderItemRequest> items(int count) {
        return LongStream.rangeClosed(1, count).mapToObj(id -> new OrderItemRequest(id, 1)).toList();
    }

    static Stream<List<OrderItemRequest>> invalidItems() {
        return Stream.of(List.of(), items(101), Collections.singletonList(null),
                List.of(new OrderItemRequest(null, 1)), List.of(new OrderItemRequest(0L, 1)),
                List.of(new OrderItemRequest(1L, null)), List.of(new OrderItemRequest(1L, 0)),
                List.of(new OrderItemRequest(1L, 1_000_001)));
    }

    @ParameterizedTest
    @NullSource
    @MethodSource("invalidItems")
    void shouldRejectInvalidItemsBeforeProductLookup(List<OrderItemRequest> items) {
        assertThatThrownBy(() -> service.insert(new CreateOrderRequest(1L, items)))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(products, orders);
    }

    private Product product(long id, BigDecimal price) {
        var product = new Product();
        product.setId(id);
        product.setActive(true);
        product.setOriginalPrice(price);
        return product;
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-0.01"})
    void shouldRejectMissingOrNonPositiveSellingPrice(String price) {
        when(products.findAllById(any())).thenReturn(List.of(product(1, price == null ? null : new BigDecimal(price))));
        assertThatThrownBy(() -> service.insert(new CreateOrderRequest(1L, items(1))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("selling price");
        verifyNoInteractions(orders);
    }

    @Test
    void shouldAcceptExactlyOneHundredDistinctProducts() {
        var catalog = LongStream.rangeClosed(1, 100).mapToObj(id -> product(id, BigDecimal.ONE)).toList();
        when(products.findAllById(any())).thenReturn(catalog);

        service.insert(new CreateOrderRequest(1L, items(100)));

        verify(orders).saveAndFlush(assertArg(order -> {
            assertThat(order.getItems()).hasSize(100);
            assertThat(order.getTotalAmount()).isEqualByComparingTo("100");
        }));
    }
}
