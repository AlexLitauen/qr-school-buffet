package com.example.mudis;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class OrdersFragment extends Fragment {

    private RecyclerView rvOrders;
    private Button btClear;
    private OrdersAdapter adapter;
    private DatabaseReference ordersRef;
    private FirebaseFirestore firestore;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_orders, container, false);
        rvOrders = view.findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(getContext()));

        firestore = FirebaseFirestore.getInstance();
        ordersRef = FirebaseDatabase.getInstance().getReference("orders");

        List<Order> orderList = new ArrayList<>();
        adapter = new OrdersAdapter(orderList, firestore, ordersRef);
        rvOrders.setAdapter(adapter);

        loadOrders();

        btClear = view.findViewById(R.id.btClear);
        btClear.setOnClickListener(v -> {
            List<Order> ordersToRemove = new ArrayList<>();
            List<Order> currentOrders = adapter.getOrders();
            for (Order order : currentOrders) {
                if ("Done/Canceled".equals(order.getStatus())) {
                    ordersToRemove.add(order);
                }
            }

            for (Order order : ordersToRemove) {
                if (order.getOrderId() != null) {
                    ordersRef.child(order.getOrderId()).removeValue()
                            .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Order " + order.getOrderId() + " deleted.", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(getContext(), "Failed to delete order " + order.getOrderId(), Toast.LENGTH_SHORT).show());
                }
            }
            // The adapter will be updated automatically by the ValueEventListener on data change
        });

        return view;
    }

    private void loadOrders() {
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Order> orders = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Order order = child.getValue(Order.class);
                    if (order != null) {
                        order.setOrderId(child.getKey());
                        orders.add(order);
                    }
                }
                adapter.updateOrders(orders);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "Failed to load orders", Toast.LENGTH_SHORT).show();
            }
        });
    }
}