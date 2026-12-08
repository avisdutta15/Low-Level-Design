package com.lld.atm.repository;

import com.lld.atm.entities.Atm;
import com.lld.atm.enums.AtmStatus;

import java.util.HashMap;
import java.util.Map;

public class AtmRepository {
    private final Map<String, Atm> atms = new HashMap<>();

    public void addAtm(Atm atm) {
        atms.put(atm.getId(), atm);
    }

    public Atm getById(String atmId) {
        return atms.get(atmId);
    }

    public void updateAtmStatus(Atm atm, AtmStatus status) {
        Atm stored = atms.get(atm.getId());
        if (stored != null) {
            stored.setStatus(status);
        }
    }
}
