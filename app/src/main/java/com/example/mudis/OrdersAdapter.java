package com.example.mudis;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Date;
import java.util.List;

public class OrdersAdapter extends RecyclerView.Adapter<OrdersAdapter.OrderViewHolder> {

    private List<Order> orders;
    private FirebaseFirestore firestore;
    private DatabaseReference ordersRef;

    public OrdersAdapter(List<Order> orders, FirebaseFirestore firestore, DatabaseReference ordersRef) {
        this.orders = orders;
        this.firestore = firestore;
        this.ordersRef = ordersRef;
    }

    public void updateOrders(List<Order> newOrders) {
        this.orders = newOrders;
        notifyDataSetChanged();
    }

    public List<Order> getOrders(){
        return orders;
    }


    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orders.get(position);

        holder.tvOrderId.setText("Order: " + order.getOrderId());
        //holder.tvUserId.setText("User: " + order.getUserId());
        firestore.collection("users").document(order.getUserId())
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        holder.tvUserId.setText("User: " + doc.getString("nickname"));
                    } else {
                        holder.tvUserId.setText("User: " + order.getUserId()); // Fallback to ID if name not found
                    }
                });
        holder.tvTotalPrice.setText("Total: " + order.getTotalPrice() + " ₪");
        holder.tvTimestamp.setText("Time: " + new Date(order.getTimestamp()).toString());

        // Load dish names from Firestore
        if (order.getItems() != null) {
            StringBuilder sb = new StringBuilder();
            for (String dishId : order.getItems()) {
                firestore.collection("dishes").document(dishId)
                        .get()
                        .addOnSuccessListener(doc -> {
                            if (doc.exists()) {
                                sb.append(doc.getString("name")).append(", ");
                                holder.tvItems.setText("Items: " + sb.toString());
                            }
                        });
            }
        }

        // Set spinner selection
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                holder.itemView.getContext(),
                R.array.order_statuses,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        holder.spinnerStatus.setAdapter(adapter);

        int statusPos = adapter.getPosition(order.getStatus());
        holder.spinnerStatus.setSelection(statusPos);

        // On status change → update DB
        holder.spinnerStatus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            boolean firstCall = true;
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (firstCall) { // skip initial call
                    firstCall = false;
                    return;
                }
                String newStatus = parent.getItemAtPosition(pos).toString();
                ordersRef.child(order.getOrderId()).child("status").setValue(newStatus);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvUserId, tvItems, tvTotalPrice, tvTimestamp;
        Spinner spinnerStatus;

        OrderViewHolder(View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvUserId = itemView.findViewById(R.id.tvUserId);
            tvItems = itemView.findViewById(R.id.tvItems);
            tvTotalPrice = itemView.findViewById(R.id.tvTotalPrice);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            spinnerStatus = itemView.findViewById(R.id.spinnerStatus);
        }
    }
}
