INSERT INTO inventory_stock (sku, available)
VALUES ('SKU-001', 5), ('SKU-002', 0)
ON CONFLICT (sku) DO NOTHING;
