package com.lld.inventory.observer;

public class AuditLogObserver implements InventoryObserver {
    @Override
    public void onEvent(InventoryEventData data) {
        System.out.println("[AUDIT] " + data.getEvent() + " | warehouse=" + data.getWarehouseId() +
                " | product=" + data.getProductId() + " | qty=" + data.getQuantity() +
                " | stock=" + data.getCurrentStock());
    }
}
