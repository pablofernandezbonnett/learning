package dev.learning.backend.inventory;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class InventoryStockRepository {

    private final JdbcClient jdbc;

    InventoryStockRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Integer> findAvailable(String sku) {
        return jdbc.sql("SELECT available FROM inventory_stock WHERE sku = :sku")
                .param("sku", sku)
                .query(Integer.class)
                .optional();
    }
}
