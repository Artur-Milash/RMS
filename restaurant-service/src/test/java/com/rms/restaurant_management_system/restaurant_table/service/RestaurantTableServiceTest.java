package com.rms.restaurant_management_system.restaurant_table.service;

import com.rms.restaurant_management_system.common.exception.BusinessConflictException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.restaurant_table.dto.TableCreateRequest;
import com.rms.restaurant_management_system.restaurant_table.dto.TableUpdateRequest;
import com.rms.restaurant_management_system.restaurant_table.mapper.TableMapper;
import com.rms.restaurant_management_system.restaurant_table.model.RestaurantTable;
import com.rms.restaurant_management_system.restaurant_table.model.TableStatus;
import com.rms.restaurant_management_system.restaurant_table.repo.TableRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestaurantTableServiceTest {

    @Mock
    private TableRepository tableRepository;

    @Mock
    private TableMapper tableMapper;

    @InjectMocks
    private RestaurantTableService tableService;

    private static RestaurantTable table(Long id, int number) {
        return RestaurantTable.builder().id(id).number(number).seatsCount(4).status(TableStatus.FREE).build();
    }

    private static TableUpdateRequest updateRequest(int number) {
        return new TableUpdateRequest(number, 6, TableStatus.OCCUPIED);
    }

    @Test
    void getAll_tablesExist_returnsAllTables() {
        List<RestaurantTable> tables = List.of(table(1L, 1), table(2L, 2));
        when(tableRepository.findAll()).thenReturn(tables);

        List<RestaurantTable> result = tableService.getAll();

        assertEquals(tables, result);
    }

    @Test
    void getAll_noTables_returnsEmptyList() {
        when(tableRepository.findAll()).thenReturn(List.of());

        List<RestaurantTable> result = tableService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void getAvailable_freeTablesExist_queriesFreeStatus() {
        List<RestaurantTable> tables = List.of(table(1L, 1));
        when(tableRepository.findByStatus(TableStatus.FREE)).thenReturn(tables);

        List<RestaurantTable> result = tableService.getAvailable();

        assertEquals(tables, result);
        verify(tableRepository).findByStatus(TableStatus.FREE);
    }

    @Test
    void getAvailable_noFreeTables_returnsEmptyList() {
        when(tableRepository.findByStatus(TableStatus.FREE)).thenReturn(List.of());

        List<RestaurantTable> result = tableService.getAvailable();

        assertTrue(result.isEmpty());
    }

    @Test
    void getById_tableExists_returnsTable() {
        RestaurantTable table = table(1L, 1);
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table));

        RestaurantTable result = tableService.getById(1L);

        assertSame(table, result);
    }

    @Test
    void getById_tableMissing_throwsResourceNotFoundException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> tableService.getById(1L));

        assertEquals("Table not found", exception.getMessage());
    }

    @Test
    void create_uniqueNumber_savesMappedEntity() {
        TableCreateRequest request = new TableCreateRequest(5, 4);
        RestaurantTable mapped = table(null, 5);
        RestaurantTable saved = table(1L, 5);
        when(tableRepository.existsByNumber(5)).thenReturn(false);
        when(tableMapper.toEntity(request)).thenReturn(mapped);
        when(tableRepository.save(mapped)).thenReturn(saved);

        RestaurantTable result = tableService.create(request);

        assertSame(saved, result);
        verify(tableRepository).save(mapped);
    }

    @Test
    void create_duplicateNumber_throwsBusinessConflictExceptionAndDoesNotSave() {
        when(tableRepository.existsByNumber(5)).thenReturn(true);

        BusinessConflictException exception = assertThrows(BusinessConflictException.class,
                () -> tableService.create(new TableCreateRequest(5, 4)));

        assertEquals("Table number already exists", exception.getMessage());
        verify(tableRepository, never()).save(any());
    }

    @Test
    void update_numberNotUsed_appliesRequestAndSaves() {
        RestaurantTable table = table(1L, 1);
        TableUpdateRequest request = updateRequest(7);
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table));
        when(tableRepository.findByNumber(7)).thenReturn(Optional.empty());
        when(tableRepository.save(table)).thenReturn(table);

        RestaurantTable result = tableService.update(1L, request);

        assertSame(table, result);
        verify(tableMapper).updateEntity(request, table);
        verify(tableRepository).save(table);
    }

    @Test
    void update_numberBelongsToSameTable_allowsUpdate() {
        RestaurantTable table = table(1L, 7);
        TableUpdateRequest request = updateRequest(7);
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table));
        when(tableRepository.findByNumber(7)).thenReturn(Optional.of(table));
        when(tableRepository.save(table)).thenReturn(table);

        RestaurantTable result = tableService.update(1L, request);

        assertSame(table, result);
        verify(tableMapper).updateEntity(request, table);
    }

    @Test
    void update_numberUsedByAnotherTable_throwsBusinessConflictExceptionAndDoesNotSave() {
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table(1L, 1)));
        when(tableRepository.findByNumber(7)).thenReturn(Optional.of(table(2L, 7)));

        BusinessConflictException exception =
                assertThrows(BusinessConflictException.class, () -> tableService.update(1L, updateRequest(7)));

        assertEquals("Table number already exists", exception.getMessage());
        verify(tableMapper, never()).updateEntity(any(), any());
        verify(tableRepository, never()).save(any());
    }

    @Test
    void update_tableMissing_throwsResourceNotFoundException() {
        when(tableRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> tableService.update(1L, updateRequest(7)));

        verify(tableRepository, never()).save(any());
    }

    @Test
    void delete_tableExists_deletesIt() {
        RestaurantTable table = table(1L, 1);
        when(tableRepository.findById(1L)).thenReturn(Optional.of(table));

        tableService.delete(1L);

        verify(tableRepository).delete(table);
    }

    @Test
    void delete_tableMissing_throwsAndDeletesNothing() {
        when(tableRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> tableService.delete(1L));

        verify(tableRepository, never()).delete(any());
    }
}
