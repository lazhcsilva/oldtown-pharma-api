package br.com.oldtown.pharma;

import br.com.oldtown.pharma.order.entity.Order;
import br.com.oldtown.pharma.order.entity.OrderStatus;
import br.com.oldtown.pharma.product.entity.Product;
import br.com.oldtown.pharma.user.entity.Role;
import br.com.oldtown.pharma.user.entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class OptimisticLockingTest {
    @Autowired private EntityManager em;

    @Test
    void allSeedProductsShouldHaveAnInitialVersion() {
        assertThat(em.createQuery("select p.id from Product p where p.version is null", Long.class)
                .getResultList()).isEmpty();
    }

    @Test
    void shouldRejectStaleUpdateToSeedProduct() {
        Product stale = em.createQuery("select p from Product p order by p.id", Product.class)
                .setMaxResults(1).getSingleResult();
        em.clear();
        Product current = em.find(Product.class, stale.getId());
        current.setName("First edit");
        em.flush();
        em.clear();

        stale.setName("Stale edit");
        assertThatThrownBy(() -> {
            em.merge(stale);
            em.flush();
        }).isInstanceOf(OptimisticLockException.class);
    }

    @Test
    void shouldRejectStaleCancellationAfterPayment() {
        User customer = new User("Test", "Customer", "locking@example.com");
        customer.setRole(Role.CUSTOMER);
        customer.setPasswordHash("TEST-HASH");
        em.persist(customer);
        Order stale = new Order();
        stale.setCustomer(customer);
        em.persist(stale);
        em.flush();
        em.clear();

        Order current = em.find(Order.class, stale.getId());
        current.setStatus(OrderStatus.PAID);
        em.flush();
        em.clear();

        stale.setStatus(OrderStatus.CANCELED);
        assertThatThrownBy(() -> {
            em.merge(stale);
            em.flush();
        }).isInstanceOf(OptimisticLockException.class);
    }
}
