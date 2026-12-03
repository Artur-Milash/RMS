package com.rms.restaurant_management_system.grpc;

import com.rms.contract.lookup.PriceRequest;
import com.rms.contract.lookup.PriceResponse;
import com.rms.contract.lookup.TableRequest;
import com.rms.contract.lookup.TableResponse;
import com.rms.contract.lookup.UserRequest;
import com.rms.contract.lookup.UserResponse;
import com.rms.restaurant_management_system.menu_item.repo.MenuItemRepository;
import com.rms.restaurant_management_system.restaurant_table.repo.TableRepository;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RestaurantLookupGrpcServiceTest {
    @Test
    void missingTableReturnsNotFound() {
        TableRepository tableRepository = mock(TableRepository.class);
        when(tableRepository.findById(123L)).thenReturn(Optional.empty());
        RestaurantLookupGrpcService service = new RestaurantLookupGrpcService(
                tableRepository,
                mock(UserRepository.class),
                mock(MenuItemRepository.class),
                mock(JwtDecoder.class)
        );
        StreamObserver<TableResponse> observer = mock(StreamObserver.class);

        service.getTable(TableRequest.newBuilder().setId(123L).build(), observer);

        verify(observer).onError(any(StatusRuntimeException.class));
    }

    @Test
    void missingUserReturnsNotFound() {
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.findById(123L)).thenReturn(Optional.empty());
        RestaurantLookupGrpcService service = new RestaurantLookupGrpcService(
                mock(TableRepository.class),
                userRepository,
                mock(MenuItemRepository.class),
                mock(JwtDecoder.class)
        );
        StreamObserver<UserResponse> observer = mock(StreamObserver.class);

        service.getUser(UserRequest.newBuilder().setId(123L).build(), observer);

        verify(observer).onError(any(StatusRuntimeException.class));
    }

    @Test
    void missingPriceReturnsNotFound() {
        MenuItemRepository menuItemRepository = mock(MenuItemRepository.class);
        when(menuItemRepository.findById(123L)).thenReturn(Optional.empty());
        RestaurantLookupGrpcService service = new RestaurantLookupGrpcService(
                mock(TableRepository.class),
                mock(UserRepository.class),
                menuItemRepository,
                mock(JwtDecoder.class)
        );
        StreamObserver<PriceResponse> observer = mock(StreamObserver.class);

        service.getMenuItemPrice(PriceRequest.newBuilder().setId(123L).build(), observer);

        verify(observer).onError(any(StatusRuntimeException.class));
    }
}
