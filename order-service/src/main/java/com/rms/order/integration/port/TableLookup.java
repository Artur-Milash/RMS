package com.rms.order.integration.port;

import java.util.Optional;

public interface TableLookup {
    Optional<TableView> findTable(Long id);

    record TableView(Long id, Integer number, Integer seatsCount, String status) {
    }
}
