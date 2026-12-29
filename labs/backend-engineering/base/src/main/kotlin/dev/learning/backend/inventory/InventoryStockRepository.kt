package dev.learning.backend.inventory

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class InventoryStockRepository(private val jdbc: JdbcClient) {
    fun findAvailable(sku: String): Int? =
        jdbc.sql("SELECT available FROM inventory_stock WHERE sku = :sku")
            .param("sku", sku)
            .query(Int::class.javaObjectType)
            .optional()
            .orElse(null)
}
