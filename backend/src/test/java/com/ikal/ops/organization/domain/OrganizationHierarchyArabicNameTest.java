package com.ikal.ops.organization.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrganizationHierarchyArabicNameTest {

    private static final UUID COMPANY_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID BRAND_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
    private static final UUID OUTLET_ID = UUID.fromString("10000000-0000-0000-0000-000000000003");

    @Test
    void preservesAndTrimsArabicNamesForEveryOrganizationHierarchyEntity() {
        IkalCompany company = new IkalCompany("Ikal", "  إكال  ", "IKAL");
        LegalEntity legalEntity =
                new LegalEntity(COMPANY_ID, "Ikal Trading", "  شركة إكال التجارية  ", null);
        Brand brand = new Brand(COMPANY_ID, "Luqma", "  لقمة  ", "LUQMA", BrandType.RESTAURANT);
        Outlet outlet = new Outlet(
                COMPANY_ID, BRAND_ID, "Riyadh Branch", "  فرع الرياض  ", OutletType.PHYSICAL_BRANCH);
        Kitchen kitchen = new Kitchen(
                COMPANY_ID, OUTLET_ID, "Main Kitchen", "  المطبخ الرئيسي  ", KitchenType.BRAND_KITCHEN);

        assertThat(company.getNameAr()).isEqualTo("إكال");
        assertThat(legalEntity.getLegalNameAr()).isEqualTo("شركة إكال التجارية");
        assertThat(brand.getNameAr()).isEqualTo("لقمة");
        assertThat(outlet.getNameAr()).isEqualTo("فرع الرياض");
        assertThat(kitchen.getNameAr()).isEqualTo("المطبخ الرئيسي");
    }

    @Test
    void supportsArabicNameUpdatesForEveryMutableOrganizationHierarchyEntity() {
        IkalCompany company = new IkalCompany("Ikal", "إكال", "IKAL");
        LegalEntity legalEntity = new LegalEntity(COMPANY_ID, "Ikal Trading", "شركة إكال", null);
        Brand brand = new Brand(COMPANY_ID, "Luqma", "لقمة", "LUQMA", BrandType.RESTAURANT);
        Outlet outlet = new Outlet(
                COMPANY_ID, BRAND_ID, "Riyadh Branch", "فرع الرياض", OutletType.PHYSICAL_BRANCH);
        Kitchen kitchen = new Kitchen(
                COMPANY_ID, OUTLET_ID, "Main Kitchen", "المطبخ الرئيسي", KitchenType.BRAND_KITCHEN);

        company.rename("Ikal Holding", "  إكال القابضة  ");
        legalEntity.rename("Ikal Trading Company", "  شركة إكال للتجارة  ");
        brand.rename("Luqma Express", "  لقمة إكسبرس  ");
        outlet.rename("North Riyadh Branch", "  فرع شمال الرياض  ");
        kitchen.rename("Production Kitchen", "  مطبخ الإنتاج  ");

        assertThat(company.getNameAr()).isEqualTo("إكال القابضة");
        assertThat(legalEntity.getLegalNameAr()).isEqualTo("شركة إكال للتجارة");
        assertThat(brand.getNameAr()).isEqualTo("لقمة إكسبرس");
        assertThat(outlet.getNameAr()).isEqualTo("فرع شمال الرياض");
        assertThat(kitchen.getNameAr()).isEqualTo("مطبخ الإنتاج");
    }

    @Test
    void rejectsBlankArabicNamesForEveryOrganizationHierarchyEntity() {
        assertThatThrownBy(() -> new IkalCompany("Ikal", " ", "IKAL"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new LegalEntity(COMPANY_ID, "Ikal Trading", " ", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("legalNameAr is required");
        assertThatThrownBy(() -> new Brand(
                        COMPANY_ID, "Luqma", " ", "LUQMA", BrandType.RESTAURANT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new Outlet(
                        COMPANY_ID, BRAND_ID, "Riyadh Branch", " ", OutletType.PHYSICAL_BRANCH))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new Kitchen(
                        COMPANY_ID, OUTLET_ID, "Main Kitchen", " ", KitchenType.BRAND_KITCHEN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
    }
}
