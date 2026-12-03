package com.rms.order.integration.port;

import java.math.BigDecimal;
import java.util.Optional;

public interface PriceLookup {
    Optional<PriceView> findMenuItemPrice(Long id);

    record PriceView(Long id, BigDecimal price) {
    }
}
