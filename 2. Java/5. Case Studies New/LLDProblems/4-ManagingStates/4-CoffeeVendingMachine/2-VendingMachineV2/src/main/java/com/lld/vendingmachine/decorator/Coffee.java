package com.lld.vendingmachine.decorator;

import com.lld.vendingmachine.enums.Ingredient;
import java.util.Map;

// The component interface for Decorator pattern.
// Both BaseCoffee and all decorators implement this.
// getPrice() and getIngredients() accumulate through the decorator chain.
public interface Coffee {
    String getDescription();
    int getPrice();
    Map<Ingredient, Integer> getIngredients();
}