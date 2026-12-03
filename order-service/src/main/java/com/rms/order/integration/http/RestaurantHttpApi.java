package com.rms.order.integration.http;

import com.rms.order.integration.port.PriceLookup.PriceView;
import com.rms.order.integration.port.TableLookup.TableView;
import com.rms.order.integration.port.UserLookup.UserView;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange
public interface RestaurantHttpApi {
    @GetExchange("/internal/tables/{id}")
    TableView getTable(@PathVariable("id") Long id);

    @GetExchange("/internal/users/{id}")
    UserView getUser(@PathVariable("id") Long id);

    @GetExchange("/internal/menu-items/{id}/price")
    PriceView getMenuItemPrice(@PathVariable("id") Long id);

    @GetExchange("/internal/users/current")
    UserView getCurrentUser(@RequestHeader("Authorization") String authorization);
}
