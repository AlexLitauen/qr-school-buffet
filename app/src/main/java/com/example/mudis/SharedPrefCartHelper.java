package com.example.mudis;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import java.util.HashSet;
import java.util.Set;

public class SharedPrefCartHelper {

    private static final String PREFS_NAME = "cart_prefs";
    private static final String KEY_CART = "cart_ids";

    public static void addDishToCart(Context context, String dishId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> ids = new HashSet<>(prefs.getStringSet(KEY_CART, new HashSet<>()));

        if (ids.contains(dishId)) {
            Toast.makeText(context, "Dish already in cart", Toast.LENGTH_SHORT).show();
            return;
        }

        ids.add(dishId);
        prefs.edit().putStringSet(KEY_CART, ids).apply();
        Toast.makeText(context, "Dish added to cart", Toast.LENGTH_SHORT).show();
    }

    public static void removeDishFromCart(Context context, String dishId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Set<String> ids = new HashSet<>(prefs.getStringSet(KEY_CART, new HashSet<>()));
        if (ids.remove(dishId)) {
            prefs.edit().putStringSet(KEY_CART, ids).apply();
            Toast.makeText(context, "Dish removed from cart", Toast.LENGTH_SHORT).show();
        }
    }

    public static Set<String> getCartItems(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return new HashSet<>(prefs.getStringSet(KEY_CART, new HashSet<>()));
    }
}
