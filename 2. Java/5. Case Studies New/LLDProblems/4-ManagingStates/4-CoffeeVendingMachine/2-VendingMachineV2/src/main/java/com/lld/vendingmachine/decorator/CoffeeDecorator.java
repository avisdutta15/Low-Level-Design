package com.lld.vendingmachine.decorator;

import com.lld.vendingmachine.enums.Ingredient;
import java.util.Map;

// Abstract decorator -- wraps a Coffee and delegates to it.
// Subclasses override to ADD their own price/ingredients on top.
public abstract class CoffeeDecorator implements Coffee {
    protected final Coffee wrapped;  // the inner coffee (base or another decorator)

    public CoffeeDecorator(Coffee wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public String getDescription() { return wrapped.getDescription(); }

    @Override
    public int getPrice() { return wrapped.getPrice(); }

    @Override
    public Map<Ingredient, Integer> getIngredients() { return wrapped.getIngredients(); }
}