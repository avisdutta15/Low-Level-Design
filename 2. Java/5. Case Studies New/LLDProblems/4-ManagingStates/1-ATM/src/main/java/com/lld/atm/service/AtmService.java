package com.lld.atm.service;

import com.lld.atm.entities.Atm;
import com.lld.atm.repository.AtmRepository;

// Used by admin to manage ATMs
public class AtmService {
    private final AtmRepository atmRepository;

    public AtmService(AtmRepository atmRepository) {
        this.atmRepository = atmRepository;
    }

    public void addAtm(Atm atm) {
        atmRepository.addAtm(atm);
    }
}
