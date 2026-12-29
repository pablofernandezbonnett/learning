package dev.learning.backend.inventory

import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

@RestController
class InventoryStockController(private val inventory: InventoryStockRepository) {
    private val logger = LoggerFactory.getLogger(InventoryStockController::class.java)

    @GetMapping("/inventory/{sku}")
    fun getStock(@PathVariable sku: String): ResponseEntity<StockResponse> {
        val available = inventory.findAvailable(sku)
        if (available == null) {
            logger.warn("Inventory lookup did not match a SKU")
            return ResponseEntity.notFound().build()
        }

        logger.info("Inventory lookup completed")
        return ResponseEntity.ok(StockResponse(sku, available))
    }

    data class StockResponse(val sku: String, val available: Int)
}
