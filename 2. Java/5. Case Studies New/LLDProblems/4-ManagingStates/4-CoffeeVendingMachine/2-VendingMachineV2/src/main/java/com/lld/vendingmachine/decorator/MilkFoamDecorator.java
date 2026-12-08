package com.lld.vendingmachine.decorator;

import com.lld.vendingmachine.enums.Ingredient;
import java.util.Map;

// Adds milk foam topping. +50ml milk, +Rs 20.
public class MilkFoamDecorator extends CoffeeDecorator {
    private static final int EXTRA_MILK_ML = 50;
    private static final int EXTRA_PRICE = 20;

    public MilkFoamDecorator(Coffee wrapped) {
        super(wrapped);
    }

    @Override
    public String getDescription() { return wrapped.getDescription() + " + Milk Foam"; }

    @Override
    public int getPrice() { return wrapped.getPrice() + EXTRA_PRICE; }

    @Override
    public Map<Ingredient, Integer> getIngredients() {
        Map<Ingredient, Integer> ingredients = wrapped.getIngredients();
        ingredients.merge(Ingredient.MILK, EXTRA_MILK_ML, Integer::sum);
        return ingredients;
    }
}