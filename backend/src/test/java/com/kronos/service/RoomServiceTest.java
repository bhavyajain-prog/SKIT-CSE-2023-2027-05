package com.kronos.service;

import com.kronos.persistence.entity.BatchEntity;
import com.kronos.persistence.entity.RoomEntity;
import com.kronos.persistence.repository.BatchRepository;
import com.kronos.persistence.repository.RoomRepository;
import com.kronos.service.exception.ResourceNotFoundException;
import com.kronos.service.mapper.RoomMapper;
import com.kronos.web.dto.RoomDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;
    @Mock
    private BatchRepository batchRepository;
    @Mock
    private RoomMapper roomMapper;

    @InjectMocks
    private RoomService service;

    private static RoomDto dto(Long fixedBatchId) {
        RoomDto dto = new RoomDto();
        dto.setName("LT-1");
        dto.setCapacity(60);
        dto.setFixedBatchId(fixedBatchId);
        return dto;
    }

    @Test
    void getAllMapsEveryRoom() {
        RoomEntity entity = new RoomEntity();
        RoomDto mapped = dto(null);
        when(roomRepository.findAll()).thenReturn(List.of(entity));
        when(roomMapper.toDto(entity)).thenReturn(mapped);

        assertThat(service.getAllRooms()).containsExactly(mapped);
    }

    @Test
    void getUnknownRoomIs404() {
        when(roomRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getRoomById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createWithoutFixedBatchSavesRoomWithNoBatch() {
        RoomEntity entity = new RoomEntity();
        when(roomMapper.toEntity(any(RoomDto.class))).thenReturn(entity);
        when(roomRepository.save(entity)).thenReturn(entity);

        service.createRoom(dto(null));

        assertThat(entity.getFixedBatch()).isNull();
        verify(batchRepository, never()).findById(any());
    }

    @Test
    void createAttachesTheFixedBatch() {
        RoomEntity entity = new RoomEntity();
        BatchEntity batch = new BatchEntity();
        when(roomMapper.toEntity(any(RoomDto.class))).thenReturn(entity);
        when(batchRepository.findById(4L)).thenReturn(Optional.of(batch));
        when(roomRepository.save(entity)).thenReturn(entity);

        service.createRoom(dto(4L));

        assertThat(entity.getFixedBatch()).isSameAs(batch);
    }

    @Test
    void createWithUnknownFixedBatchIs404AndSavesNothing() {
        when(roomMapper.toEntity(any(RoomDto.class))).thenReturn(new RoomEntity());
        when(batchRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createRoom(dto(4L))).isInstanceOf(ResourceNotFoundException.class);
        verify(roomRepository, never()).save(any());
    }

    @Test
    void updateCopiesFieldsAndClearsTheFixedBatchWhenAbsent() {
        RoomEntity existing = RoomEntity.builder().name("old").capacity(10).fixedBatch(new BatchEntity()).build();
        when(roomRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(roomRepository.save(existing)).thenReturn(existing);

        service.updateRoom(1L, dto(null));

        assertThat(existing.getName()).isEqualTo("LT-1");
        assertThat(existing.getCapacity()).isEqualTo(60);
        assertThat(existing.getFixedBatch()).isNull();
    }

    @Test
    void updateUnknownRoomIs404() {
        when(roomRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateRoom(1L, dto(null))).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesById() {
        service.deleteRoom(3L);

        verify(roomRepository).deleteById(3L);
    }
}
