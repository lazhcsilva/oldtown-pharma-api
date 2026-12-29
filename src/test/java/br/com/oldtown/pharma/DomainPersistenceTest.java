package br.com.oldtown.pharma;

import br.com.oldtown.pharma.prescription.Prescription;
import br.com.oldtown.pharma.product.entity.Product;
import br.com.oldtown.pharma.stock.Stock;
import br.com.oldtown.pharma.user.entity.Role;
import br.com.oldtown.pharma.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class DomainPersistenceTest {
    @Autowired private EntityManager em;

    private Product medicine() {
        return em.createQuery("select p from Product p where p.medicineDetails is not null", Product.class)
                .setMaxResults(1).getSingleResult();
    }

    @Test
    void shouldReloadStockWithBatchAndProductCategory() {
        var product = medicine();
        var stock = new Stock();
        stock.setProduct(product);
        stock.setQuantity(12);
        stock.setMinimumQuantity(4);
        stock.setExpirationDate(LocalDate.of(2031, 2, 1));
        stock.setBatch("B-01");
        em.persist(stock);
        em.flush();
        em.clear();

        var saved = em.find(Stock.class, stock.getId());
        assertThat(saved.getQuantity()).isEqualTo(12);
        assertThat(saved.getMinimumQuantity()).isEqualTo(4);
        assertThat(saved.getBatch()).isEqualTo("B-01");
        assertThat(saved.getExpirationDate()).isEqualTo(LocalDate.of(2031, 2, 1));
        assertThat(saved.getProduct().getId()).isEqualTo(product.getId());
        assertThat(saved.getProduct().getCategory().getProducts()).extracting(Product::getId)
                .contains(product.getId());

        var update = new Stock();
        update.setId(saved.getId());
        update.setProduct(saved.getProduct());
        update.setMinimumQuantity(saved.getMinimumQuantity());
        update.setBatch(saved.getBatch());
        update.setExpirationDate(saved.getExpirationDate());
        update.setQuantity(8);
        em.detach(saved);
        em.merge(update);
        em.flush();
        em.clear();
        assertThat(em.find(Stock.class, stock.getId()).getQuantity()).isEqualTo(8);
    }

    @Test
    void shouldReloadApprovedPrescriptionOnCustomer() {
        var user = new User("Test", "Customer", "prescription@example.com");
        user.setRole(Role.CUSTOMER);
        user.setLocked(true);
        user.setPasswordHash("TEST-HASH");
        em.persist(user);
        var product = medicine();
        var prescription = new Prescription();
        prescription.setUser(user);
        prescription.setProduct(product);
        prescription.setDoctorName("Test Doctor");
        prescription.setDocumentNumber("RX-1");
        prescription.setValidUntil(LocalDate.of(2030, 1, 15));
        prescription.setApproved(true);
        em.persist(prescription);
        em.flush();
        em.clear();

        var saved = em.find(Prescription.class, prescription.getId());
        assertThat(saved.getUser().getId()).isEqualTo(user.getId());
        assertThat(saved.getUser().isLocked()).isTrue();
        assertThat(saved.getUser().getPrescriptions()).containsExactly(saved);
        assertThat(saved.getUser().getOrders()).isEmpty();
        assertThat(saved.getProduct().getId()).isEqualTo(product.getId());
        assertThat(saved.getDoctorName()).isEqualTo("Test Doctor");
        assertThat(saved.getDocumentNumber()).isEqualTo("RX-1");
        assertThat(saved.getValidUntil()).isEqualTo(LocalDate.of(2030, 1, 15));
        assertThat(saved.isApproved()).isTrue();

        var update = new Prescription();
        update.setId(saved.getId());
        update.setProduct(saved.getProduct());
        update.setUser(saved.getUser());
        update.setDoctorName(saved.getDoctorName());
        update.setDocumentNumber(saved.getDocumentNumber());
        update.setValidUntil(saved.getValidUntil());
        update.setApproved(false);
        em.detach(saved);
        em.merge(update);
        em.flush();
        em.clear();
        assertThat(em.find(Prescription.class, prescription.getId()).isApproved()).isFalse();
    }
}
