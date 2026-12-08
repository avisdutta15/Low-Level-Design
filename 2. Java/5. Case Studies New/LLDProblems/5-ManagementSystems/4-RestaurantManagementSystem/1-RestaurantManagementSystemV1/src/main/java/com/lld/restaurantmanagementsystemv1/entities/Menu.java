package com.lld.restaurantmanagementsystemv1.entities;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Menu {
    private List<MenuItem> menuItemList = new CopyOnWriteArrayList<>();

    public void addMenuItem(MenuItem item){
        menuItemList.add(item);
    }

    public List<MenuItem> getMenu(){
        return this.menuItemList;
    }
}
