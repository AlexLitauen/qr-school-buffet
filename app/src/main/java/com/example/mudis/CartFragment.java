package com.example.mudis;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CartFragment extends Fragment {

    private RecyclerView rvCartItems;
    private TextView tvSubtotalValue;
    private TextView tvEmptyCart;
    private Button btCheckout;

    private FirebaseFirestore firestore;
    private DatabaseReference realtimeDb;
    private FirebaseUser currentUser;

    private CartAdapter cartAdapter;
    private List<Map<String, Object>> cartItems; // loaded dish objects
    private List<String> cartDishIds; // stored in SharedPreferences
    private double subtotal = 0.0;

    private SharedPreferences prefs;
    private static final String PREFS_NAME = "cart_prefs";
    private static final String KEY_CART = "cart_ids";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_cart, container, false);

        rvCartItems = view.findViewById(R.id.rvCartItems);
        tvSubtotalValue = view.findViewById(R.id.tvSubtotalValue);
        tvEmptyCart = view.findViewById(R.id.tvEmptyCart);
        btCheckout = view.findViewById(R.id.btCheckout);

        firestore = FirebaseFirestore.getInstance();
        realtimeDb = FirebaseDatabase.getInstance().getReference();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        rvCartItems.setLayoutManager(new LinearLayoutManager(getContext()));

        loadCart();

        btCheckout.setOnClickListener(v -> placeOrder());

        return view;
    }

    private void loadCart() {
        cartDishIds = new ArrayList<>(prefs.getStringSet(KEY_CART, new HashSet<>()));

        if (cartDishIds.isEmpty()) {
            Toast.makeText(getContext(), "Cart is empty", Toast.LENGTH_SHORT).show();
            tvEmptyCart.setVisibility(View.VISIBLE);
            return;
        }
        else {
            tvEmptyCart.setVisibility(View.GONE);
        }

        cartItems = new ArrayList<>();
        subtotal = 0.0;

        for (String dishId : cartDishIds) {
            firestore.collection("dishes").document(dishId).get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.exists()) {
                            Map<String, Object> dish = snapshot.getData();
                            if (dish != null) {
                                dish.put("id", snapshot.getId());
                                cartItems.add(dish);

                                if (dish.containsKey("price")) {
                                    double price = Double.parseDouble(dish.get("price").toString());
                                    subtotal += price;
                                }

                                // Update UI when all items loaded
                                if (cartAdapter == null) {
                                    cartAdapter = new CartAdapter(getContext(), cartItems, this);
                                    rvCartItems.setAdapter(cartAdapter);
                                } else {
                                    cartAdapter.notifyDataSetChanged();
                                }

                                tvSubtotalValue.setText(String.format("%.2f ₪", subtotal));
                            }
                        }
                    });
        }
    }

    private void placeOrder() {
        if (
                currentUser == null
                || cartItems == null
                || cartItems.isEmpty()
                || cartDishIds == null
                || cartDishIds.isEmpty()
        ) {
            Toast.makeText(getContext(), "Nothing to order", Toast.LENGTH_SHORT).show();
            return;
        }

        String orderId = UUID.randomUUID().toString();
        Map<String, Object> orderData = new HashMap<>();
        orderData.put("userId", currentUser.getUid());
        orderData.put("items", cartDishIds);
        orderData.put("totalPrice", subtotal);
        orderData.put("status", "pending");
        orderData.put("timestamp", System.currentTimeMillis());

        realtimeDb.child("orders").child(orderId).setValue(orderData).addOnSuccessListener(aVoid -> {
            // Clear cart in SharedPreferences
            prefs.edit().putStringSet(KEY_CART, new HashSet<>()).apply();

            Toast.makeText(getContext(), "Order sent!", Toast.LENGTH_SHORT).show();
            cartItems.clear();
            if (cartAdapter != null) cartAdapter.notifyDataSetChanged();
            tvSubtotalValue.setText("0 ₪");
        });
    }

    public void updateSubtotal() {
        subtotal = 0.0;
        for (Map<String, Object> item : cartItems) {
            double price = item.get("price") != null ? Double.parseDouble(item.get("price").toString()) : 0.0;
            subtotal += price;
        }
        tvSubtotalValue.setText(String.format("%.2f ₪", subtotal));
    }

    // Call this to add dish to cart
    public void addToCart(String dishId) {
        Set<String> ids = new HashSet<>(prefs.getStringSet(KEY_CART, new HashSet<>()));
        ids.add(dishId);
        prefs.edit().putStringSet(KEY_CART, ids).apply();
    }

    // Call this to remove dish from cart
    public void removeFromCart(String dishId) {
        Set<String> ids = new HashSet<>(prefs.getStringSet(KEY_CART, new HashSet<>()));
        ids.remove(dishId);
        prefs.edit().putStringSet(KEY_CART, ids).apply();
    }
}
