package dev.learning.backend.inventory;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class InventoryStockController {

    private static final Logger LOGGER = LoggerFactory.getLogger(InventoryStockController.class);

    private final InventoryStockRepository inventory;

    InventoryStockController(InventoryStockRepository inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/inventory/{sku}")
    ResponseEntity<StockResponse> getStock(@PathVariable String sku) {
        Optional<Integer> available = inventory.findAvailable(sku);
        if (available.isEmpty()) {
            LOGGER.warn("Inventory lookup did not match a SKU");
            return ResponseEntity.notFound().build();
        }

        LOGGER.info("Inventory lookup completed");
        return ResponseEntity.ok(new StockResponse(sku, available.get()));
    }

    record StockResponse(String sku, int available) {
    }
}
