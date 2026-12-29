package br.com.oldtown.pharma.product.entity;

import br.com.oldtown.pharma.product.entity.enums.*;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MedicineDetailsTest {
    @Test
    void shouldAssociateMedicineDetailsWithProductAndPreserveAttributes() {
        var product = new Product();
        product.setId(42L);
        var details = new MedicineDetails();
        details.setId(product.getId());
        details.setDosage("250");
        details.setPresentation(ProductPresentation.TABLET);
        details.setUnitMeasure(UnitMeasure.MG);
        details.setBrandName("Brand");
        details.setGenericName("Generic");
        details.setAnvisaRegistration("TEST-42");
        details.setExpirationControlRequired(true);
        details.setTherapeuticClass(TherapeuticClass.ANALGESIC);
        product.setMedicineDetails(details);

        assertThat(details.getProduct()).isSameAs(product);
        assertThat(product.getMedicineDetails()).isSameAs(details);
        assertThat(details.getId()).isEqualTo(product.getId());
        assertThat(details.getDosage()).isEqualTo("250");
        assertThat(details.getPresentation()).isEqualTo(ProductPresentation.TABLET);
        assertThat(details.getUnitMeasure()).isEqualTo(UnitMeasure.MG);
        assertThat(details.getBrandName()).isEqualTo("Brand");
        assertThat(details.getGenericName()).isEqualTo("Generic");
        assertThat(details.getAnvisaRegistration()).isEqualTo("TEST-42");
        assertThat(details.isExpirationControlRequired()).isTrue();
        assertThat(details.getTherapeuticClass()).isEqualTo(TherapeuticClass.ANALGESIC);
    }

    @Test
    void shouldProvideReadableDescriptionsForProductAttributes() {
        assertThat(ProductPresentation.TABLET.getDescription()).isEqualTo("Tablet");
        assertThat(UnitMeasure.MG.getDescription()).isEqualTo("Milligram");
        assertThat(TherapeuticClass.ANTI_INFLAMMATORY.getDescription()).isEqualTo("Anti Inflammatory");
        assertThat(ProductType.MEDICINE.getDescription()).isEqualTo("Medicine");
        assertThat(PromotionStatus.ACTIVE.getDescription()).isEqualTo("Active");
    }
}
