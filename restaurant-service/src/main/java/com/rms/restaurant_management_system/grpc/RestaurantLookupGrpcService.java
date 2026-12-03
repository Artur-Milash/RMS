package com.rms.restaurant_management_system.grpc;

import com.rms.contract.lookup.PriceRequest;
import com.rms.contract.lookup.PriceResponse;
import com.rms.contract.lookup.RestaurantLookupServiceGrpc;
import com.rms.contract.lookup.TableRequest;
import com.rms.contract.lookup.TableResponse;
import com.rms.contract.lookup.UserRequest;
import com.rms.contract.lookup.UserResponse;
import com.rms.contract.lookup.CurrentUserRequest;
import com.rms.restaurant_management_system.menu_item.repo.MenuItemRepository;
import com.rms.restaurant_management_system.restaurant_table.repo.TableRepository;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

@Service
public class RestaurantLookupGrpcService extends RestaurantLookupServiceGrpc.RestaurantLookupServiceImplBase {
    private final TableRepository tableRepository;
    private final UserRepository userRepository;
    private final MenuItemRepository menuItemRepository;
    private final JwtDecoder jwtDecoder;

    public RestaurantLookupGrpcService(
            TableRepository tableRepository,
            UserRepository userRepository,
            MenuItemRepository menuItemRepository,
            JwtDecoder jwtDecoder
    ) {
        this.tableRepository = tableRepository;
        this.userRepository = userRepository;
        this.menuItemRepository = menuItemRepository;
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public void getTable(TableRequest request, StreamObserver<TableResponse> responseObserver) {
        var tableOptional = tableRepository.findById(request.getId());
        if (tableOptional.isEmpty()) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Table not found")
                    .asRuntimeException());
            return;
        }
        tableOptional.ifPresent(table -> {
            responseObserver.onNext(TableResponse.newBuilder()
                        .setId(table.getId())
                        .setNumber(table.getNumber())
                        .setSeatsCount(table.getSeatsCount())
                        .setStatus(table.getStatus().name())
                        .build());
            responseObserver.onCompleted();
        });
    }

    @Override
    public void getUser(UserRequest request, StreamObserver<UserResponse> responseObserver) {
        var userOptional = userRepository.findById(request.getId());
        if (userOptional.isEmpty()) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("User not found")
                    .asRuntimeException());
            return;
        }
        userOptional.ifPresent(user -> {
            responseObserver.onNext(UserResponse.newBuilder()
                        .setId(user.getId())
                        .setRole(user.getRole().name())
                        .setActive(user.isActive())
                        .build());
            responseObserver.onCompleted();
        });
    }

    @Override
    public void getCurrentUser(CurrentUserRequest request, StreamObserver<UserResponse> responseObserver) {
        try {
            Jwt jwt = jwtDecoder.decode(request.getAccessToken());
            Long userId = jwt.hasClaim("userId")
                    ? ((Number) jwt.getClaim("userId")).longValue()
                    : null;
            var userOptional = userId != null
                    ? userRepository.findById(userId)
                    : userRepository.findByLogin(jwt.getClaimAsString("preferred_username") != null
                            ? jwt.getClaimAsString("preferred_username")
                            : jwt.getSubject());
            if (userOptional.isEmpty()) {
                responseObserver.onError(Status.NOT_FOUND
                        .withDescription("User not found")
                        .asRuntimeException());
                return;
            }
            userOptional.ifPresent(user -> {
                responseObserver.onNext(UserResponse.newBuilder()
                        .setId(user.getId())
                        .setRole(user.getRole().name())
                        .setActive(user.isActive())
                        .build());
                responseObserver.onCompleted();
            });
        } catch (JwtException exception) {
            responseObserver.onError(Status.UNAUTHENTICATED
                    .withDescription("Invalid access token")
                    .asRuntimeException());
        }
    }

    @Override
    public void getMenuItemPrice(PriceRequest request, StreamObserver<PriceResponse> responseObserver) {
        var itemOptional = menuItemRepository.findById(request.getId()).filter(item -> item.isActive());
        if (itemOptional.isEmpty()) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Menu item not found")
                    .asRuntimeException());
            return;
        }
        itemOptional.ifPresent(item -> {
            responseObserver.onNext(PriceResponse.newBuilder()
                                .setId(item.getId())
                                .setPrice(item.getPrice().toPlainString())
                                .build());
            responseObserver.onCompleted();
        });
    }
}
