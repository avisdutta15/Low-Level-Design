package com.lld.vendingmachine.decorator;

import com.lld.vendingmachine.enums.Ingredient;
import java.util.Map;

// Adds flavored syrup. +10ml sugar, +Rs 25.
// In a real system, syrup would be a separate ingredient.
// Here we approximate with SUGAR for simplicity.
public class SyrupDecorator extends CoffeeDecorator {
    private static final int EXTRA_SUGAR_ML = 10;
    private static final int EXTRA_PRICE = 25;
    private final String flavor;

    public SyrupDecorator(Coffee wrapped, String flavor) {
        super(wrapped);
        this.flavor = flavor;
    }

    @Override
    public String getDescription() { return wrapped.getDescription() + " + " + flavor + " Syrup"; }

    @Override
    public int getPrice() { return wrapped.getPrice() + EXTRA_PRICE; }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        Map<Ingredient, Integer> ingredients = wrapped.getIngredients();
        ingredients.merge(Ingredient.SUGAR, EXTRA_SUGAR_ML, Integer::sum);
        return ingredients;
    }
}