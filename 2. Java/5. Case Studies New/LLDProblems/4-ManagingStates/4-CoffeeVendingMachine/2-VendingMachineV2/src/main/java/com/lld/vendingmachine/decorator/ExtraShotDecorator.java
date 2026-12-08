package com.lld.vendingmachine.decorator;

import com.lld.vendingmachine.enums.Ingredient;
import java.util.Map;

// Adds an extra shot of coffee. +30ml coffee, +Rs 30.
public class ExtraShotDecorator extends CoffeeDecorator {
    private static final int EXTRA_COFFEE_ML = 30;
    private static final int EXTRA_PRICE = 30;

    public ExtraShotDecorator(Coffee wrapped) {
        super(wrapped);
    }

    @Override
    public String getDescription() { return wrapped.getDescription() + " + Extra Shot"; }

    @Override
    public int getPrice() { return wrapped.getPrice() + EXTRA_PRICE; }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        Map<Ingredient, Integer> ingredients = wrapped.getIngredients();
        ingredients.merge(Ingredient.COFFEE, EXTRA_COFFEE_ML, Integer::sum);  // add to existing
        return ingredients;
    }
}