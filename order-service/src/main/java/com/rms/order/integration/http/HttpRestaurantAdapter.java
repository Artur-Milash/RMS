package com.rms.order.integration.http;

import com.rms.order.integration.exception.LookupNotFoundException;
import com.rms.order.integration.exception.LookupUnavailableException;
import com.rms.order.integration.port.PriceLookup;
import com.rms.order.integration.port.TableLookup;
import com.rms.order.integration.port.UserLookup;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.util.Optional;

@Component
@ConditionalOnProperty(name = "app.restaurant.adapter", havingValue = "HTTP")
public class HttpRestaurantAdapter implements TableLookup, UserLookup, PriceLookup {
    private final RestaurantHttpApi api;

    public HttpRestaurantAdapter(com.rms.order.integration.config.RestaurantIntegrationProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeoutMs());
        requestFactory.setReadTimeout(properties.readTimeoutMs());

        RestClient restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
        this.api = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(RestaurantHttpApi.class);
    }

    @Override
    public Optional<TableView> findTable(Long id) {
        return Optional.ofNullable(call(() -> api.getTable(id)));
    }

    @Override
    public Optional<UserView> findUser(Long id) {
        return Optional.ofNullable(call(() -> api.getUser(id)));
    }

    @Override
    public Optional<UserView> findCurrentUser(String accessToken) {
        return Optional.ofNullable(call(() -> api.getCurrentUser("Bearer " + accessToken)));
    }

    @Override
    public Optional<PriceView> findMenuItemPrice(Long id) {
        return Optional.ofNullable(call(() -> api.getMenuItemPrice(id)));
    }

    private <T> T call(java.util.concurrent.Callable<T> operation) {
        try {
            return operation.call();
        } catch (HttpClientErrorException exception) {
            if (exception.getStatusCode().value() == 404) {
                throw new LookupNotFoundException(exception.getResponseBodyAsString());
            }
            throw new LookupUnavailableException("Restaurant lookup unavailable");
        } catch (HttpServerErrorException exception) {
            throw new LookupUnavailableException("Restaurant lookup unavailable");
        } catch (RestClientException exception) {
            throw new LookupUnavailableException("Restaurant lookup unavailable");
        } catch (LookupNotFoundException | LookupUnavailableException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new LookupUnavailableException("Restaurant lookup unavailable");
        }
    }
}
