package com.lld.restaurantmanagementsystemv1;

/*
* A Restaurant has multiple Branches.
    A Branch has a Menu, Tables, and processes Orders.
    A Menu has Sections (Starters, Mains, Desserts), each with MenuItems.
    A Table has a seating capacity, a status (AVAILABLE, OCCUPIED, RESERVED), and a SeatingArrangement type.
    A Reservation links a Customer to a Table at a specific date/time slot.
        Reservations are time-bound -- a table can have multiple reservations for different slots.
        Cancellation frees the slot.
    Walk-in customers get seated at an available (non-reserved, non-occupied) table.
    An Order belongs to a Table and has Meals -- one Meal per seat.
    A Meal has multiple MealItems -- each MealItem corresponds to a MenuItem from the menu.
        Meal represents what one person at a seat is eating.
    Order has a state machine: CREATED > IN_PROGRESS > READY > SERVED > BILLED > PAID.
    Payment is processed via PaymentModeStrategy (reuse from previous systems).
    Notifications fire when reservation time is approaching -- Observer pattern.
*
* */
public class Main {
    static void main() {

    }
}
