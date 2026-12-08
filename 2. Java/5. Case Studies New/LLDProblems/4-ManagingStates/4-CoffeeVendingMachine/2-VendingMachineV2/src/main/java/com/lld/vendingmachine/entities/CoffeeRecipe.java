package com.lld.vendingmachine.entities;

import com.lld.vendingmachine.enums.CoffeeType;
import com.lld.vendingmachine.enums.Ingredient;

import java.util.Map;

// Recipe is DATA -- not a class hierarchy.
// Adding a new coffee = new entry in the menu map. No new classes.
public class CoffeeRecipe {
    private final CoffeeType type;
    private final String name;
    private final int priceRs;
    private final Map<Ingredient, Integer> ingredients;  // what and how much

    public CoffeeRecipe(CoffeeType type, String name, int priceRs, Map<Ingredient, Integer> ingredients) {
        this.type = type;
        this.name = name;
        this.priceRs = priceRs;
        this.ingredients = Map.copyOf(ingredients);  // immutable
    }

    public CoffeeType getType() { return type; }
    public String getName() { return name; }
    public int getPriceRs() { return priceRs; }
    public Map<Ingredient, Integer> getIngredients() { return ingredients; }

    @Override
    public String toString() { return name + " (Rs " + priceRs + ")"; }
}