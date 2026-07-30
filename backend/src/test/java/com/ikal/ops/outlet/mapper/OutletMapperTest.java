package com.ikal.ops.outlet.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.dto.OutletResponse;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

@Tag("unit")
class OutletMapperTest {

    private final OutletMapper mapper = Mappers.getMapper(OutletMapper.class);

    @Test
    void mapsOutletAndListToResponses() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        setId(outlet, UUID.randomUUID());

        OutletResponse response = mapper.toResponse(outlet);
        List<OutletResponse> responses = mapper.toResponses(List.of(outlet));

        assertThat(response.id()).isEqualTo(outlet.getId());
        assertThat(response.nameEn()).isEqualTo("Branch");
        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(responses).containsExactly(response);
    }

    private static void setId(Outlet outlet, UUID id) throws Exception {
        Field field = outlet.getClass().getSuperclass().getSuperclass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(outlet, id);
    }
}
