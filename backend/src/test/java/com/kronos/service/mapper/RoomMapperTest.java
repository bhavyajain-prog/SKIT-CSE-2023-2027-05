package com.kronos.service.mapper;

import com.kronos.persistence.entity.BatchEntity;
import com.kronos.persistence.entity.RoomEntity;
import com.kronos.web.dto.RoomDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RoomMapperTest {

    private final RoomMapper mapper = new RoomMapperImpl(new BatchMapperImpl());

    @Test
    void dtoCarriesTheFixedBatchAsAFlatId() {
        BatchEntity batch = new BatchEntity();
        batch.setId(4L);
        RoomEntity entity = RoomEntity.builder().name("LT-1").capacity(60).fixedBatch(batch).build();

        RoomDto dto = mapper.toDto(entity);

        assertThat(dto.getName()).isEqualTo("LT-1");
        assertThat(dto.getCapacity()).isEqualTo(60);
        assertThat(dto.getFixedBatchId()).isEqualTo(4L);
    }

    @Test
    void roomWithoutFixedBatchHasNullId() {
        assertThat(mapper.toDto(RoomEntity.builder().name("LT-2").capacity(30).build()).getFixedBatchId()).isNull();
    }

    @Test
    void toEntityLeavesTheFixedBatchForTheServiceToResolve() {
        RoomDto dto = new RoomDto();
        dto.setName("LT-1");
        dto.setCapacity(60);
        dto.setFixedBatchId(4L);

        RoomEntity entity = mapper.toEntity(dto);

        assertThat(entity.getName()).isEqualTo("LT-1");
        assertThat(entity.getFixedBatch()).isNull();
    }

    @Test
    void engineRoomKeepsNameAndCapacity() {
        var engine = mapper.toEngine(RoomEntity.builder().name("LT-1").capacity(60).build());

        assertThat(engine.getName()).isEqualTo("LT-1");
        assertThat(engine.getCapacity()).isEqualTo(60);
    }
}
