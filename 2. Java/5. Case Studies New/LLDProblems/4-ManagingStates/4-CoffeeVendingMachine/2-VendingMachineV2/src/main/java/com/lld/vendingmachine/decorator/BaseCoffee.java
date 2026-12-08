package com.lld.vendingmachine.decorator;

import com.lld.vendingmachine.entities.CoffeeRecipe;
import com.lld.vendingmachine.enums.Ingredient;

import java.util.HashMap;
import java.util.Map;

// The concrete component -- wraps a CoffeeRecipe as the base of the decorator chain.
// This is the starting point: Espresso, Cappuccino, Latte etc.
public class BaseCoffee implements Coffee {
    private final CoffeeRecipe recipe;

    public BaseCoffee(CoffeeRecipe recipe) {
        this.recipe = recipe;
    }

    @Override
    public String getDescription() { return recipe.getName(); }

    @Override
    public int getPrice() { return recipe.getPriceRs(); }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        return new HashMap<>(recipe.getIngredients());  // mutable copy -- decorators will add to it
    }
}