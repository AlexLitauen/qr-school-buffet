package com.example.mudis;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Map;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private Context context;
    private List<Map<String, Object>> cartItems;
    private CartFragment parentFragment;

    public CartAdapter(Context context, List<Map<String, Object>> cartItems, CartFragment parentFragment) {
        this.context = context;
        this.cartItems = cartItems;
        this.parentFragment = parentFragment;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_student_menu, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        Map<String, Object> item = cartItems.get(position);

        String dishId = (String) item.get("id"); // set in CartFragment when loading
        String name = (String) item.get("name");
        String description = (String) item.get("description");
        String imageUrl = (String) item.get("imageUrl");
        double price = item.get("price") != null ? Double.parseDouble(item.get("price").toString()) : 0.0;

        holder.tvDishName.setText(name);
        holder.tvDishDescription.setText(String.format("%.2f₪ %s", price, description != null ? description : ""));

        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(context).load(imageUrl).into(holder.ivDishImage);
        } else {
            holder.ivDishImage.setImageResource(R.drawable.dish_placeholder);
        }

        // Make button show only delete icon
        holder.btAddToCart.setCompoundDrawablesRelativeWithIntrinsicBounds(
                context.getResources().getDrawable(R.drawable.delete_cart_item_icon),
                null, null, null
        );

        // Remove item from cart
        holder.btAddToCart.setOnClickListener(v -> {
            if (dishId != null && parentFragment != null) {
                parentFragment.removeFromCart(dishId);
            }

            cartItems.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, cartItems.size());

            Toast.makeText(context, "Deleted from cart", Toast.LENGTH_SHORT).show();

            if (parentFragment != null) {
                parentFragment.updateSubtotal();
            }
        });
    }

    @Override
    public int getItemCount() {
        return cartItems.size();
    }

    public static class CartViewHolder extends RecyclerView.ViewHolder {
        ImageView ivDishImage;
        TextView tvDishName, tvDishDescription;
        Button btAddToCart;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);
            ivDishImage = itemView.findViewById(R.id.ivDishImage);
            tvDishName = itemView.findViewById(R.id.tvDishName);
            tvDishDescription = itemView.findViewById(R.id.tvDishDescription);
            btAddToCart = itemView.findViewById(R.id.btAddToCart);
        }
    }
}
